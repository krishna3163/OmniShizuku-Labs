// SPDX-FileCopyrightText: 2026 Krishna Kumar
// SPDX-License-Identifier: GPL-3.0-only
package com.krishna.omnishizuku.modules.systemuituner

/**
 * Converts typed feature values to allow-listed Settings values.
 * This class never creates shell commands or accepts arbitrary setting keys.
 */
object SystemUiSettingsCodec {
    private val safeToken = Regex("[A-Za-z0-9_]+")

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

    /** Null is reserved for deleting a setting key (the STANDARD immersive policy). */
    fun encode(setting: SystemUiSetting, value: SystemUiSettingValue): String? {
        require(accepts(setting, value)) { "Value type does not match $setting" }
        return when (value) {
            is SystemUiSettingValue.Toggle -> if (value.enabled) "1" else "0"
            is SystemUiSettingValue.AnimationScale -> value.multiplier.rawValue
            is SystemUiSettingValue.HiddenIcons -> {
                require(value.preservedUnknownSlots.all(safeToken::matches)) {
                    "Invalid preserved OEM icon token"
                }
                (value.slots.map(StatusBarSlot::settingValue) + value.preservedUnknownSlots)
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

    /** Parses a value read from Android Settings into a typed value. */
    fun decode(setting: SystemUiSetting, raw: String?): SystemUiSettingValue? {
        val value = raw.orEmpty().trim()
        return when (setting) {
            SystemUiSetting.CLOCK_SECONDS,
            SystemUiSetting.BATTERY_PERCENT -> when (value) {
                "1" -> SystemUiSettingValue.Toggle(true)
                "0", "" -> SystemUiSettingValue.Toggle(false)
                else -> null
            }
            SystemUiSetting.WINDOW_ANIMATION_SCALE,
            SystemUiSetting.TRANSITION_ANIMATION_SCALE,
            SystemUiSetting.ANIMATOR_DURATION_SCALE ->
                Multiplier.entries.firstOrNull { it.rawValue == value }
                    ?.let(SystemUiSettingValue::AnimationScale)
            SystemUiSetting.ICON_BLACKLIST -> {
                val tokens = value.split(',').map(String::trim).filter(String::isNotEmpty)
                if (tokens.any { !safeToken.matches(it) }) return null
                val known = StatusBarSlot.entries.associateBy(StatusBarSlot::settingValue)
                val knownSlots = tokens.mapNotNull(known::get).toSet()
                val unknown = tokens.filterNot(known::containsKey).toSet()
                SystemUiSettingValue.HiddenIcons(knownSlots, unknown)
            }
            SystemUiSetting.IMMERSIVE_POLICY -> {
                val mode = when (value) {
                    "", "null" -> SystemUiSettingValue.ImmersiveMode.Mode.STANDARD
                    "immersive.full=*" -> SystemUiSettingValue.ImmersiveMode.Mode.FULL
                    "immersive.status=*" -> SystemUiSettingValue.ImmersiveMode.Mode.HIDE_STATUS
                    "immersive.navigation=*" -> SystemUiSettingValue.ImmersiveMode.Mode.HIDE_NAVIGATION
                    else -> return null
                }
                SystemUiSettingValue.ImmersiveMode(mode)
            }
        }
    }
}
