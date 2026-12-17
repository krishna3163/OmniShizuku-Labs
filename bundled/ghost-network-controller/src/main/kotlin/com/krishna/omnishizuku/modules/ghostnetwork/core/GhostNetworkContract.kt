// SPDX-FileCopyrightText: 2026 Krishna Kumar
// SPDX-License-Identifier: GPL-3.0-only
package com.krishna.omnishizuku.modules.ghostnetwork.core

/**
 * Host-owned execution and inspection contracts.
 *
 * The OmniShizuku host application retains sole ownership of Shizuku binding,
 * root provider consent, lifecycle, and privileged IPC. This module never
 * creates a second Shizuku manager or runs unrestricted shell commands.
 */
interface PrivilegedCommandGateway {
    fun detectCapabilities(): CapabilityStatus
    fun execute(
        operation: TypedOperation,
        provider: ExecutionProvider,
        timeoutMs: Long
    ): OperationExecutionResult
}

interface TelephonyInspector {
    fun inspectDevice(): DeviceProfile
    fun readCurrentConfigValues(slotIndices: List<Int>): Map<String, String>
    fun currentBootCounter(): Long
    fun verifyExpectedState(expectedValues: Map<String, String>): Boolean
}

interface SnapshotStore {
    fun readOriginalSnapshot(): ConfigurationSnapshot?
    fun saveOriginalSnapshot(snapshot: ConfigurationSnapshot)
    fun clearOriginalSnapshot()
}

interface SessionRecorder {
    fun onSessionStarted(epochMs: Long, presetId: String, targetSlots: List<Int>)
    fun onSessionEnded(epochMs: Long, succeeded: Boolean)
    fun onOperationFailed(epochMs: Long, reason: String)
    fun onRecoveryExecuted(epochMs: Long, succeeded: Boolean)
}

interface GhostNetworkEventListener {
    fun onStateChanged(state: GhostModeState, message: String)
    fun onLogRecorded(entry: CommandLogEntry)
}
