// SPDX-FileCopyrightText: 2026 Krishna Kumar
// SPDX-License-Identifier: GPL-3.0-only
package com.krishna.omnishizuku.modules.universaldebloater

object UniversalDebloaterModule {
    const val ID = "universal-debloater"
    const val NAME = "Universal Debloater"
    const val VERSION = "1.1.0"
    const val MIN_ANDROID_API = 26
}

data class DebloaterAppInfo(
    val packageName: String,
    val label: String,
    val isSystemApp: Boolean,
    val isEnabled: Boolean,
    val versionName: String? = null
)

sealed interface DebloaterResult {
    data object Success : DebloaterResult
    data class Failure(val message: String) : DebloaterResult
}

sealed interface DebloaterAccessState {
    data object Unconfigured : DebloaterAccessState
    data object ServiceUnavailable : DebloaterAccessState
    data object PermissionRequired : DebloaterAccessState
    data object Ready : DebloaterAccessState
}

interface DebloaterGateway {
    fun accessState(): DebloaterAccessState = DebloaterAccessState.Unconfigured
    fun getInstalledApps(): List<DebloaterAppInfo>
    fun setPackageEnabled(
        packageName: String,
        enabled: Boolean,
        confirmedByUser: Boolean
    ): DebloaterResult
}

/**
 * Narrow host adapter. Implement this with the host's existing Shizuku service.
 * Every call must re-check service/permission; never expose arbitrary shell commands.
 */
interface DebloaterBackend {
    fun accessState(): DebloaterAccessState
    fun getInstalledApps(): List<DebloaterAppInfo>
    fun setPackageEnabled(packageName: String, enabled: Boolean): DebloaterResult
}

enum class PackageRisk { PROTECTED, SYSTEM_REVIEW, USER_APP }

object PackageSafetyPolicy {
    private val protectedPackages = setOf(
        "android",
        "com.android.systemui",
        "com.android.settings",
        "com.android.phone",
        "com.android.server.telecom",
        "com.android.providers.settings",
        "com.android.providers.telephony",
        "com.android.providers.media",
        "com.android.providers.downloads",
        "com.android.packageinstaller",
        "com.google.android.packageinstaller",
        "com.android.permissioncontroller",
        "com.google.android.permissioncontroller",
        "com.google.android.gms",
        "com.google.android.gsf"
    )

    private val protectedPrefixes = listOf(
        "com.android.providers.",
        "com.android.server.",
        "com.android.permissioncontroller"
    )

    private val packagePattern = Regex("^[A-Za-z0-9_]+(?:\\.[A-Za-z0-9_]+)+$")

    fun isValidPackageName(value: String): Boolean =
        value.length in 3..255 && packagePattern.matches(value)

    fun isProtectedPackage(packageName: String): Boolean =
        !isValidPackageName(packageName) ||
            packageName in protectedPackages ||
            protectedPrefixes.any(packageName::startsWith)

    fun classify(app: DebloaterAppInfo): PackageRisk = when {
        isProtectedPackage(app.packageName) -> PackageRisk.PROTECTED
        app.isSystemApp -> PackageRisk.SYSTEM_REVIEW
        else -> PackageRisk.USER_APP
    }

    fun canChangeState(app: DebloaterAppInfo, allowSystemPackages: Boolean = false): Boolean =
        when (classify(app)) {
            PackageRisk.PROTECTED -> false
            PackageRisk.SYSTEM_REVIEW -> allowSystemPackages
            PackageRisk.USER_APP -> true
        }
}

/**
 * Fail-closed adapter with package revalidation immediately before a state change.
 * The UI must pass confirmedByUser=true only from the positive confirmation action.
 */
class GuardedDebloaterGateway(
    private val backend: DebloaterBackend,
    private val allowSystemPackages: Boolean = false
) : DebloaterGateway {
    override fun accessState(): DebloaterAccessState = runCatching {
        backend.accessState()
    }.getOrDefault(DebloaterAccessState.ServiceUnavailable)

    override fun getInstalledApps(): List<DebloaterAppInfo> {
        check(accessState() == DebloaterAccessState.Ready) {
            "Shizuku service and permission are required."
        }
        return backend.getInstalledApps()
            .filter { PackageSafetyPolicy.isValidPackageName(it.packageName) }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
    }

    override fun setPackageEnabled(
        packageName: String,
        enabled: Boolean,
        confirmedByUser: Boolean
    ): DebloaterResult {
        if (accessState() != DebloaterAccessState.Ready) {
            return DebloaterResult.Failure("Shizuku service or permission is unavailable.")
        }
        if (!confirmedByUser) {
            return DebloaterResult.Failure("User confirmation is required.")
        }
        if (!PackageSafetyPolicy.isValidPackageName(packageName) ||
            PackageSafetyPolicy.isProtectedPackage(packageName)
        ) {
            return DebloaterResult.Failure("This Android package is protected.")
        }

        return runCatching {
            // Re-read the package inventory to avoid acting on stale UI state.
            val current = backend.getInstalledApps().singleOrNull {
                it.packageName == packageName
            } ?: return DebloaterResult.Failure("Package is no longer installed.")
            if (!PackageSafetyPolicy.canChangeState(current, allowSystemPackages)) {
                return DebloaterResult.Failure("This Android package is protected.")
            }
            if (current.isEnabled == enabled) {
                return DebloaterResult.Failure("Package is already in the requested state.")
            }
            // The backend must re-check Shizuku permission and target-user scope here too.
            backend.setPackageEnabled(current.packageName, enabled)
        }.getOrElse {
            DebloaterResult.Failure(it.message ?: "Package operation failed.")
        }
    }
}
