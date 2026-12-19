// SPDX-FileCopyrightText: 2026 Krishna Kumar
// SPDX-License-Identifier: GPL-3.0-only
package com.krishna.omnishizuku.modules.ghostnetwork

import com.krishna.omnishizuku.modules.ghostnetwork.core.AllowedOperationType
import com.krishna.omnishizuku.modules.ghostnetwork.core.CapabilityStatus
import com.krishna.omnishizuku.modules.ghostnetwork.core.DeviceProfile
import com.krishna.omnishizuku.modules.ghostnetwork.core.ExecutionProvider
import com.krishna.omnishizuku.modules.ghostnetwork.core.GhostModeState
import com.krishna.omnishizuku.modules.ghostnetwork.core.OemFamily
import com.krishna.omnishizuku.modules.ghostnetwork.core.OperationExecutionResult
import com.krishna.omnishizuku.modules.ghostnetwork.core.PrivilegedCommandGateway
import com.krishna.omnishizuku.modules.ghostnetwork.core.SimSlotInfo
import com.krishna.omnishizuku.modules.ghostnetwork.core.TelephonyInspector
import com.krishna.omnishizuku.modules.ghostnetwork.core.TypedOperation
import com.krishna.omnishizuku.modules.ghostnetwork.domain.GhostNetworkController
import com.krishna.omnishizuku.modules.ghostnetwork.execution.AllowlistedCommandEngine
import com.krishna.omnishizuku.modules.ghostnetwork.presets.NetworkPresetCatalog
import com.krishna.omnishizuku.modules.ghostnetwork.recovery.InMemorySnapshotStore
import com.krishna.omnishizuku.modules.ghostnetwork.recovery.SnapshotRecoveryManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GhostNetworkControllerTest {

    private val pixelSim = SimSlotInfo(
        slotIndex = 0,
        subscriptionId = 1,
        isEmbedded = false,
        isPresent = true,
        carrierLabel = "TestCarrier",
        mobileDataEnabled = true,
        volteCapable = true,
        imsRegistered = true,
        currentNetworkType = "NR/LTE",
        fingerprintHash = "fp-slot-0-v1"
    )

    private val pixelDevice = DeviceProfile(
        manufacturer = "Google",
        model = "Pixel 9",
        androidApiLevel = 35,
        oemFamily = OemFamily.PIXEL_AOSP,
        simSlots = listOf(pixelSim)
    )

    private class FakeGateway(
        var capabilities: CapabilityStatus,
        var failOperationId: String? = null
    ) : PrivilegedCommandGateway {
        val executed = mutableListOf<TypedOperation>()
        override fun detectCapabilities(): CapabilityStatus = capabilities
        override fun execute(
            operation: TypedOperation,
            provider: ExecutionProvider,
            timeoutMs: Long
        ): OperationExecutionResult {
            executed.add(operation)
            val fail = operation.id == failOperationId
            return OperationExecutionResult(
                operationId = operation.id,
                type = operation.type,
                provider = provider,
                exitCode = if (fail) 1 else 0,
                stdout = if (fail) "" else "ok",
                stderr = if (fail) "simulated failure" else "",
                durationMs = 12L
            )
        }
    }

    private class FakeInspector(
        var profile: DeviceProfile,
        var bootCounter: Long = 1L,
        var verifyOk: Boolean = true,
        var values: Map<String, String> = mapOf("preferred_network_mode0" to "26")
    ) : TelephonyInspector {
        override fun inspectDevice(): DeviceProfile = profile
        override fun readCurrentConfigValues(slotIndices: List<Int>): Map<String, String> = values
        override fun currentBootCounter(): Long = bootCounter
        override fun verifyExpectedState(expectedValues: Map<String, String>): Boolean = verifyOk
    }

    private fun buildController(
        gateway: FakeGateway,
        inspector: FakeInspector,
        store: InMemorySnapshotStore = InMemorySnapshotStore()
    ): Pair<GhostNetworkController, SnapshotRecoveryManager> {
        val engine = AllowlistedCommandEngine(gateway)
        val recovery = SnapshotRecoveryManager(store)
        val controller = GhostNetworkController(engine, inspector, recovery)
        return controller to recovery
    }

    @Test
    fun activateAndRestoreWithShizukuCommitsSnapshotAndRestoresCleanly() {
        val gateway = FakeGateway(
            CapabilityStatus(
                provider = ExecutionProvider.SHIZUKU,
                shizukuRunning = true,
                shizukuPermissionGranted = true,
                rootAvailable = false
            )
        )
        val inspector = FakeInspector(pixelDevice)
        val (controller, recovery) = buildController(gateway, inspector)
        val preset = NetworkPresetCatalog().findById("stock-pixel")!!

        val activate = controller.activate(preset, listOf(0), explicitUserConsent = true)
        assertTrue(activate.succeeded)
        assertEquals(GhostModeState.ACTIVE, activate.state)
        assertNotNull(recovery.readSnapshot())
        assertTrue(recovery.readSnapshot()!!.isCommittedActive)

        val restore = controller.restoreOriginal(preset)
        assertTrue(restore.succeeded)
        assertEquals(GhostModeState.INACTIVE, restore.state)
        assertEquals(null, recovery.readSnapshot())
    }

    @Test
    fun activateBlocksWhenConsentMissing() {
        val gateway = FakeGateway(
            CapabilityStatus(ExecutionProvider.SHIZUKU, true, true, false)
        )
        val (controller, _) = buildController(gateway, FakeInspector(pixelDevice))
        val preset = NetworkPresetCatalog().findById("universal-android")!!

        val outcome = controller.activate(preset, listOf(0), explicitUserConsent = false)
        assertFalse(outcome.succeeded)
        assertTrue(gateway.executed.isEmpty())
    }

    @Test
    fun activateBlocksWhenShizukuPermissionDenied() {
        val gateway = FakeGateway(
            CapabilityStatus(ExecutionProvider.SHIZUKU, shizukuRunning = true, shizukuPermissionGranted = false, rootAvailable = false)
        )
        val (controller, _) = buildController(gateway, FakeInspector(pixelDevice))
        val preset = NetworkPresetCatalog().findById("universal-android")!!

        val outcome = controller.activate(preset, listOf(0), explicitUserConsent = true)
        assertFalse(outcome.succeeded)
        assertTrue(outcome.message.contains("denied", ignoreCase = true))
    }

    @Test
    fun activateRollsBackOnMandatoryFailure() {
        val preset = NetworkPresetCatalog().findById("stock-pixel")!!
        val gateway = FakeGateway(
            CapabilityStatus(ExecutionProvider.ROOT, false, false, rootAvailable = true, rootProviderName = "KernelSU"),
            failOperationId = preset.applyOperations.last().id
        )
        val (controller, _) = buildController(gateway, FakeInspector(pixelDevice))

        val outcome = controller.activate(preset, listOf(0), explicitUserConsent = true)
        assertFalse(outcome.succeeded)
        assertTrue(outcome.rolledBack)
        assertEquals(GhostModeState.INACTIVE, outcome.state)
    }

    @Test
    fun activateBlocksEmergencyPathOperations() {
        val gateway = FakeGateway(CapabilityStatus(ExecutionProvider.ROOT, false, false, true))
        val (controller, _) = buildController(gateway, FakeInspector(pixelDevice))
        val preset = NetworkPresetCatalog().findById("universal-android")!!.copy(
            applyOperations = listOf(
                TypedOperation(
                    id = "unsafe-emerg",
                    type = AllowedOperationType.SET_CELLULAR_CALL_POLICY,
                    targetValue = "off",
                    touchesEmergencyPath = true
                )
            )
        )
        val outcome = controller.activate(preset, listOf(0), explicitUserConsent = true)
        assertFalse(outcome.succeeded)
        assertTrue(gateway.executed.isEmpty())
    }

    @Test
    fun detectsSimReplacementAndPausesAutomaticRestore() {
        val gateway = FakeGateway(CapabilityStatus(ExecutionProvider.SHIZUKU, true, true, false))
        val inspector = FakeInspector(pixelDevice)
        val (controller, _) = buildController(gateway, inspector)
        val preset = NetworkPresetCatalog().findById("stock-pixel")!!

        assertTrue(controller.activate(preset, listOf(0), explicitUserConsent = true).succeeded)

        inspector.profile = pixelDevice.copy(
            simSlots = listOf(pixelSim.copy(fingerprintHash = "fp-slot-0-REPLACED"))
        )
        val restore = controller.restoreOriginal(preset)
        assertFalse(restore.succeeded)
        assertEquals(GhostModeState.RECOVERY_REQUIRED, restore.state)
    }

    @Test
    fun rebootWhileSnapshotExistsTriggersRecoveryRequired() {
        val gateway = FakeGateway(CapabilityStatus(ExecutionProvider.SHIZUKU, true, true, false))
        val inspector = FakeInspector(pixelDevice, bootCounter = 10L)
        val (controller, _) = buildController(gateway, inspector)
        val preset = NetworkPresetCatalog().findById("stock-pixel")!!

        assertTrue(controller.activate(preset, listOf(0), explicitUserConsent = true).succeeded)
        inspector.bootCounter = 11L

        val state = controller.evaluateBootOrDriftState()
        assertEquals(GhostModeState.RECOVERY_REQUIRED, state)
    }

    @Test
    fun originalSnapshotIsNeverOverwrittenBySubsequentCapture() {
        val recovery = SnapshotRecoveryManager(InMemorySnapshotStore())
        val first = recovery.captureOriginalIfAbsent(
            snapshotId = "s1",
            createdAtEpochMs = 100L,
            presetId = "universal-android",
            targetSlots = listOf(0),
            simFingerprints = mapOf(0 to "fp1"),
            capturedValues = mapOf("k" to "ORIGINAL"),
            bootCounter = 1L
        )
        val second = recovery.captureOriginalIfAbsent(
            snapshotId = "s2",
            createdAtEpochMs = 200L,
            presetId = "universal-android",
            targetSlots = listOf(0),
            simFingerprints = mapOf(0 to "fp1"),
            capturedValues = mapOf("k" to "MODIFIED"),
            bootCounter = 1L
        )
        assertEquals(first.snapshotId, second.snapshotId)
        assertEquals("ORIGINAL", second.capturedValues["k"])
    }

    @Test
    fun rejectsUnsupportedOemOrLegacyApiForModernPreset() {
        val gateway = FakeGateway(CapabilityStatus(ExecutionProvider.SHIZUKU, true, true, false))
        val legacyDevice = pixelDevice.copy(androidApiLevel = 28, oemFamily = OemFamily.LEGACY_ANDROID)
        val (controller, _) = buildController(gateway, FakeInspector(legacyDevice))
        val modernPreset = NetworkPresetCatalog().findById("stock-pixel")!!

        val outcome = controller.activate(modernPreset, listOf(0), explicitUserConsent = true)
        assertFalse(outcome.succeeded)
        assertEquals(GhostModeState.UNSUPPORTED, outcome.state)
    }
}
