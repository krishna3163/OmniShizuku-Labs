// SPDX-FileCopyrightText: 2026 Krishna Kumar
// SPDX-License-Identifier: GPL-3.0-only
package com.krishna.omnishizuku.modules.enforcedoze

object EnforceDozeModule {
    const val ID = "enforcedoze"
    const val NAME = "EnforceDoze"
    const val VERSION = "0.2.0"
    const val MIN_ANDROID_API = 26
}

data class DozeSettings(
    val enabled: Boolean = false,
    val screenOffDelaySeconds: Int = 0,
    val preserveMusicPlayback: Boolean = true,
    val preserveHotspot: Boolean = true,
    val packageAllowlist: Set<String> = emptySet()
) {
    init {
        require(screenOffDelaySeconds in 0..3600) { "Delay must be between 0 and 3600 seconds." }
        require(packageAllowlist.all(PackageNamePolicy::isValid)) { "Allowlist contains an invalid package name." }
    }
}

data class DozeSignals(
    val screenInteractive: Boolean,
    val musicActive: Boolean,
    val hotspotActive: Boolean,
    val charging: Boolean = false,
    val deviceMoving: Boolean = false
)

sealed interface DozePlan {
    data object Disabled : DozePlan
    data object WaitForScreenOff : DozePlan
    data object WaitUntilUnplugged : DozePlan
    data object WaitUntilStationary : DozePlan
    data object EnterIdle : DozePlan
    data class ScheduleIdle(val delaySeconds: Int) : DozePlan
    data class Preserve(val reason: String) : DozePlan
}

object DozePolicy {
    fun evaluate(settings: DozeSettings, signals: DozeSignals): DozePlan = when {
        !settings.enabled -> DozePlan.Disabled
        signals.screenInteractive -> DozePlan.WaitForScreenOff
        signals.charging -> DozePlan.WaitUntilUnplugged
        signals.deviceMoving -> DozePlan.WaitUntilStationary
        settings.preserveMusicPlayback && signals.musicActive ->
            DozePlan.Preserve("Music playback is active.")
        settings.preserveHotspot && signals.hotspotActive ->
            DozePlan.Preserve("Hotspot is active.")
        settings.screenOffDelaySeconds > 0 ->
            DozePlan.ScheduleIdle(settings.screenOffDelaySeconds)
        else -> DozePlan.EnterIdle
    }
}

enum class DozeAccessState { UNCONFIGURED, SERVICE_UNAVAILABLE, PERMISSION_REQUIRED, READY }

sealed interface DozeOperationResult {
    data object Success : DozeOperationResult
    data class Failure(val reason: String) : DozeOperationResult
}

interface DozeBackend {
    fun accessState(): DozeAccessState
    fun scheduleIdle(delaySeconds: Int): DozeOperationResult
    fun cancelScheduledIdle(): DozeOperationResult
    fun requestIdleMode(): DozeOperationResult
    fun updatePackageAllowlist(packages: Set<String>): DozeOperationResult
}

/**
 * Policy/controller only. A host adapter must implement privileged operations and
 * re-check service authorization for every call. Android remains the authority for
 * actual Doze state transitions and maintenance windows.
 */
class EnforceDozeController(private val backend: DozeBackend) {
    fun apply(settings: DozeSettings, signals: DozeSignals): DozeOperationResult {
        if (!hasAccess()) return accessFailure()
        return safely {
            when (val plan = DozePolicy.evaluate(settings, signals)) {
                DozePlan.Disabled,
                DozePlan.WaitForScreenOff,
                DozePlan.WaitUntilUnplugged,
                DozePlan.WaitUntilStationary,
                is DozePlan.Preserve -> backend.cancelScheduledIdle()
                is DozePlan.ScheduleIdle -> backend.scheduleIdle(plan.delaySeconds)
                DozePlan.EnterIdle -> when (val cancelled = backend.cancelScheduledIdle()) {
                    is DozeOperationResult.Failure -> cancelled
                    DozeOperationResult.Success -> backend.requestIdleMode()
                }
            }
        }
    }

    fun syncAllowlist(settings: DozeSettings): DozeOperationResult {
        if (!hasAccess()) return accessFailure()
        return safely { backend.updatePackageAllowlist(settings.packageAllowlist) }
    }

    private fun hasAccess(): Boolean = safelyValue { backend.accessState() == DozeAccessState.READY } == true

    private fun accessFailure() =
        DozeOperationResult.Failure("A ready privileged host service is required.")

    private inline fun safely(operation: () -> DozeOperationResult): DozeOperationResult =
        runCatching(operation).getOrElse {
            DozeOperationResult.Failure(it.message ?: "Doze backend operation failed.")
        }

    private inline fun <T> safelyValue(operation: () -> T): T? =
        runCatching(operation).getOrNull()
}

internal object PackageNamePolicy {
    private val pattern = Regex("^[A-Za-z0-9_]+(?:\\.[A-Za-z0-9_]+)+$")
    fun isValid(value: String): Boolean = value.length in 3..255 && pattern.matches(value)
}
