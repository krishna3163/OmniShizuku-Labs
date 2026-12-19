// SPDX-FileCopyrightText: 2026 Krishna Kumar
// SPDX-License-Identifier: GPL-3.0-only
package com.krishna.omnishizuku.modules.ghostnetwork.core

enum class ExecutionProvider {
    SHIZUKU,
    ROOT,
    ADB_LOCAL,
    UNAVAILABLE
}

enum class GhostModeState {
    ACTIVE,
    INACTIVE,
    UNKNOWN,
    UNSUPPORTED,
    TRANSITIONING,
    RECOVERY_REQUIRED
}

enum class OperationRisk {
    LOW,
    MEDIUM,
    HIGH,
    BLOCKED
}

enum class OemFamily {
    PIXEL_AOSP,
    SAMSUNG_ONE_UI,
    XIAOMI_HYPER_OS,
    ONEPLUS_OXYGEN_OS,
    VIVO_IQOO,
    LEGACY_ANDROID,
    OTHER_AOSP
}

enum class AllowedOperationType {
    QUERY_NETWORK_STATE,
    QUERY_IMS_CAPABILITY,
    SET_PREFERRED_NETWORK_TYPE,
    SET_CELLULAR_CALL_POLICY,
    SET_IMS_VOICE_STATE,
    SET_MOBILE_DATA_KEEP_ALIVE,
    RESTORE_NETWORK_TYPE,
    RESTORE_CELLULAR_CALL_POLICY,
    RESTORE_IMS_VOICE_STATE,
    RESTORE_MOBILE_DATA_KEEP_ALIVE
}

data class CapabilityStatus(
    val provider: ExecutionProvider,
    val shizukuRunning: Boolean,
    val shizukuPermissionGranted: Boolean,
    val rootAvailable: Boolean,
    val rootProviderName: String? = null,
    val adbLocalAvailable: Boolean = false,
    val supportsPerSimControl: Boolean = true,
    val supportsImsInspection: Boolean = true,
    val supportsVoiceSuppression: Boolean = true,
    val emergencyCallGuardActive: Boolean = true,
    val notes: List<String> = emptyList()
)

data class SimSlotInfo(
    val slotIndex: Int,
    val subscriptionId: Int,
    val isEmbedded: Boolean,
    val isPresent: Boolean,
    val carrierLabel: String,
    val mobileDataEnabled: Boolean,
    val volteCapable: Boolean,
    val imsRegistered: Boolean,
    val currentNetworkType: String,
    val fingerprintHash: String
)

data class DeviceProfile(
    val manufacturer: String,
    val model: String,
    val androidApiLevel: Int,
    val oemFamily: OemFamily,
    val simSlots: List<SimSlotInfo>
)

data class TypedOperation(
    val id: String,
    val type: AllowedOperationType,
    val targetSlotIndex: Int? = null,
    val targetValue: String,
    val mandatory: Boolean = true,
    val requiresRoot: Boolean = false,
    val touchesEmergencyPath: Boolean = false
)

data class OperationExecutionResult(
    val operationId: String,
    val type: AllowedOperationType,
    val provider: ExecutionProvider,
    val exitCode: Int,
    val stdout: String,
    val stderr: String,
    val durationMs: Long,
    val timedOut: Boolean = false
) {
    val succeeded: Boolean get() = exitCode == 0 && !timedOut
}

data class ConfigurationSnapshot(
    val snapshotId: String,
    val createdAtEpochMs: Long,
    val presetId: String,
    val targetSlots: List<Int>,
    val simFingerprints: Map<Int, String>,
    val capturedValues: Map<String, String>,
    val integritySha256: String,
    val isCommittedActive: Boolean,
    val bootCounter: Long = 0L
)

data class EmergencySafetyCheck(
    val allowed: Boolean,
    val blockingReason: String? = null,
    val warningMessage: String = "Emergency calling must remain available on all supported configurations."
)

data class CommandLogEntry(
    val timestampEpochMs: Long,
    val provider: ExecutionProvider,
    val operationName: String,
    val exitCode: Int,
    val succeeded: Boolean,
    val summary: String,
    val errorDetail: String? = null
)

data class WorkProfileStatus(
    val hasManagedProfile: Boolean,
    val isControlledViaSupportedApi: Boolean,
    val detail: String
)
