// SPDX-FileCopyrightText: 2026 Krishna Kumar
// SPDX-License-Identifier: GPL-3.0-only
package com.krishna.omnishizuku.modules.dolphyhardwarelab

object DolphyHardwareLabModule {
    const val ID = "dolphy-hardware-lab"
    const val NAME = "Dolphy Hardware Lab"
    const val VERSION = "0.1.0"
    const val MIN_ANDROID_API = 26
}

enum class HardwareCapability {
    NFC, BLUETOOTH, BLE, INFRARED, USB_HOST, WIFI, GPS, CAMERA, MICROPHONE
}

enum class CapabilityState { AVAILABLE, UNAVAILABLE, PERMISSION_REQUIRED, UNKNOWN }

data class CapabilityReport(
    val capability: HardwareCapability,
    val state: CapabilityState,
    val detail: String? = null
)

fun interface HardwareProbe {
    fun inspect(capability: HardwareCapability): CapabilityReport
}

data class HardwareInventory(val reports: List<CapabilityReport>) {
    fun stateOf(capability: HardwareCapability): CapabilityState =
        reports.firstOrNull { it.capability == capability }?.state ?: CapabilityState.UNKNOWN

    fun available(): Set<HardwareCapability> =
        reports.filter { it.state == CapabilityState.AVAILABLE }.mapTo(linkedSetOf()) { it.capability }
}

object HardwareInventoryScanner {
    fun scan(probe: HardwareProbe): HardwareInventory =
        HardwareCapability.entries.map { capability ->
            runCatching { probe.inspect(capability) }
                .getOrElse {
                    CapabilityReport(capability, CapabilityState.UNKNOWN, "Capability probe failed.")
                }
                .let { report ->
                    if (report.capability == capability) report
                    else CapabilityReport(capability, CapabilityState.UNKNOWN, "Probe returned mismatched capability.")
                }
        }.let(::HardwareInventory)
}

enum class FindingSeverity { INFO, WARNING, ACTION_REQUIRED }

data class HardwareFinding(
    val code: String,
    val severity: FindingSeverity,
    val message: String
)

object HardwareDiagnostics {
    fun evaluate(inventory: HardwareInventory): List<HardwareFinding> = buildList {
        inventory.reports.filter { it.state == CapabilityState.PERMISSION_REQUIRED }.forEach {
            add(HardwareFinding(
                "permission-required-${it.capability.name.lowercase()}",
                FindingSeverity.INFO,
                "${it.capability.name} requires runtime permission."
            ))
        }
        inventory.reports.filter { it.state == CapabilityState.UNAVAILABLE }.forEach {
            add(HardwareFinding(
                "hardware-unavailable-${it.capability.name.lowercase()}",
                FindingSeverity.WARNING,
                "${it.capability.name} is not available on this device."
            ))
        }
        inventory.reports.filter { it.state == CapabilityState.UNKNOWN }.forEach {
            add(HardwareFinding(
                "probe-unknown-${it.capability.name.lowercase()}",
                FindingSeverity.INFO,
                "${it.capability.name} could not be verified."
            ))
        }
    }
}

/** Local capability inspection only. No RF transmission, tag writes, network scans or data upload. */
class DolphyHardwareLab(private val probe: HardwareProbe) {
    fun inspect(): HardwareInventory = HardwareInventoryScanner.scan(probe)
    fun diagnose(): List<HardwareFinding> = HardwareDiagnostics.evaluate(inspect())
}
