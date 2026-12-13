// SPDX-FileCopyrightText: 2026 Krishna Kumar
// SPDX-License-Identifier: GPL-3.0-only
package com.krishna.omnishizuku.modules.dolphyhardwarelab

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HardwareDiagnosticsTest {
    @Test fun scannerReturnsOneReportPerCapability() {
        val inventory = HardwareInventoryScanner.scan { capability ->
            CapabilityReport(capability, CapabilityState.AVAILABLE)
        }
        assertEquals(HardwareCapability.entries.size, inventory.reports.size)
        assertEquals(HardwareCapability.entries.toSet(), inventory.available())
    }

    @Test fun probeExceptionsBecomeUnknownInsteadOfCrashing() {
        val inventory = HardwareInventoryScanner.scan { throw IllegalStateException("probe error") }
        assertTrue(inventory.reports.all { it.state == CapabilityState.UNKNOWN })
    }

    @Test fun diagnosticsExplainPermissionAndMissingHardware() {
        val inventory = HardwareInventory(listOf(
            CapabilityReport(HardwareCapability.NFC, CapabilityState.PERMISSION_REQUIRED),
            CapabilityReport(HardwareCapability.INFRARED, CapabilityState.UNAVAILABLE)
        ))
        val findings = HardwareDiagnostics.evaluate(inventory)
        assertEquals(2, findings.size)
        assertTrue(findings.any { it.code == "permission-required-nfc" })
        assertTrue(findings.any { it.code == "hardware-unavailable-infrared" })
    }

    @Test fun mismatchedProbeResultIsMarkedUnknown() {
        val inventory = HardwareInventoryScanner.scan { _ ->
            CapabilityReport(HardwareCapability.NFC, CapabilityState.AVAILABLE)
        }
        assertEquals(CapabilityState.UNKNOWN, inventory.stateOf(HardwareCapability.BLUETOOTH))
    }

    @Test fun inventoryIncludesMotionAndEnvironmentSensors() {
        val expected = setOf(
            HardwareCapability.ACCELEROMETER,
            HardwareCapability.GYROSCOPE,
            HardwareCapability.MAGNETOMETER,
            HardwareCapability.PROXIMITY,
            HardwareCapability.LIGHT_SENSOR,
            HardwareCapability.BAROMETER,
            HardwareCapability.STEP_COUNTER
        )
        assertTrue(HardwareCapability.entries.toSet().containsAll(expected))
        val inventory = HardwareInventoryScanner.scan { capability ->
            CapabilityReport(
                capability,
                if (capability in expected) CapabilityState.AVAILABLE else CapabilityState.UNAVAILABLE
            )
        }
        assertEquals(expected, inventory.available().intersect(expected))
    }

    @Test fun summaryCountsAllCapabilityStates() {
        val inventory = HardwareInventory(listOf(
            CapabilityReport(HardwareCapability.NFC, CapabilityState.AVAILABLE),
            CapabilityReport(HardwareCapability.BLUETOOTH, CapabilityState.UNAVAILABLE),
            CapabilityReport(HardwareCapability.CAMERA, CapabilityState.PERMISSION_REQUIRED),
            CapabilityReport(HardwareCapability.WIFI, CapabilityState.UNKNOWN)
        ))
        val summary = HardwareDiagnostics.summarize(inventory)
        assertEquals(1, summary.availableCount)
        assertEquals(1, summary.unavailableCount)
        assertEquals(1, summary.permissionRequiredCount)
        assertEquals(1, summary.unknownCount)
        assertEquals(3, summary.findings.size)
    }
}
