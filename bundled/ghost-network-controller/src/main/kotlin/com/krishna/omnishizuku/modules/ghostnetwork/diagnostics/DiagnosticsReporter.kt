// SPDX-FileCopyrightText: 2026 Krishna Kumar
// SPDX-License-Identifier: GPL-3.0-only
package com.krishna.omnishizuku.modules.ghostnetwork.diagnostics

import com.krishna.omnishizuku.modules.ghostnetwork.core.CapabilityStatus
import com.krishna.omnishizuku.modules.ghostnetwork.core.CommandLogEntry
import com.krishna.omnishizuku.modules.ghostnetwork.core.DeviceProfile
import com.krishna.omnishizuku.modules.ghostnetwork.core.GhostModeState
import com.krishna.omnishizuku.modules.ghostnetwork.sim.SimAndOemRegistry

data class DiagnosticsReport(
    val manufacturer: String,
    val model: String,
    val androidApiLevel: Int,
    val oemFamilyName: String,
    val providerName: String,
    val shizukuStatus: String,
    val rootStatus: String,
    val simCount: Int,
    val dualSimActive: Boolean,
    val hasEsim: Boolean,
    val state: GhostModeState,
    val simSummaries: List<String>,
    val suggestions: List<String>
)

object LogSanitizer {
    // Redact 14-16 digit IMEI/IMSI-like sequences, 18-22 digit ICCIDs, and phone numbers.
    private val longDigitsRegex = Regex("\\b\\d{10,22}\\b")
    private val phoneRegex = Regex("\\+?\\d{1,3}[\\s-]?(?:\\d[\\s-]?){7,12}\\d")

    fun redact(raw: String): String =
        raw.replace(longDigitsRegex, "[REDACTED_ID]")
            .replace(phoneRegex, "[REDACTED_NUMBER]")
}

class DiagnosticsReporter(private val maxLogEntries: Int = 200) {
    private val logBuffer = ArrayDeque<CommandLogEntry>()

    fun record(entry: CommandLogEntry) {
        val sanitized = entry.copy(
            summary = LogSanitizer.redact(entry.summary),
            errorDetail = entry.errorDetail?.let { LogSanitizer.redact(it) }
        )
        if (logBuffer.size >= maxLogEntries) {
            logBuffer.removeFirst()
        }
        logBuffer.addLast(sanitized)
    }

    fun getLogs(): List<CommandLogEntry> = logBuffer.toList()

    fun clearLogs() = logBuffer.clear()

    fun exportSanitizedLogs(): String = buildString {
        for (entry in logBuffer) {
            append('[')
            append(entry.timestampEpochMs)
            append("] ")
            append(entry.provider.name)
            append(' ')
            append(entry.operationName)
            append(" exit=").append(entry.exitCode)
            append(" ok=").append(entry.succeeded)
            append(" | ").append(LogSanitizer.redact(entry.summary))
            entry.errorDetail?.let { append(" | err=").append(LogSanitizer.redact(it)) }
            append('\n')
        }
    }

    fun buildReport(
        device: DeviceProfile,
        capabilities: CapabilityStatus,
        state: GhostModeState
    ): DiagnosticsReport {
        val oemEntry = SimAndOemRegistry.capabilityFor(device.oemFamily)
        val activeSims = SimAndOemRegistry.activeSimSlots(device)
        val suggestions = mutableListOf<String>()

        if (!capabilities.shizukuRunning && !capabilities.rootAvailable) {
            suggestions.add("Start Shizuku via Wireless Debugging or authorize a supported Root provider.")
        } else if (capabilities.shizukuRunning && !capabilities.shizukuPermissionGranted) {
            suggestions.add("Grant Shizuku permission inside OmniShizuku before activating.")
        }
        if (device.androidApiLevel < oemEntry.minRecommendedApi) {
            suggestions.add("Android API ${device.androidApiLevel} is below recommended API ${oemEntry.minRecommendedApi}; features run in limited mode.")
        }
        if (state == GhostModeState.RECOVERY_REQUIRED) {
            suggestions.add("Open Recovery Center and restore original settings safely.")
        }
        suggestions.add(oemEntry.guidance)

        return DiagnosticsReport(
            manufacturer = device.manufacturer,
            model = device.model,
            androidApiLevel = device.androidApiLevel,
            oemFamilyName = device.oemFamily.name,
            providerName = capabilities.provider.name,
            shizukuStatus = when {
                !capabilities.shizukuRunning -> "Not running"
                capabilities.shizukuPermissionGranted -> "Running & granted"
                else -> "Running (permission denied)"
            },
            rootStatus = if (capabilities.rootAvailable) {
                "Available (${capabilities.rootProviderName ?: "root"})"
            } else {
                "Unavailable"
            },
            simCount = activeSims.size,
            dualSimActive = activeSims.size >= 2,
            hasEsim = SimAndOemRegistry.hasEsim(device),
            state = state,
            simSummaries = activeSims.map { sim ->
                "SIM ${sim.slotIndex + 1}: ${sim.carrierLabel.ifBlank { "Unknown" }} | " +
                    "data=${if (sim.mobileDataEnabled) "on" else "off"} | " +
                    "VoLTE=${if (sim.volteCapable) "yes" else "no"} | " +
                    "IMS=${if (sim.imsRegistered) "registered" else "unregistered"} | " +
                    "eSIM=${sim.isEmbedded}"
            },
            suggestions = suggestions
        )
    }
}
