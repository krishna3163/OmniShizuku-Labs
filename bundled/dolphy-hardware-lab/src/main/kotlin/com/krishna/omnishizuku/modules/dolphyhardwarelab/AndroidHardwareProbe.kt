// SPDX-FileCopyrightText: 2026 Krishna Kumar
// SPDX-License-Identifier: GPL-3.0-only
package com.krishna.omnishizuku.modules.dolphyhardwarelab

import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorManager

/** Reads declared hardware features and sensor availability without collecting identifiers. */
class AndroidHardwareProbe(context: Context) : HardwareProbe {
    private val appContext = context.applicationContext
    private val packageManager = appContext.packageManager
    private val sensorManager = appContext.getSystemService(Context.SENSOR_SERVICE) as? SensorManager

    override fun inspect(capability: HardwareCapability): CapabilityReport {
        val sensorType = sensorTypeFor(capability)
        if (sensorType != null) {
            val manager = sensorManager
                ?: return CapabilityReport(capability, CapabilityState.UNKNOWN, "Sensor service unavailable.")
            val available = runCatching { manager.getDefaultSensor(sensorType) != null }
                .getOrElse {
                    return CapabilityReport(capability, CapabilityState.UNKNOWN, "Sensor probe failed.")
                }
            return CapabilityReport(
                capability,
                if (available) CapabilityState.AVAILABLE else CapabilityState.UNAVAILABLE
            )
        }

        val feature = featureFor(capability)
            ?: return CapabilityReport(capability, CapabilityState.UNKNOWN, "No platform probe is defined.")
        val available = runCatching { packageManager.hasSystemFeature(feature) }
            .getOrElse {
                return CapabilityReport(capability, CapabilityState.UNKNOWN, "Feature probe failed.")
            }
        return CapabilityReport(
            capability = capability,
            state = if (available) CapabilityState.AVAILABLE else CapabilityState.UNAVAILABLE
        )
    }

    private fun featureFor(capability: HardwareCapability): String? = when (capability) {
        HardwareCapability.NFC -> PackageManager.FEATURE_NFC
        HardwareCapability.BLUETOOTH -> PackageManager.FEATURE_BLUETOOTH
        HardwareCapability.BLE -> PackageManager.FEATURE_BLUETOOTH_LE
        HardwareCapability.INFRARED -> PackageManager.FEATURE_CONSUMER_IR
        HardwareCapability.USB_HOST -> PackageManager.FEATURE_USB_HOST
        HardwareCapability.WIFI -> PackageManager.FEATURE_WIFI
        HardwareCapability.GPS -> PackageManager.FEATURE_LOCATION_GPS
        HardwareCapability.CAMERA -> PackageManager.FEATURE_CAMERA_ANY
        HardwareCapability.MICROPHONE -> PackageManager.FEATURE_MICROPHONE
        else -> null
    }

    private fun sensorTypeFor(capability: HardwareCapability): Int? = when (capability) {
        HardwareCapability.ACCELEROMETER -> Sensor.TYPE_ACCELEROMETER
        HardwareCapability.GYROSCOPE -> Sensor.TYPE_GYROSCOPE
        HardwareCapability.MAGNETOMETER -> Sensor.TYPE_MAGNETIC_FIELD
        HardwareCapability.PROXIMITY -> Sensor.TYPE_PROXIMITY
        HardwareCapability.LIGHT_SENSOR -> Sensor.TYPE_LIGHT
        HardwareCapability.BAROMETER -> Sensor.TYPE_PRESSURE
        HardwareCapability.STEP_COUNTER -> Sensor.TYPE_STEP_COUNTER
        else -> null
    }
}
