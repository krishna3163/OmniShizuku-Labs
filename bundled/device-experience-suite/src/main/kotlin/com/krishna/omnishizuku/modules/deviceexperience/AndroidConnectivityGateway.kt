// SPDX-FileCopyrightText: 2026 Krishna Kumar
// SPDX-License-Identifier: GPL-3.0-only
package com.krishna.omnishizuku.modules.deviceexperience

import android.app.NotificationManager
import android.content.Context

sealed interface QuietProfileResult {
    data class Applied(val previousFilter: Int) : QuietProfileResult
    data object NotificationPolicyAccessRequired : QuietProfileResult
    data class Failed(val reason: String) : QuietProfileResult
}

/**
 * Implements notification quieting only. It never toggles radios, blocks calls, edits carrier
 * settings, or changes emergency-service behavior.
 */
class AndroidConnectivityGateway(context: Context) {
    private val manager = context.applicationContext.getSystemService(NotificationManager::class.java)
    @Volatile private var previousFilter: Int? = null

    fun apply(profile: ConnectivityProfile): QuietProfileResult {
        ConnectivityPolicy.validate(profile)?.let { return QuietProfileResult.Failed(it) }
        if (!profile.silenceNonEmergencyNotifications) {
            return restore()
        }
        if (!manager.isNotificationPolicyAccessGranted) {
            return QuietProfileResult.NotificationPolicyAccessRequired
        }
        return try {
            val previous = manager.currentInterruptionFilter
            if (previousFilter == null) previousFilter = previous
            manager.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_PRIORITY)
            QuietProfileResult.Applied(previous)
        } catch (error: SecurityException) {
            QuietProfileResult.NotificationPolicyAccessRequired
        } catch (error: Throwable) {
            QuietProfileResult.Failed(error.message ?: "Unable to apply notification quiet profile.")
        }
    }

    fun restore(): QuietProfileResult {
        if (!manager.isNotificationPolicyAccessGranted) {
            return QuietProfileResult.NotificationPolicyAccessRequired
        }
        return try {
            val previous = previousFilter ?: NotificationManager.INTERRUPTION_FILTER_ALL
            manager.setInterruptionFilter(previous)
            previousFilter = null
            QuietProfileResult.Applied(previous)
        } catch (error: SecurityException) {
            QuietProfileResult.NotificationPolicyAccessRequired
        } catch (error: Throwable) {
            QuietProfileResult.Failed(error.message ?: "Unable to restore notification filter.")
        }
    }
}
