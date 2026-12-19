// SPDX-FileCopyrightText: 2026 Krishna Kumar
// SPDX-License-Identifier: GPL-3.0-only
package com.krishna.omnishizuku.modules.ghostnetwork.ui

import com.krishna.omnishizuku.modules.ghostnetwork.core.ExecutionProvider
import com.krishna.omnishizuku.modules.ghostnetwork.core.GhostModeState
import com.krishna.omnishizuku.modules.ghostnetwork.core.SimSlotInfo

/**
 * Host-renderable Material 3 state contracts for the 12 Ghost Network screens:
 * Dashboard, Controller, SIM Manager, Preset Store, Custom Preset Editor,
 * Scheduling, Automation, Diagnostics, Command Logs, Statistics,
 * Recovery Center, and Settings.
 *
 * Uses OmniShizuku's dark surface palette with yellow accent token rather
 * than full-yellow backgrounds.
 */
object GhostNetworkDesignTokens {
    const val ACCENT_YELLOW_HEX = "#FACC15"
    const val DARK_SURFACE_HEX = "#121316"
    const val DARK_CARD_HEX = "#1B1D22"
    const val EMERGENCY_WARNING_TEXT =
        "Emergency calling must remain available. Cellular call behavior varies by OEM, Android version, modem, and carrier."
}

data class GhostNetworkDashboardState(
    val modeState: GhostModeState = GhostModeState.INACTIVE,
    val selectedPresetName: String = "Universal Android",
    val selectedSim: SimSlotInfo? = null,
    val executionProvider: ExecutionProvider = ExecutionProvider.UNAVAILABLE,
    val mobileDataActive: Boolean = false,
    val compatibilitySummary: String = "Check diagnostics before activating.",
    val recentActivity: List<String> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

data class QuickSettingsTileModel(
    val state: GhostModeState,
    val label: String,
    val subtitle: String,
    val isClickable: Boolean
)
