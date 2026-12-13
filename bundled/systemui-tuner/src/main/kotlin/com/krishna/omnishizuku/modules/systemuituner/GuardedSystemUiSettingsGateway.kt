// SPDX-FileCopyrightText: 2026 Krishna Kumar
// SPDX-License-Identifier: GPL-3.0-only
package com.krishna.omnishizuku.modules.systemuituner

/**
 * Narrow privileged boundary implemented by the host app using its central
 * Shizuku service. No raw shell string or arbitrary setting key is exposed.
 */
interface SystemUiSettingsBackend {
    fun isShizukuAvailable(): Boolean
    fun hasShizukuPermission(): Boolean
    fun hasUserConsent(setting: SystemUiSetting): Boolean
    fun supports(setting: SystemUiSetting): Boolean
    fun read(table: SettingsTable, key: String): String?
    /** A null value means delete/reset only this allow-listed key. */
    fun write(table: SettingsTable, key: String, value: String?)
}

sealed interface SystemUiAccessState {
    data object Unconfigured : SystemUiAccessState
    data object Ready : SystemUiAccessState
    data class Blocked(val reason: FailureReason) : SystemUiAccessState
}

/**
 * Validates authorization, compatibility, consent and value types before
 * forwarding an operation to the host backend.
 */
class GuardedSystemUiSettingsGateway(
    private val backend: SystemUiSettingsBackend
) : SystemUiSettingsGateway {

    override fun accessState(): SystemUiAccessState = when {
        !safeCheck(backend::isShizukuAvailable) ->
            SystemUiAccessState.Blocked(FailureReason.SHIZUKU_UNAVAILABLE)
        !safeCheck(backend::hasShizukuPermission) ->
            SystemUiAccessState.Blocked(FailureReason.PERMISSION_DENIED)
        else -> SystemUiAccessState.Ready
    }

    override fun read(setting: SystemUiSetting): SystemUiReadResult {
        val access = accessState()
        if (access is SystemUiAccessState.Blocked) return SystemUiReadResult.Failure(access.reason)
        return try {
            if (!backend.supports(setting)) SystemUiReadResult.Failure(FailureReason.UNSUPPORTED_SETTING)
            else SystemUiReadResult.Success(backend.read(setting.table, setting.key))
        } catch (_: SecurityException) {
            SystemUiReadResult.Failure(FailureReason.PERMISSION_DENIED)
        } catch (_: UnsupportedOperationException) {
            SystemUiReadResult.Failure(FailureReason.UNSUPPORTED_SETTING)
        } catch (_: Exception) {
            SystemUiReadResult.Failure(FailureReason.PLATFORM_ERROR)
        }
    }

    override fun write(
        setting: SystemUiSetting,
        value: SystemUiSettingValue
    ): SystemUiOperationResult {
        val access = accessState()
        if (access is SystemUiAccessState.Blocked) return SystemUiOperationResult.Rejected(access.reason)
        if (!SystemUiSettingsCodec.accepts(setting, value)) {
            return SystemUiOperationResult.Rejected(FailureReason.INVALID_VALUE)
        }
        return try {
            when {
                !backend.supports(setting) ->
                    SystemUiOperationResult.Rejected(FailureReason.UNSUPPORTED_SETTING)
                !backend.hasUserConsent(setting) ->
                    SystemUiOperationResult.Rejected(FailureReason.USER_CONSENT_REQUIRED)
                else -> {
                    // Never overwrite opaque OEM icon tokens or compound immersive policies.
                    when (setting) {
                        SystemUiSetting.ICON_BLACKLIST -> {
                            val current = backend.read(setting.table, setting.key)
                            val existing = SystemUiSettingsCodec.decode(setting, current)
                                as? SystemUiSettingValue.HiddenIcons
                                ?: return SystemUiOperationResult.Rejected(FailureReason.INVALID_VALUE)
                            val requested = value as? SystemUiSettingValue.HiddenIcons
                                ?: return SystemUiOperationResult.Rejected(FailureReason.INVALID_VALUE)
                            if (!requested.preservedUnknownSlots.containsAll(existing.preservedUnknownSlots)) {
                                return SystemUiOperationResult.Rejected(FailureReason.INVALID_VALUE)
                            }
                        }
                        SystemUiSetting.IMMERSIVE_POLICY -> {
                            val current = backend.read(setting.table, setting.key)
                            if (SystemUiSettingsCodec.decode(setting, current) == null) {
                                return SystemUiOperationResult.Rejected(FailureReason.UNSUPPORTED_SETTING)
                            }
                        }
                        else -> Unit
                    }
                    val encoded = try {
                        SystemUiSettingsCodec.encode(setting, value)
                    } catch (_: IllegalArgumentException) {
                        return SystemUiOperationResult.Rejected(FailureReason.INVALID_VALUE)
                    }
                    backend.write(setting.table, setting.key, encoded)
                    SystemUiOperationResult.Applied
                }
            }
        } catch (_: SecurityException) {
            SystemUiOperationResult.Rejected(FailureReason.PERMISSION_DENIED)
        } catch (_: UnsupportedOperationException) {
            SystemUiOperationResult.Rejected(FailureReason.UNSUPPORTED_SETTING)
        } catch (_: Exception) {
            SystemUiOperationResult.Rejected(FailureReason.PLATFORM_ERROR)
        }
    }

    private inline fun safeCheck(check: () -> Boolean): Boolean =
        try { check() } catch (_: Exception) { false }
}
