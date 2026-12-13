// SPDX-FileCopyrightText: 2026 Krishna Kumar
// SPDX-License-Identifier: GPL-3.0-only
// SPDX-FileCopyrightText: 2026 Krishna Kumar
// SPDX-License-Identifier: GPL-3.0-only
package com.krishna.omnishizuku.modules.systemuituner

/** Allow-listed settings identifiers, never shell command strings. */
enum class SystemUiSetting(
    val table: SettingsTable,
    val key: String,
    val defaultValue: String
) {
    CLOCK_SECONDS(SettingsTable.SECURE, "clock_seconds", "0"),
    BATTERY_PERCENT(SettingsTable.SECURE, "status_bar_show_battery_percent", "0"),
    ICON_BLACKLIST(SettingsTable.SECURE, "icon_blacklist", ""),
    IMMERSIVE_POLICY(SettingsTable.GLOBAL, "policy_control", ""),
    WINDOW_ANIMATION_SCALE(SettingsTable.GLOBAL, "window_animation_scale", "1.0"),
    TRANSITION_ANIMATION_SCALE(SettingsTable.GLOBAL, "transition_animation_scale", "1.0"),
    ANIMATOR_DURATION_SCALE(SettingsTable.GLOBAL, "animator_duration_scale", "1.0")
}

enum class SettingsTable { SECURE, GLOBAL }

sealed interface SystemUiSettingValue {
    data class Toggle(val enabled: Boolean) : SystemUiSettingValue
    data class AnimationScale(val multiplier: Multiplier) : SystemUiSettingValue
    /**
     * Unknown existing slots are retained verbatim (after token validation) so
     * changing one known icon never silently deletes OEM-specific blacklist entries.
     */
    data class HiddenIcons(
        val slots: Set<StatusBarSlot>,
        val preservedUnknownSlots: Set<String> = emptySet()
    ) : SystemUiSettingValue
    data class ImmersiveMode(val mode: Mode) : SystemUiSettingValue {
        enum class Mode { STANDARD, FULL, HIDE_STATUS, HIDE_NAVIGATION }
    }
}

enum class Multiplier(val rawValue: String) {
    ZERO("0.0"), HALF("0.5"), NORMAL("1.0"), ONE_AND_HALF("1.5")
}

enum class StatusBarSlot(val settingValue: String) {
    BATTERY("battery"), CLOCK("clock"), ALARM_CLOCK("alarm_clock"),
    WIFI("wifi"), MOBILE_DATA("mobile"), BLUETOOTH("bluetooth"),
    HEADSET("headset"), LOCATION("location"), NFC("nfc"),
    HOTSPOT("hotspot"), VOLUME("volume"), CAST("cast"),
    VPN("vpn"), AUTO_ROTATE("rotate"), DO_NOT_DISTURB("zen")
}

sealed interface SystemUiReadResult {
    data class Success(val value: String?) : SystemUiReadResult
    data class Failure(val reason: FailureReason) : SystemUiReadResult
}

sealed interface SystemUiOperationResult {
    data object Applied : SystemUiOperationResult
    data class Rejected(val reason: FailureReason) : SystemUiOperationResult
}

enum class FailureReason {
    SHIZUKU_UNAVAILABLE, PERMISSION_DENIED, USER_CONSENT_REQUIRED,
    UNSUPPORTED_SETTING, UNSUPPORTED_DEVICE, INVALID_VALUE, PLATFORM_ERROR
}

/**
 * Host implementation contract. Implementations must use the central Shizuku
 * authorization layer, verify user consent and compatibility, and avoid shell
 * interpolation. All methods are synchronous; call them off the UI thread.
 */
interface SystemUiSettingsGateway {
    fun read(setting: SystemUiSetting): SystemUiReadResult
    fun write(setting: SystemUiSetting, value: SystemUiSettingValue): SystemUiOperationResult
}
