// SPDX-FileCopyrightText: 2026 Krishna Kumar
// SPDX-License-Identifier: GPL-3.0-only
package com.krishna.omnishizuku.modules.systemuituner

import org.junit.Assert.*
import org.junit.Test

class GuardedSystemUiSettingsGatewayTest {
    private class FakeBackend : SystemUiSettingsBackend {
        var available = true
        var permission = true
        var consent = true
        var supported = true
        var stored: String? = "0"
        var lastTable: SettingsTable? = null
        var lastKey: String? = null
        var lastValue: String? = "not-written"

        override fun isShizukuAvailable() = available
        override fun hasShizukuPermission() = permission
        override fun hasUserConsent(setting: SystemUiSetting) = consent
        override fun supports(setting: SystemUiSetting) = supported
        override fun read(table: SettingsTable, key: String): String? {
            lastTable = table
            lastKey = key
            return stored
        }
        override fun write(table: SettingsTable, key: String, value: String?) {
            lastTable = table
            lastKey = key
            lastValue = value
            stored = value
        }
    }

    @Test fun blocksWhenShizukuIsUnavailable() {
        val backend = FakeBackend().apply { available = false }
        val gateway = GuardedSystemUiSettingsGateway(backend)
        assertEquals(
            SystemUiReadResult.Failure(FailureReason.SHIZUKU_UNAVAILABLE),
            gateway.read(SystemUiSetting.CLOCK_SECONDS)
        )
        assertEquals(
            SystemUiOperationResult.Rejected(FailureReason.SHIZUKU_UNAVAILABLE),
            gateway.write(SystemUiSetting.CLOCK_SECONDS, SystemUiSettingValue.Toggle(true))
        )
    }

    @Test fun blocksWithoutPermissionOrExplicitConsent() {
        val noPermission = FakeBackend().apply { permission = false }
        assertEquals(
            SystemUiOperationResult.Rejected(FailureReason.PERMISSION_DENIED),
            GuardedSystemUiSettingsGateway(noPermission).write(
                SystemUiSetting.CLOCK_SECONDS, SystemUiSettingValue.Toggle(true)
            )
        )
        val noConsent = FakeBackend().apply { consent = false }
        assertEquals(
            SystemUiOperationResult.Rejected(FailureReason.USER_CONSENT_REQUIRED),
            GuardedSystemUiSettingsGateway(noConsent).write(
                SystemUiSetting.CLOCK_SECONDS, SystemUiSettingValue.Toggle(true)
            )
        )
    }

    @Test fun writesOnlyAllowListedTableKeyAndValue() {
        val backend = FakeBackend()
        val gateway = GuardedSystemUiSettingsGateway(backend)
        assertEquals(
            SystemUiOperationResult.Applied,
            gateway.write(SystemUiSetting.CLOCK_SECONDS, SystemUiSettingValue.Toggle(true))
        )
        assertEquals(SettingsTable.SECURE, backend.lastTable)
        assertEquals("clock_seconds", backend.lastKey)
        assertEquals("1", backend.lastValue)
    }

    @Test fun rejectsMismatchedValuesAndUnsupportedSettings() {
        val backend = FakeBackend()
        val gateway = GuardedSystemUiSettingsGateway(backend)
        assertEquals(
            SystemUiOperationResult.Rejected(FailureReason.INVALID_VALUE),
            gateway.write(
                SystemUiSetting.CLOCK_SECONDS,
                SystemUiSettingValue.AnimationScale(Multiplier.NORMAL)
            )
        )
        backend.supported = false
        assertEquals(
            SystemUiReadResult.Failure(FailureReason.UNSUPPORTED_SETTING),
            gateway.read(SystemUiSetting.CLOCK_SECONDS)
        )
    }

    @Test fun iconBlacklistCannotDropExistingUnknownOemTokens() {
        val backend = FakeBackend().apply { stored = "wifi,carrier_custom" }
        val result = GuardedSystemUiSettingsGateway(backend).write(
            SystemUiSetting.ICON_BLACKLIST,
            SystemUiSettingValue.HiddenIcons(setOf(StatusBarSlot.CLOCK))
        )
        assertEquals(SystemUiOperationResult.Rejected(FailureReason.INVALID_VALUE), result)
        assertEquals("wifi,carrier_custom", backend.stored)
    }

    @Test fun iconBlacklistAllowsChangingKnownIconsWhilePreservingOemTokens() {
        val backend = FakeBackend().apply { stored = "wifi,carrier_custom" }
        val result = GuardedSystemUiSettingsGateway(backend).write(
            SystemUiSetting.ICON_BLACKLIST,
            SystemUiSettingValue.HiddenIcons(
                setOf(StatusBarSlot.CLOCK),
                setOf("carrier_custom")
            )
        )
        assertEquals(SystemUiOperationResult.Applied, result)
        assertEquals("carrier_custom,clock", backend.stored)
    }

    @Test fun immersiveWriteRejectsCompoundOrUnknownExistingPolicy() {
        val backend = FakeBackend().apply { stored = "immersive.full=apps,-com.example" }
        val result = GuardedSystemUiSettingsGateway(backend).write(
            SystemUiSetting.IMMERSIVE_POLICY,
            SystemUiSettingValue.ImmersiveMode(SystemUiSettingValue.ImmersiveMode.Mode.STANDARD)
        )
        assertEquals(SystemUiOperationResult.Rejected(FailureReason.UNSUPPORTED_SETTING), result)
        assertEquals("immersive.full=apps,-com.example", backend.stored)
    }

    @Test fun standardImmersiveModeDeletesOnlyThePolicyKey() {
        val backend = FakeBackend().apply { stored = "" }
        val result = GuardedSystemUiSettingsGateway(backend).write(
            SystemUiSetting.IMMERSIVE_POLICY,
            SystemUiSettingValue.ImmersiveMode(SystemUiSettingValue.ImmersiveMode.Mode.STANDARD)
        )
        assertEquals(SystemUiOperationResult.Applied, result)
        assertNull(backend.lastValue)
        assertEquals("policy_control", backend.lastKey)
    }
}
