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
}
