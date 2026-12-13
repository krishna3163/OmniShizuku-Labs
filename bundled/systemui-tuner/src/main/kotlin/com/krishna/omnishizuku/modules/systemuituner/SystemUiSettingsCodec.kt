// SPDX-FileCopyrightText: 2026 Krishna Kumar
// SPDX-License-Identifier: GPL-3.0-only
// SPDX-FileCopyrightText: 2026 Krishna Kumar
// SPDX-License-Identifier: GPL-3.0-only
package com.krishna.omnishizuku.modules.systemuituner

/**
 * Converts typed feature values into a Settings value for the host adapter.
 * A null result means delete/reset the key; it never means execute a command.
 */
object SystemUiSettingsCodec {
    fun accepts(setting: SystemUiSetting, value: SystemUiSettingValue): Boolean =
        when (value) {
            is SystemUiSettingValue.Toggle ->
                setting == SystemUiSetting.CLOCK_SECONDS ||
                    setting == SystemUiSetting.BATTERY_PERCENT
            is SystemUiSettingValue.AnimationScale ->
                setting == SystemUiSetting.WINDOW_ANIMATION_SCALE ||
                    setting == SystemUiSetting.TRANSITION_ANIMATION_SCALE ||
                    setting == SystemUiSetting.ANIMATOR_DURATION_SCALE
            is SystemUiSettingValue.HiddenIcons -> setting == SystemUiSetting.ICON_BLACKLIST
            is SystemUiSettingValue.ImmersiveMode -> setting == SystemUiSetting.IMMERSIVE_POLICY
        }

    fun encode(setting: SystemUiSetting, value: SystemUiSettingValue): String? {
        if (!accepts(setting, value)) return null
        return when (value) {
            is SystemUiSettingValue.Toggle -> if (value.enabled) "1" else "0"
            is SystemUiSettingValue.AnimationScale -> value.multiplier.rawValue
            is SystemUiSettingValue.HiddenIcons -> {
                if (value.preservedUnknownSlots.any { !it.matches(Regex("[A-Za-z0-9_]+")) }) {
                    return null
                }
                (value.slots.map { it.settingValue } + value.preservedUnknownSlots)
                    .distinct().sorted().joinToString(",")
            }
            is SystemUiSettingValue.ImmersiveMode -> when (value.mode) {
                SystemUiSettingValue.ImmersiveMode.Mode.STANDARD -> null
                SystemUiSettingValue.ImmersiveMode.Mode.FULL -> "immersive.full=*"
                SystemUiSettingValue.ImmersiveMode.Mode.HIDE_STATUS -> "immersive.status=*"
                SystemUiSettingValue.ImmersiveMode.Mode.HIDE_NAVIGATION -> "immersive.navigation=*"
            }
        }
    }
}
