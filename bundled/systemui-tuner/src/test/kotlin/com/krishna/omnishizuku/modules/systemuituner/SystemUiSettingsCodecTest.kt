// SPDX-FileCopyrightText: 2026 Krishna Kumar
// SPDX-License-Identifier: GPL-3.0-only
package com.krishna.omnishizuku.modules.systemuituner

import org.junit.Assert.*
import org.junit.Test

class SystemUiSettingsCodecTest {
    @Test fun toggleValuesRoundTrip() {
        val enabled = SystemUiSettingValue.Toggle(true)
        val disabled = SystemUiSettingValue.Toggle(false)
        assertEquals("1", SystemUiSettingsCodec.encode(SystemUiSetting.CLOCK_SECONDS, enabled))
        assertEquals("0", SystemUiSettingsCodec.encode(SystemUiSetting.BATTERY_PERCENT, disabled))
        assertEquals(enabled, SystemUiSettingsCodec.decode(SystemUiSetting.CLOCK_SECONDS, "1"))
        assertEquals(disabled, SystemUiSettingsCodec.decode(SystemUiSetting.BATTERY_PERCENT, "0"))
        assertNull(SystemUiSettingsCodec.decode(SystemUiSetting.CLOCK_SECONDS, "true"))
    }

    @Test fun animationScalesAreStrictlyAllowListed() {
        assertEquals("0.5", SystemUiSettingsCodec.encode(
            SystemUiSetting.WINDOW_ANIMATION_SCALE,
            SystemUiSettingValue.AnimationScale(Multiplier.HALF)
        ))
        assertEquals(
            SystemUiSettingsCodec.decode(
                SystemUiSetting.TRANSITION_ANIMATION_SCALE, "1.5"
            ),
            SystemUiSettingValue.AnimationScale(Multiplier.ONE_AND_HALF)
        )
        assertNull(SystemUiSettingsCodec.decode(SystemUiSetting.WINDOW_ANIMATION_SCALE, "0.25"))
        assertFalse(SystemUiSettingsCodec.accepts(
            SystemUiSetting.CLOCK_SECONDS,
            SystemUiSettingValue.AnimationScale(Multiplier.NORMAL)
        ))
    }

    @Test fun iconBlacklistPreservesUnknownOemTokens() {
        val decoded = SystemUiSettingsCodec.decode(
            SystemUiSetting.ICON_BLACKLIST, "wifi,carrier_custom,clock"
        ) as SystemUiSettingValue.HiddenIcons
        assertEquals(setOf(StatusBarSlot.WIFI, StatusBarSlot.CLOCK), decoded.slots)
        assertEquals(setOf("carrier_custom"), decoded.preservedUnknownSlots)
        assertEquals(
            "carrier_custom,clock,wifi",
            SystemUiSettingsCodec.encode(SystemUiSetting.ICON_BLACKLIST, decoded)
        )
        assertNull(SystemUiSettingsCodec.decode(SystemUiSetting.ICON_BLACKLIST, "wifi;rm"))
        try {
            SystemUiSettingsCodec.encode(
                SystemUiSetting.ICON_BLACKLIST,
                SystemUiSettingValue.HiddenIcons(emptySet(), setOf("bad,token"))
            )
            fail("Invalid OEM token must be rejected")
        } catch (_: IllegalArgumentException) { }
    }

    @Test fun immersiveModesOnlyEncodeKnownPolicies() {
        assertNull(SystemUiSettingsCodec.encode(
            SystemUiSetting.IMMERSIVE_POLICY,
            SystemUiSettingValue.ImmersiveMode(SystemUiSettingValue.ImmersiveMode.Mode.STANDARD)
        ))
        assertEquals(
            "immersive.full=*",
            SystemUiSettingsCodec.encode(
                SystemUiSetting.IMMERSIVE_POLICY,
                SystemUiSettingValue.ImmersiveMode(SystemUiSettingValue.ImmersiveMode.Mode.FULL)
            )
        )
        assertNull(SystemUiSettingsCodec.decode(SystemUiSetting.IMMERSIVE_POLICY, "arbitrary=value"))
    }
}
