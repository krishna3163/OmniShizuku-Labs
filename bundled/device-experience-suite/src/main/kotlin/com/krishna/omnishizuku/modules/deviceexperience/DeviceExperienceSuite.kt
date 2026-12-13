// SPDX-FileCopyrightText: 2026 Krishna Kumar
// SPDX-License-Identifier: GPL-3.0-only
package com.krishna.omnishizuku.modules.deviceexperience

/**
 * First-party, clean-room feature contracts for the OmniShizuku Device Experience Suite.
 *
 * This module deliberately contains policy and typed API contracts only. The host must provide
 * platform-specific adapters, verify Shizuku/root authorization for every privileged operation,
 * request runtime permissions, and obtain explicit user consent. No shell strings, downloaded
 * scripts, executable plugin payloads, or third-party implementation code are accepted here.
 */
object DeviceExperienceSuiteModule {
    const val ID = "device-experience-suite"
    const val NAME = "Device Experience Suite"
    const val VERSION = "0.2.0"
    const val MIN_ANDROID_API = 26
}

enum class ExperienceArea { DISPLAY, CONNECTIVITY, AUDIO, AUTOMATION, MULTITASKING, MEDIA }
enum class AccessRequirement { NONE, RUNTIME_PERMISSION, NOTIFICATION_POLICY_ACCESS, NOTIFICATION_LISTENER_ACCESS, SHIZUKU, ROOT, MEDIA_PROJECTION }
enum class SupportState { AVAILABLE, UNSUPPORTED, PERMISSION_REQUIRED, SERVICE_REQUIRED, UNKNOWN }

data class FeatureDescriptor(
    val id: String,
    val title: String,
    val area: ExperienceArea,
    val access: AccessRequirement,
    val reversible: Boolean,
    val requiresExplicitConfirmation: Boolean = false
)

object DeviceExperienceCatalog {
    val features = listOf(
        FeatureDescriptor("material-color-profile", "Material Color Profiles", ExperienceArea.DISPLAY, AccessRequirement.NONE, true),
        FeatureDescriptor("per-app-dark-mode", "Per-app Dark Mode", ExperienceArea.DISPLAY, AccessRequirement.NONE, true),
        FeatureDescriptor("call-availability-profile", "Connectivity Availability Profile", ExperienceArea.CONNECTIVITY, AccessRequirement.NOTIFICATION_POLICY_ACCESS, true, true),
        FeatureDescriptor("per-app-audio-route", "Per-app Audio Routing", ExperienceArea.AUDIO, AccessRequirement.NONE, true),
        FeatureDescriptor("per-app-volume", "Per-app Volume", ExperienceArea.AUDIO, AccessRequirement.NONE, true),
        FeatureDescriptor("microphone-effects", "Microphone Effects", ExperienceArea.AUDIO, AccessRequirement.RUNTIME_PERMISSION, true),
        FeatureDescriptor("audio-processing", "Audio Processing Profiles", ExperienceArea.AUDIO, AccessRequirement.NONE, true),
        FeatureDescriptor("device-modes", "Modes and Routines", ExperienceArea.AUTOMATION, AccessRequirement.NONE, true),
        FeatureDescriptor("split-screen-layout", "Freeform Split Layout", ExperienceArea.MULTITASKING, AccessRequirement.NONE, true),
        FeatureDescriptor("media-notification-controls", "Media Notification Controls", ExperienceArea.MEDIA, AccessRequirement.NOTIFICATION_LISTENER_ACCESS, true)
    )
}

data class MaterialColorProfile(
    val id: String,
    val accentHex: String,
    val backgroundSaturation: Int
)

object DisplayPolicy {
    private val colorPattern = Regex("^#[0-9A-Fa-f]{6}([0-9A-Fa-f]{2})?$")

    fun validate(profile: MaterialColorProfile): String? = when {
        profile.id.isBlank() -> "Profile ID is required."
        !colorPattern.matches(profile.accentHex) -> "Accent color must be #RRGGBB or #AARRGGBB."
        profile.backgroundSaturation !in 0..100 -> "Background saturation must be between 0 and 100."
        else -> null
    }
}

data class PerAppDarkModeRule(
    val packageName: String,
    val enabled: Boolean,
    val scheduleStartMinute: Int? = null,
    val scheduleEndMinute: Int? = null
)

object DarkModePolicy {
    fun validate(rule: PerAppDarkModeRule): String? = when {
        !PackageNamePolicy.isValid(rule.packageName) -> "Invalid package name."
        (rule.scheduleStartMinute == null) != (rule.scheduleEndMinute == null) ->
            "Both schedule boundaries must be supplied together."
        rule.scheduleStartMinute != null && rule.scheduleStartMinute !in 0..1439 ->
            "Schedule start must be a minute of day."
        rule.scheduleEndMinute != null && rule.scheduleEndMinute !in 0..1439 ->
            "Schedule end must be a minute of day."
        rule.scheduleStartMinute == rule.scheduleEndMinute && rule.scheduleStartMinute != null ->
            "Schedule start and end cannot be equal."
        else -> null
    }
}

enum class AvailabilityMode { NORMAL, QUIET_PROFILE, RESTORE_PREVIOUS }
data class ConnectivityProfile(
    val mode: AvailabilityMode,
    val keepMobileData: Boolean,
    val silenceNonEmergencyNotifications: Boolean
)

/**
 * This is a preference model, not a radio/network controller. Implementations must never block
 * emergency calls, alter carrier provisioning, or promise that calls become unreachable.
 */
object ConnectivityPolicy {
    fun validate(profile: ConnectivityProfile): String? = when {
        profile.mode == AvailabilityMode.RESTORE_PREVIOUS &&
            (profile.keepMobileData || profile.silenceNonEmergencyNotifications) ->
            "Restore mode cannot contain new configuration values."
        profile.mode == AvailabilityMode.RESTORE_PREVIOUS -> null
        !profile.keepMobileData ->
            "This adapter does not toggle mobile data; keepMobileData must remain true."
        else -> null
    }

    fun emergencyServicesAlwaysAllowed(): Boolean = true
}

enum class AudioOutput { DEVICE_SPEAKER, WIRED_HEADSET, USB, BLUETOOTH }
data class AppAudioRoute(val packageName: String, val output: AudioOutput, val enabled: Boolean)
data class AppVolume(val packageName: String, val percent: Int, val muted: Boolean = false)
data class EqualizerProfile(val bandsDb: List<Int>, val preampDb: Int = 0)

object AudioPolicy {
    fun validate(route: AppAudioRoute): String? =
        if (!PackageNamePolicy.isValid(route.packageName)) "Invalid package name." else null

    fun validate(volume: AppVolume): String? = when {
        !PackageNamePolicy.isValid(volume.packageName) -> "Invalid package name."
        volume.percent !in 0..100 -> "Volume must be between 0 and 100."
        else -> null
    }

    fun validate(equalizer: EqualizerProfile): String? = when {
        equalizer.bandsDb.size !in 5..31 -> "Equalizer must contain between 5 and 31 bands."
        equalizer.bandsDb.any { it !in -12..12 } -> "Each equalizer band must be between -12 and +12 dB."
        equalizer.preampDb !in -12..12 -> "Preamp must be between -12 and +12 dB."
        else -> null
    }
}

data class MicrophoneEffectsProfile(
    val noiseSuppression: Boolean,
    val echoCancellation: Boolean,
    val automaticGainControl: Boolean,
    val userGrantedMicrophonePermission: Boolean
)

object MicrophonePolicy {
    fun validate(profile: MicrophoneEffectsProfile): String? =
        if ((profile.noiseSuppression || profile.echoCancellation || profile.automaticGainControl) &&
            !profile.userGrantedMicrophonePermission
        ) "Microphone permission is required before enabling microphone processing." else null
}

enum class RoutineTrigger { TIME_WINDOW, WIFI_CONNECTED, BLUETOOTH_CONNECTED, CHARGING, HEADPHONES_CONNECTED }
enum class RoutineActionType { SET_AUDIO_PROFILE, SET_DARK_MODE, SET_BRIGHTNESS, SET_RINGER_MODE }
data class RoutineAction(val type: RoutineActionType, val value: String)
data class DeviceRoutine(
    val id: String,
    val trigger: RoutineTrigger,
    val actions: List<RoutineAction>,
    val enabled: Boolean,
    val triggerValue: String? = null
)

object RoutinePolicy {
    fun validate(routine: DeviceRoutine): String? = when {
        routine.id.isBlank() -> "Routine ID is required."
        routine.trigger == RoutineTrigger.TIME_WINDOW &&
            (routine.triggerValue == null || !Regex("^(?:[01]\\d|2[0-3]):[0-5]\\d-(?:[01]\\d|2[0-3]):[0-5]\\d$").matches(routine.triggerValue)) ->
            "Time-window trigger must use HH:mm-HH:mm format."
        routine.trigger != RoutineTrigger.TIME_WINDOW && routine.triggerValue != null ->
            "Only time-window triggers may contain a trigger value."
        routine.trigger == RoutineTrigger.TIME_WINDOW && routine.triggerValue != null &&
            routine.triggerValue.substringBefore("-") == routine.triggerValue.substringAfter("-") ->
            "Time-window start and end cannot be equal."
        routine.actions.isEmpty() -> "A routine must contain at least one action."
        routine.actions.size > 12 -> "A routine cannot contain more than 12 actions."
        routine.actions.any { it.value.length > 128 || it.value.contains('\n') } ->
            "Routine action values must be short single-line values."
        routine.actions.any { action ->
            when (action.type) {
                RoutineActionType.SET_AUDIO_PROFILE -> !Regex("^[a-z0-9][a-z0-9._-]{0,63}$").matches(action.value)
                RoutineActionType.SET_DARK_MODE -> action.value !in setOf("ON", "OFF", "AUTO")
                RoutineActionType.SET_BRIGHTNESS -> action.value.toIntOrNull() !in 0..100
                RoutineActionType.SET_RINGER_MODE -> action.value !in setOf("NORMAL", "VIBRATE", "SILENT")
            }
        } -> "Routine action value is not valid for its action type."
        else -> null
    }

    fun isTimeWindowActive(routine: DeviceRoutine, minuteOfDay: Int): Boolean {
        if (routine.trigger != RoutineTrigger.TIME_WINDOW || !routine.enabled ||
            validate(routine) != null || minuteOfDay !in 0..1439
        ) return false
        val parts = routine.triggerValue!!.split("-", limit = 2)
        fun minute(value: String): Int {
            val time = value.split(":")
            return time[0].toInt() * 60 + time[1].toInt()
        }
        val start = minute(parts[0])
        val end = minute(parts[1])
        return if (start < end) minuteOfDay >= start && minuteOfDay < end
        else minuteOfDay >= start || minuteOfDay < end
    }
}

data class SplitScreenPlan(
    val primaryPackage: String,
    val secondaryPackage: String,
    val primaryWidthPercent: Int,
    val launchTogether: Boolean
)

object MultitaskingPolicy {
    fun validate(plan: SplitScreenPlan): String? = when {
        !PackageNamePolicy.isValid(plan.primaryPackage) -> "Invalid primary package name."
        !PackageNamePolicy.isValid(plan.secondaryPackage) -> "Invalid secondary package name."
        plan.primaryPackage == plan.secondaryPackage -> "Choose two different applications."
        plan.primaryWidthPercent !in 25..75 -> "Primary pane width must be between 25 and 75 percent."
        else -> null
    }
}

enum class PlaybackCommand { PLAY, PAUSE, NEXT, PREVIOUS }
data class MediaControlRequest(val packageName: String, val command: PlaybackCommand)

object MediaPolicy {
    fun validate(request: MediaControlRequest): String? =
        if (!PackageNamePolicy.isValid(request.packageName)) "Invalid package name." else null
}

/** All actions crossing into the host are typed; arbitrary command text is intentionally absent. */
sealed interface DeviceExperienceAction {
    data class SetMaterialColors(val profile: MaterialColorProfile) : DeviceExperienceAction
    data class SetDarkModeRule(val rule: PerAppDarkModeRule) : DeviceExperienceAction
    data class SetConnectivityProfile(val profile: ConnectivityProfile) : DeviceExperienceAction
    data class SetAudioRoute(val route: AppAudioRoute) : DeviceExperienceAction
    data class SetAppVolume(val volume: AppVolume) : DeviceExperienceAction
    data class SetMicrophoneEffects(val profile: MicrophoneEffectsProfile) : DeviceExperienceAction
    data class SetEqualizerProfile(val profile: EqualizerProfile) : DeviceExperienceAction
    data class SaveRoutine(val routine: DeviceRoutine) : DeviceExperienceAction
    data class LaunchSplitScreen(val plan: SplitScreenPlan) : DeviceExperienceAction
    data class ControlMedia(val request: MediaControlRequest) : DeviceExperienceAction
}

sealed interface ExperienceResult {
    data object Success : ExperienceResult
    data class Rejected(val reason: String) : ExperienceResult
}

enum class HostAccessState { READY, SHIZUKU_UNAVAILABLE, PERMISSION_REQUIRED, ROOT_UNAVAILABLE, UNSUPPORTED_DEVICE }

interface DeviceExperienceHost {
    /** Must check live service state and user authorization, not a cached boolean. */
    fun accessState(requirement: AccessRequirement): HostAccessState
    /** Must map typed actions to narrowly-scoped platform APIs and re-check authorization. */
    fun execute(action: DeviceExperienceAction): ExperienceResult
}

object DeviceExperienceActionPolicy {
    fun validate(action: DeviceExperienceAction): String? = when (action) {
        is DeviceExperienceAction.SetMaterialColors -> DisplayPolicy.validate(action.profile)
        is DeviceExperienceAction.SetDarkModeRule -> DarkModePolicy.validate(action.rule)
        is DeviceExperienceAction.SetConnectivityProfile -> ConnectivityPolicy.validate(action.profile)
        is DeviceExperienceAction.SetAudioRoute -> AudioPolicy.validate(action.route)
        is DeviceExperienceAction.SetAppVolume -> AudioPolicy.validate(action.volume)
        is DeviceExperienceAction.SetMicrophoneEffects -> MicrophonePolicy.validate(action.profile)
        is DeviceExperienceAction.SetEqualizerProfile -> AudioPolicy.validate(action.profile)
        is DeviceExperienceAction.SaveRoutine -> RoutinePolicy.validate(action.routine)
        is DeviceExperienceAction.LaunchSplitScreen -> MultitaskingPolicy.validate(action.plan)
        is DeviceExperienceAction.ControlMedia -> MediaPolicy.validate(action.request)
    }

    fun requiresConfirmation(action: DeviceExperienceAction): Boolean =
        action is DeviceExperienceAction.SetConnectivityProfile &&
            action.profile.mode == AvailabilityMode.QUIET_PROFILE
}

class DeviceExperienceController(private val host: DeviceExperienceHost) {
    fun execute(action: DeviceExperienceAction, confirmedByUser: Boolean = false): ExperienceResult {
        DeviceExperienceActionPolicy.validate(action)?.let { return ExperienceResult.Rejected(it) }
        if (DeviceExperienceActionPolicy.requiresConfirmation(action) && !confirmedByUser) {
            return ExperienceResult.Rejected("Explicit confirmation is required for this connectivity profile.")
        }
        val descriptor = descriptorFor(action)
            ?: return ExperienceResult.Rejected("Feature is not registered.")
        val access = runCatching { host.accessState(descriptor.access) }
            .getOrElse { return ExperienceResult.Rejected("Unable to verify host authorization.") }
        if (access != HostAccessState.READY) {
            return ExperienceResult.Rejected("Required permission or host service is unavailable: $access")
        }
        return runCatching { host.execute(action) }
            .getOrElse { ExperienceResult.Rejected(it.message ?: "Feature operation failed.") }
    }

    private fun descriptorFor(action: DeviceExperienceAction): FeatureDescriptor? {
        val id = when (action) {
            is DeviceExperienceAction.SetMaterialColors -> "material-color-profile"
            is DeviceExperienceAction.SetDarkModeRule -> "per-app-dark-mode"
            is DeviceExperienceAction.SetConnectivityProfile -> "call-availability-profile"
            is DeviceExperienceAction.SetAudioRoute -> "per-app-audio-route"
            is DeviceExperienceAction.SetAppVolume -> "per-app-volume"
            is DeviceExperienceAction.SetMicrophoneEffects -> "microphone-effects"
            is DeviceExperienceAction.SetEqualizerProfile -> "audio-processing"
            is DeviceExperienceAction.SaveRoutine -> "device-modes"
            is DeviceExperienceAction.LaunchSplitScreen -> "split-screen-layout"
            is DeviceExperienceAction.ControlMedia -> "media-notification-controls"
        }
        return DeviceExperienceCatalog.features.firstOrNull { it.id == id }
    }
}

private object PackageNamePolicy {
    private val pattern = Regex("^[A-Za-z0-9_]+(?:\\.[A-Za-z0-9_]+)+$")
    fun isValid(value: String): Boolean = value.length in 3..255 && pattern.matches(value)
}
