// SPDX-FileCopyrightText: 2026 Krishna Kumar
// SPDX-License-Identifier: GPL-3.0-only
package com.krishna.omnishizuku.modules.deviceexperience

import android.content.ComponentName
import android.content.Context
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.provider.Settings
import android.content.Intent

sealed interface MediaCommandResult {
    data object Sent : MediaCommandResult
    data object NotificationAccessRequired : MediaCommandResult
    data object SessionNotFound : MediaCommandResult
    data class Failed(val reason: String) : MediaCommandResult
}

/**
 * Sends standard transport commands to an app's active MediaSession.
 * It does not inspect, skip, mute, or bypass advertisements, DRM, subscriptions, or access checks.
 */
class AndroidMediaSessionGateway(
    context: Context,
    private val notificationListener: ComponentName
) {
    private val appContext = context.applicationContext
    private val manager = appContext.getSystemService(MediaSessionManager::class.java)

    fun notificationListenerSettingsIntent(): Intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)

    fun activePackages(): Result<Set<String>> = runCatching {
        if (!hasNotificationAccess()) throw SecurityException("Notification listener access is required.")
        manager.getActiveSessions(notificationListener).map { it.packageName }.toSet()
    }

    fun send(packageName: String, command: PlaybackCommand): MediaCommandResult {
        if (!hasNotificationAccess()) return MediaCommandResult.NotificationAccessRequired
        return try {
            val controller = manager.getActiveSessions(notificationListener)
                .firstOrNull { it.packageName == packageName }
                ?: return MediaCommandResult.SessionNotFound
            val controls = controller.transportControls
            when (command) {
                PlaybackCommand.PLAY -> controls.play()
                PlaybackCommand.PAUSE -> controls.pause()
                PlaybackCommand.NEXT -> controls.skipToNext()
                PlaybackCommand.PREVIOUS -> controls.skipToPrevious()
            }
            MediaCommandResult.Sent
        } catch (error: SecurityException) {
            MediaCommandResult.NotificationAccessRequired
        } catch (error: Throwable) {
            MediaCommandResult.Failed(error.message ?: "Unable to send media command.")
        }
    }

    private fun hasNotificationAccess(): Boolean {
        val enabled = Settings.Secure.getString(
            appContext.contentResolver,
            "enabled_notification_listeners"
        ) ?: return false
        return enabled.split(':').any { ComponentName.unflattenFromString(it) == notificationListener }
    }
}
