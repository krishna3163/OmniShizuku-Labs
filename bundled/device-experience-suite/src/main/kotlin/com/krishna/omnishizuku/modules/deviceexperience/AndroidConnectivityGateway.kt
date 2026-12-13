// SPDX-FileCopyrightText: 2026 Krishna Kumar
// SPDX-License-Identifier: GPL-3.0-only
package com.krishna.omnishizuku.modules.deviceexperience

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.provider.Settings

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
    private val appContext = context.applicationContext
    private val manager = appContext.getSystemService(NotificationManager::class.java)
    private val preferences = appContext.getSharedPreferences("device_experience_connectivity", Context.MODE_PRIVATE)
    @Volatile private var previousFilter: Int? =
        preferences.getInt(KEY_PREVIOUS_FILTER, -1).takeIf { it >= 0 }

    fun notificationPolicyAccessSettingsIntent(): Intent = Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)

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
            if (previousFilter == null) {
                previousFilter = previous
                preferences.edit().putInt(KEY_PREVIOUS_FILTER, previous).apply()
            }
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
            val previous = previousFilter
                ?: return QuietProfileResult.Applied(manager.currentInterruptionFilter)
            manager.setInterruptionFilter(previous)
            previousFilter = null
            preferences.edit().remove(KEY_PREVIOUS_FILTER).apply()
            QuietProfileResult.Applied(previous)
        } catch (error: SecurityException) {
            QuietProfileResult.NotificationPolicyAccessRequired
        } catch (error: Throwable) {
            QuietProfileResult.Failed(error.message ?: "Unable to restore notification filter.")
        }
    }

    private companion object { const val KEY_PREVIOUS_FILTER = "previous_interruption_filter" }
}
