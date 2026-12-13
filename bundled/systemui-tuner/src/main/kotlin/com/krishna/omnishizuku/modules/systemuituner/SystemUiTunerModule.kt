// SPDX-FileCopyrightText: 2026 Krishna Kumar
// SPDX-License-Identifier: GPL-3.0-only
// SPDX-FileCopyrightText: 2026 Krishna Kumar
// SPDX-License-Identifier: GPL-3.0-only
package com.krishna.omnishizuku.modules.systemuituner

/**
 * Build-time metadata for the SystemUI Tuner feature.
 * This library intentionally does not bind to Shizuku or execute shell commands.
 * The host owns navigation, consent, permission checks and the privileged adapter.
 */
object SystemUiTunerModule {
    const val ID: String = "systemui-tuner"
    const val NAME: String = "SystemUI Tuner"
    const val VERSION: String = "1.0.0"
    const val MIN_ANDROID_API: Int = 26
    const val DESCRIPTION: String =
        "Configure supported status-bar indicators, immersive policy and animation scales."
}
