// SPDX-FileCopyrightText: 2026 Krishna Kumar
// SPDX-License-Identifier: GPL-3.0-only
package com.krishna.omnishizuku.modules.ghostnetwork.recovery

import com.krishna.omnishizuku.modules.ghostnetwork.core.ConfigurationSnapshot
import com.krishna.omnishizuku.modules.ghostnetwork.core.DeviceProfile
import com.krishna.omnishizuku.modules.ghostnetwork.core.SnapshotStore
import com.krishna.omnishizuku.modules.ghostnetwork.sim.SimAndOemRegistry
import java.security.MessageDigest

class InMemorySnapshotStore : SnapshotStore {
    @Volatile
    private var snapshot: ConfigurationSnapshot? = null

    override fun readOriginalSnapshot(): ConfigurationSnapshot? = snapshot

    override fun saveOriginalSnapshot(snapshot: ConfigurationSnapshot) {
        this.snapshot = snapshot
    }

    override fun clearOriginalSnapshot() {
        this.snapshot = null
    }
}

data class RecoveryAssessment(
    val recoveryRequired: Boolean,
    val reasons: List<String>,
    val manualRecoveryInstructions: List<String>
)

class SnapshotRecoveryManager(
    private val store: SnapshotStore
) {
    fun captureOriginalIfAbsent(
        snapshotId: String,
        createdAtEpochMs: Long,
        presetId: String,
        targetSlots: List<Int>,
        simFingerprints: Map<Int, String>,
        capturedValues: Map<String, String>,
        bootCounter: Long
    ): ConfigurationSnapshot {
        val existing = store.readOriginalSnapshot()
        if (existing != null && verifyIntegrity(existing)) {
            // Never overwrite a valid original snapshot with a potentially modified state.
            return existing
        }
        val sortedValues = capturedValues.toSortedMap()
        val digest = computeSha256(presetId, targetSlots.sorted(), sortedValues)
        val created = ConfigurationSnapshot(
            snapshotId = snapshotId,
            createdAtEpochMs = createdAtEpochMs,
            presetId = presetId,
            targetSlots = targetSlots.sorted(),
            simFingerprints = simFingerprints.toSortedMap(),
            capturedValues = sortedValues,
            integritySha256 = digest,
            isCommittedActive = false,
            bootCounter = bootCounter
        )
        store.saveOriginalSnapshot(created)
        return created
    }

    fun markCommittedActive(snapshot: ConfigurationSnapshot): ConfigurationSnapshot {
        val existing = store.readOriginalSnapshot()
        val target = existing ?: snapshot
        if (!verifyIntegrity(target)) {
            throw IllegalStateException("Refusing to commit snapshot with invalid integrity checksum.")
        }
        val updated = target.copy(isCommittedActive = true)
        store.saveOriginalSnapshot(updated)
        return updated
    }

    fun readSnapshot(): ConfigurationSnapshot? = store.readOriginalSnapshot()

    fun clearSnapshot() = store.clearOriginalSnapshot()

    fun verifyIntegrity(snapshot: ConfigurationSnapshot): Boolean {
        val expected = computeSha256(
            snapshot.presetId,
            snapshot.targetSlots.sorted(),
            snapshot.capturedValues.toSortedMap()
        )
        return expected == snapshot.integritySha256
    }

    fun assessRecovery(
        currentProfile: DeviceProfile,
        currentBootCounter: Long,
        currentConfigValues: Map<String, String>
    ): RecoveryAssessment {
        val snapshot = store.readOriginalSnapshot()
            ?: return RecoveryAssessment(
                recoveryRequired = false,
                reasons = emptyList(),
                manualRecoveryInstructions = emptyList()
            )

        val reasons = mutableListOf<String>()
        val manualSteps = mutableListOf<String>()

        if (!verifyIntegrity(snapshot)) {
            reasons.add("Stored snapshot checksum verification failed.")
            manualSteps.add("Verify mobile network type and VoLTE settings manually in Android Settings.")
        }

        if (snapshot.bootCounter != currentBootCounter) {
            reasons.add("Device reboot detected while a Ghost Network snapshot was present.")
            manualSteps.add("Review current network registration and tap Restore Original Settings if needed.")
        }

        val changedSlots = SimAndOemRegistry.detectSimChanges(snapshot.simFingerprints, currentProfile)
        if (changedSlots.isNotEmpty()) {
            reasons.add("SIM configuration changed on slot(s): ${changedSlots.joinToString(", ")}.")
            manualSteps.add("Automatic restore is paused for replaced SIMs; confirm manually before restoring.")
        }

        if (!snapshot.isCommittedActive) {
            reasons.add("Previous activation did not commit cleanly (interrupted operation).")
            manualSteps.add("Run Restore Original Settings to revert any partial changes.")
        }

        val driftedKeys = snapshot.capturedValues.keys.filter { key ->
            val current = currentConfigValues[key]
            current != null && !snapshot.isCommittedActive && current != snapshot.capturedValues[key]
        }
        if (driftedKeys.isNotEmpty()) {
            reasons.add("Unexpected configuration drift detected on ${driftedKeys.size} setting key(s).")
        }

        return RecoveryAssessment(
            recoveryRequired = reasons.isNotEmpty(),
            reasons = reasons,
            manualRecoveryInstructions = manualSteps
        )
    }

    fun computeSha256(
        presetId: String,
        sortedSlots: List<Int>,
        sortedValues: Map<String, String>
    ): String {
        val payload = buildString {
            append(presetId).append('|')
            append(sortedSlots.joinToString(",")).append('|')
            sortedValues.forEach { (k, v) -> append(k).append('=').append(v).append(';') }
        }
        val bytes = MessageDigest.getInstance("SHA-256").digest(payload.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }
}
