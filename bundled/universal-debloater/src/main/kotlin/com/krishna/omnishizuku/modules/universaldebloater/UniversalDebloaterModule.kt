// SPDX-FileCopyrightText: 2026 Krishna Kumar
// SPDX-License-Identifier: GPL-3.0-only
package com.krishna.omnishizuku.modules.universaldebloater

object UniversalDebloaterModule {
    const val ID = "universal-debloater"
    const val NAME = "Universal Debloater"
    const val VERSION = "1.0.0"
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
interface DebloaterGateway {
    fun getInstalledApps(): List<DebloaterAppInfo>
    fun setPackageEnabled(packageName: String, enabled: Boolean): DebloaterResult
}
enum class PackageRisk { PROTECTED, SYSTEM_REVIEW, USER_APP }
object PackageSafetyPolicy {
    private val protectedPackages = setOf(
        "android", "com.android.systemui", "com.android.settings", "com.android.phone",
        "com.android.server.telecom", "com.android.providers.settings", "com.android.providers.telephony",
        "com.android.packageinstaller", "com.google.android.packageinstaller",
        "com.android.permissioncontroller", "com.google.android.permissioncontroller",
        "com.google.android.gms", "com.google.android.gsf"
    )
    private val pattern = Regex("^[A-Za-z0-9_]+(?:\\.[A-Za-z0-9_]+)+$")
    fun isValidPackageName(value: String) = value.length in 3..255 && pattern.matches(value)
    fun classify(app: DebloaterAppInfo): PackageRisk = when {
        !isValidPackageName(app.packageName) || app.packageName in protectedPackages -> PackageRisk.PROTECTED
        app.isSystemApp -> PackageRisk.SYSTEM_REVIEW
        else -> PackageRisk.USER_APP
    }
    fun canChangeState(app: DebloaterAppInfo) = classify(app) != PackageRisk.PROTECTED
}
