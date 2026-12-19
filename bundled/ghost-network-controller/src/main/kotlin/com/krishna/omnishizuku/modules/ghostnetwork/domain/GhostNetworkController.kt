// SPDX-FileCopyrightText: 2026 Krishna Kumar
// SPDX-License-Identifier: GPL-3.0-only
package com.krishna.omnishizuku.modules.ghostnetwork.domain

import com.krishna.omnishizuku.modules.ghostnetwork.core.EmergencySafetyCheck
import com.krishna.omnishizuku.modules.ghostnetwork.core.ExecutionProvider
import com.krishna.omnishizuku.modules.ghostnetwork.core.GhostModeState
import com.krishna.omnishizuku.modules.ghostnetwork.core.GhostNetworkEventListener
import com.krishna.omnishizuku.modules.ghostnetwork.core.SessionRecorder
import com.krishna.omnishizuku.modules.ghostnetwork.core.TelephonyInspector
import com.krishna.omnishizuku.modules.ghostnetwork.execution.AllowlistedCommandEngine
import com.krishna.omnishizuku.modules.ghostnetwork.presets.NetworkPreset
import com.krishna.omnishizuku.modules.ghostnetwork.recovery.SnapshotRecoveryManager
import com.krishna.omnishizuku.modules.ghostnetwork.sim.SimAndOemRegistry
import java.util.UUID

data class TransitionOutcome(
    val succeeded: Boolean,
    val state: GhostModeState,
    val message: String,
    val rolledBack: Boolean = false
)

class GhostNetworkController(
    private val commandEngine: AllowlistedCommandEngine,
    private val inspector: TelephonyInspector,
    private val recoveryManager: SnapshotRecoveryManager,
    private val sessionRecorder: SessionRecorder? = null,
    private val eventListener: GhostNetworkEventListener? = null,
    private val clockMs: () -> Long = { System.currentTimeMillis() }
) {
    @Volatile
    var currentState: GhostModeState = GhostModeState.INACTIVE
        private set

    fun evaluateEmergencySafety(preset: NetworkPreset): EmergencySafetyCheck {
        if (preset.applyOperations.any { it.touchesEmergencyPath }) {
            return EmergencySafetyCheck(
                allowed = false,
                blockingReason = "Blocked: planned operation touches emergency calling paths."
            )
        }
        return EmergencySafetyCheck(
            allowed = true,
            warningMessage = "Emergency calling must remain available. Confirm carrier behavior after applying."
        )
    }

    /**
     * Transactional activation flow:
     * 1. Acquire concurrency lock.
     * 2. Validate device capabilities & OEM compatibility.
     * 3. Enforce emergency calling guard & explicit user consent.
     * 4. Capture original configuration snapshot (never overwriting a valid one).
     * 5. Execute allowlisted operations.
     * 6. Verify resulting state.
     * 7. Commit snapshot as active ONLY after verification succeeds.
     * 8. Roll back on any mandatory failure.
     */
    fun activate(
        preset: NetworkPreset,
        targetSlots: List<Int>,
        explicitUserConsent: Boolean
    ): TransitionOutcome {
        if (!commandEngine.tryAcquireLock()) {
            return TransitionOutcome(
                succeeded = false,
                state = currentState,
                message = "Another Ghost Network operation is already running."
            )
        }
        try {
            if (!explicitUserConsent) {
                return TransitionOutcome(
                    succeeded = false,
                    state = currentState,
                    message = "Explicit user confirmation is required before privileged network operations."
                )
            }

            val safety = evaluateEmergencySafety(preset)
            if (!safety.allowed) {
                sessionRecorder?.onOperationFailed(clockMs(), safety.blockingReason ?: "Emergency guard block")
                return TransitionOutcome(
                    succeeded = false,
                    state = GhostModeState.INACTIVE,
                    message = safety.blockingReason ?: "Operation blocked for emergency calling safety."
                )
            }

            val device = inspector.inspectDevice()
            if (device.oemFamily !in preset.supportedOems || device.androidApiLevel !in preset.minApiLevel..preset.maxApiLevel) {
                updateState(GhostModeState.UNSUPPORTED, "Preset ${preset.name} is not compatible with this device.")
                return TransitionOutcome(
                    succeeded = false,
                    state = GhostModeState.UNSUPPORTED,
                    message = "Preset '${preset.name}' does not support ${device.manufacturer} (API ${device.androidApiLevel})."
                )
            }

            val activeSlots = SimAndOemRegistry.activeSimSlots(device)
            val resolvedSlots = targetSlots.filter { slot -> activeSlots.any { it.slotIndex == slot } }
            if (resolvedSlots.isEmpty()) {
                return TransitionOutcome(
                    succeeded = false,
                    state = currentState,
                    message = "No active target SIM slot available."
                )
            }

            val capabilities = commandEngine.detectCapabilities()
            val requiresRoot = preset.applyOperations.any { it.requiresRoot }
            val provider = commandEngine.selectBestProvider(capabilities, requiresRoot)
            if (provider == ExecutionProvider.UNAVAILABLE) {
                return TransitionOutcome(
                    succeeded = false,
                    state = currentState,
                    message = if (capabilities.shizukuRunning && !capabilities.shizukuPermissionGranted) {
                        "Shizuku permission denied."
                    } else {
                        "No authorized execution provider (Shizuku or Root) available."
                    }
                )
            }

            updateState(GhostModeState.TRANSITIONING, "Applying ${preset.name}...")

            val originalValues = inspector.readCurrentConfigValues(resolvedSlots)
            val fingerprints = activeSlots
                .filter { it.slotIndex in resolvedSlots }
                .associate { it.slotIndex to it.fingerprintHash }

            val snapshot = recoveryManager.captureOriginalIfAbsent(
                snapshotId = UUID.randomUUID().toString(),
                createdAtEpochMs = clockMs(),
                presetId = preset.id,
                targetSlots = resolvedSlots,
                simFingerprints = fingerprints,
                capturedValues = originalValues,
                bootCounter = inspector.currentBootCounter()
            )

            for (operation in preset.applyOperations) {
                val result = commandEngine.executeSingle(operation, provider)
                if (!result.succeeded && operation.mandatory) {
                    sessionRecorder?.onOperationFailed(clockMs(), result.stderr.ifBlank { "Mandatory op failed" })
                    val rolledBack = rollbackInternal(preset, provider)
                    val finalState = if (rolledBack) GhostModeState.INACTIVE else GhostModeState.RECOVERY_REQUIRED
                    updateState(finalState, if (rolledBack) "Operation failed; original state restored." else "Rollback failed; manual recovery required.")
                    return TransitionOutcome(
                        succeeded = false,
                        state = finalState,
                        message = "Failed applying ${operation.type.name}: ${result.stderr}",
                        rolledBack = rolledBack
                    )
                }
            }

            val verified = inspector.verifyExpectedState(originalValues)
            if (!verified) {
                val rolledBack = rollbackInternal(preset, provider)
                val finalState = if (rolledBack) GhostModeState.INACTIVE else GhostModeState.RECOVERY_REQUIRED
                updateState(finalState, "Verification failed.")
                return TransitionOutcome(
                    succeeded = false,
                    state = finalState,
                    message = "Post-apply state verification failed.",
                    rolledBack = rolledBack
                )
            }

            recoveryManager.markCommittedActive(snapshot)
            sessionRecorder?.onSessionStarted(clockMs(), preset.id, resolvedSlots)
            updateState(GhostModeState.ACTIVE, "Ghost Network Controller active (${preset.name}).")
            return TransitionOutcome(
                succeeded = true,
                state = GhostModeState.ACTIVE,
                message = "Applied ${preset.name} safely via ${provider.name}."
            )
        } finally {
            commandEngine.releaseLock()
        }
    }

    fun restoreOriginal(preset: NetworkPreset): TransitionOutcome {
        if (!commandEngine.tryAcquireLock()) {
            return TransitionOutcome(
                succeeded = false,
                state = currentState,
                message = "Another Ghost Network operation is already running."
            )
        }
        try {
            val snapshot = recoveryManager.readSnapshot()
                ?: run {
                    updateState(GhostModeState.INACTIVE, "No active snapshot to restore.")
                    return TransitionOutcome(
                        succeeded = true,
                        state = GhostModeState.INACTIVE,
                        message = "Already inactive; no snapshot stored."
                    )
                }

            val device = inspector.inspectDevice()
            val changedSlots = SimAndOemRegistry.detectSimChanges(snapshot.simFingerprints, device)
            if (changedSlots.isNotEmpty()) {
                updateState(GhostModeState.RECOVERY_REQUIRED, "SIM replacement detected on slot(s) ${changedSlots.joinToString(",")}.")
                return TransitionOutcome(
                    succeeded = false,
                    state = GhostModeState.RECOVERY_REQUIRED,
                    message = "SIM replacement detected; manual confirmation required before restoring."
                )
            }

            val capabilities = commandEngine.detectCapabilities()
            val provider = commandEngine.selectBestProvider(capabilities, requiresRoot = false)
            if (provider == ExecutionProvider.UNAVAILABLE) {
                updateState(GhostModeState.RECOVERY_REQUIRED, "No execution provider available to restore snapshot.")
                return TransitionOutcome(
                    succeeded = false,
                    state = GhostModeState.RECOVERY_REQUIRED,
                    message = "Cannot restore without an authorized execution provider."
                )
            }

            val restored = rollbackInternal(preset, provider)
            sessionRecorder?.onRecoveryExecuted(clockMs(), restored)
            if (restored) {
                recoveryManager.clearSnapshot()
                sessionRecorder?.onSessionEnded(clockMs(), true)
                updateState(GhostModeState.INACTIVE, "Original configuration restored.")
                return TransitionOutcome(
                    succeeded = true,
                    state = GhostModeState.INACTIVE,
                    message = "Original settings restored cleanly."
                )
            } else {
                sessionRecorder?.onOperationFailed(clockMs(), "Restore failed")
                updateState(GhostModeState.RECOVERY_REQUIRED, "Restore failed; manual recovery required.")
                return TransitionOutcome(
                    succeeded = false,
                    state = GhostModeState.RECOVERY_REQUIRED,
                    message = "Automatic restore failed. Follow manual recovery steps in Recovery Center."
                )
            }
        } finally {
            commandEngine.releaseLock()
        }
    }

    fun evaluateBootOrDriftState(): GhostModeState {
        val device = inspector.inspectDevice()
        val slots = SimAndOemRegistry.activeSimSlots(device).map { it.slotIndex }
        val assessment = recoveryManager.assessRecovery(
            currentProfile = device,
            currentBootCounter = inspector.currentBootCounter(),
            currentConfigValues = inspector.readCurrentConfigValues(slots)
        )
        if (assessment.recoveryRequired) {
            updateState(GhostModeState.RECOVERY_REQUIRED, assessment.reasons.joinToString(" "))
        }
        return currentState
    }

    private fun rollbackInternal(preset: NetworkPreset, provider: ExecutionProvider): Boolean {
        var allSucceeded = true
        for (op in preset.restoreOperations) {
            val res = commandEngine.executeSingle(op, provider)
            if (!res.succeeded) {
                allSucceeded = false
            }
        }
        return allSucceeded
    }

    private fun updateState(next: GhostModeState, message: String) {
        currentState = next
        eventListener?.onStateChanged(next, message)
    }
}
