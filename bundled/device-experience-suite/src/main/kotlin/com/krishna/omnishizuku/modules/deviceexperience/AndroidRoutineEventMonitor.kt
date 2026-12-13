// SPDX-FileCopyrightText: 2026 Krishna Kumar
// SPDX-License-Identifier: GPL-3.0-only
package com.krishna.omnishizuku.modules.deviceexperience

import android.bluetooth.BluetoothDevice
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.Build
import android.Manifest

/**
 * Observes OS connectivity/audio/power events and emits typed routine triggers.
 * The host owns this monitor's lifecycle and supplies the action executor separately.
 */
class AndroidRoutineEventMonitor(
    context: Context,
    private val onTrigger: (RoutineTrigger) -> Unit
) : AutoCloseable {
    private val appContext = context.applicationContext
    private val connectivity = appContext.getSystemService(ConnectivityManager::class.java)
    private val audio = appContext.getSystemService(AudioManager::class.java)
    private var started = false
    @Volatile private var wifiActive = false

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_POWER_CONNECTED -> onTrigger(RoutineTrigger.CHARGING)
                BluetoothDevice.ACTION_ACL_CONNECTED -> onTrigger(RoutineTrigger.BLUETOOTH_CONNECTED)
                Intent.ACTION_HEADSET_PLUG -> {
                    if (intent.getIntExtra("state", 0) == 1) onTrigger(RoutineTrigger.HEADPHONES_CONNECTED)
                }
            }
        }
    }

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
            if (capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) && !wifiActive) {
                wifiActive = true
                onTrigger(RoutineTrigger.WIFI_CONNECTED)
            }
        }

        override fun onLost(network: Network) {
            wifiActive = false
        }
    }

    private val audioCallback = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>) {
            if (addedDevices.any { it.isHeadphoneOutput() }) onTrigger(RoutineTrigger.HEADPHONES_CONNECTED)
        }
    }

    @Synchronized
    fun start(): Result<Unit> {
        if (started) return Result.success(Unit)
        return runCatching {
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_POWER_CONNECTED)
            addAction(Intent.ACTION_HEADSET_PLUG)
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
                appContext.checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED
            ) addAction(BluetoothDevice.ACTION_ACL_CONNECTED)
        }
        if (Build.VERSION.SDK_INT >= 33) {
            appContext.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("DEPRECATION")
            appContext.registerReceiver(receiver, filter)
        }
        connectivity.registerNetworkCallback(
            NetworkRequest.Builder().addTransportType(NetworkCapabilities.TRANSPORT_WIFI).build(),
            networkCallback
        )
        audio.registerAudioDeviceCallback(audioCallback, null)
        val active = connectivity.activeNetwork
        if (active != null && connectivity.getNetworkCapabilities(active)
                ?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
        ) {
            wifiActive = true
            onTrigger(RoutineTrigger.WIFI_CONNECTED)
        }
        if (audio.getDevices(AudioManager.GET_DEVICES_OUTPUTS).any { it.isHeadphoneOutput() }) {
            onTrigger(RoutineTrigger.HEADPHONES_CONNECTED)
        }
        started = true
        }.onFailure {
            runCatching { appContext.unregisterReceiver(receiver) }
            runCatching { connectivity.unregisterNetworkCallback(networkCallback) }
            runCatching { audio.unregisterAudioDeviceCallback(audioCallback) }
        }
    }

    @Synchronized
    override fun close() {
        if (!started) return
        runCatching { appContext.unregisterReceiver(receiver) }
        runCatching { connectivity.unregisterNetworkCallback(networkCallback) }
        runCatching { audio.unregisterAudioDeviceCallback(audioCallback) }
        started = false
        wifiActive = false
    }

    private fun AudioDeviceInfo.isHeadphoneOutput(): Boolean = isSink && type in setOf(
        AudioDeviceInfo.TYPE_WIRED_HEADSET,
        AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
        AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
        AudioDeviceInfo.TYPE_BLUETOOTH_SCO,
        AudioDeviceInfo.TYPE_BLE_HEADSET,
        AudioDeviceInfo.TYPE_USB_HEADSET
    )
}
