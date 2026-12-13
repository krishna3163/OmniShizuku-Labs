// SPDX-FileCopyrightText: 2026 Krishna Kumar
// SPDX-License-Identifier: GPL-3.0-only
package com.krishna.omnishizuku.modules.deviceexperience

import android.content.Context
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Build

data class AvailableAudioOutput(val output: AudioOutput, val deviceName: String, val deviceId: Int)

sealed interface AudioRouteResult {
    data class Routed(val deviceName: String) : AudioRouteResult
    data object Unsupported : AudioRouteResult
    data class Failed(val reason: String) : AudioRouteResult
}

/**
 * Routes only an AudioTrack owned by this host process. Android has no public general-purpose
 * API to reroute arbitrary third-party applications, so packageName must be this host package.
 */
class AndroidAudioRoutingGateway(context: Context) {
    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(AudioManager::class.java)

    fun availableOutputs(): List<AvailableAudioOutput> =
        audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS).mapNotNull { device ->
            val output = device.toAudioOutput() ?: return@mapNotNull null
            AvailableAudioOutput(output, device.productName?.toString().orEmpty(), device.id)
        }

    fun applyVolume(volume: AppVolume, hostTrack: AudioTrack): Result<Unit> {
        AudioPolicy.validate(volume)?.let { return Result.failure(IllegalArgumentException(it)) }
        if (volume.packageName != appContext.packageName) {
            return Result.failure(SecurityException("Only host-owned AudioTrack volume can be controlled."))
        }
        return runCatching {
            val gain = if (volume.muted) 0f else (volume.percent / 100f).coerceIn(0f, 1f)
            hostTrack.setVolume(gain)
        }
    }

    fun route(route: AppAudioRoute, hostTrack: AudioTrack): AudioRouteResult {
        AudioPolicy.validate(route)?.let { return AudioRouteResult.Failed(it) }
        if (route.packageName != appContext.packageName) {
            return AudioRouteResult.Failed("Only audio tracks owned by the host application can be routed.")
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return AudioRouteResult.Unsupported
        if (!route.enabled) {
            return if (hostTrack.setPreferredDevice(null)) AudioRouteResult.Routed("System default")
            else AudioRouteResult.Failed("Android rejected the default output route.")
        }
        val device = audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
            .firstOrNull { it.toAudioOutput() == route.output }
            ?: return AudioRouteResult.Failed("Requested output is not currently connected.")
        return if (hostTrack.setPreferredDevice(device)) {
            AudioRouteResult.Routed(device.productName?.toString().orEmpty())
        } else AudioRouteResult.Failed("Android rejected the requested output route.")
    }

    private fun AudioDeviceInfo.toAudioOutput(): AudioOutput? = when (type) {
        AudioDeviceInfo.TYPE_BUILTIN_SPEAKER -> AudioOutput.DEVICE_SPEAKER
        AudioDeviceInfo.TYPE_WIRED_HEADPHONES, AudioDeviceInfo.TYPE_WIRED_HEADSET -> AudioOutput.WIRED_HEADSET
        AudioDeviceInfo.TYPE_USB_DEVICE, AudioDeviceInfo.TYPE_USB_ACCESSORY, AudioDeviceInfo.TYPE_USB_HEADSET -> AudioOutput.USB
        AudioDeviceInfo.TYPE_BLUETOOTH_A2DP, AudioDeviceInfo.TYPE_BLUETOOTH_SCO,
        AudioDeviceInfo.TYPE_BLE_HEADSET, AudioDeviceInfo.TYPE_BLE_SPEAKER -> AudioOutput.BLUETOOTH
        else -> null
    }
}
