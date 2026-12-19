// SPDX-FileCopyrightText: 2026 Krishna Kumar
// SPDX-License-Identifier: GPL-3.0-only
package com.krishna.omnishizuku.modules.ghostnetwork.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Internal non-exported receiver notifying the OmniShizuku host when
 * reboot or clock changes require schedule recalculation or snapshot
 * recovery inspection. Never executes privileged shell commands directly.
 */
class GhostNetworkStateReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context?, intent: Intent?) {
        val action = intent?.action ?: return
        when (action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED -> {
                // Host subscribes to module state events and runs recovery assessment on foreground/worker.
                listener?.invoke(action)
            }
        }
    }

    companion object {
        @Volatile
        var listener: ((String) -> Unit)? = null
    }
}
