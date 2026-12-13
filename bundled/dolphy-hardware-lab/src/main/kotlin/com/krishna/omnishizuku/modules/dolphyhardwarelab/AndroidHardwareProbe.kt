// SPDX-FileCopyrightText: 2026 Krishna Kumar
// SPDX-License-Identifier: GPL-3.0-only
package com.krishna.omnishizuku.modules.dolphyhardwarelab

import android.content.Context
import android.content.pm.PackageManager

/** Reads feature declarations from PackageManager without collecting device identifiers. */
class AndroidHardwareProbe(context: Context) : HardwareProbe {
    private val packageManager = context.applicationContext.packageManager

    override fun inspect(capability: HardwareCapability): CapabilityReport {
        val feature = when (capability) {
            HardwareCapability.NFC -> PackageManager.FEATURE_NFC
            HardwareCapability.BLUETOOTH -> PackageManager.FEATURE_BLUETOOTH
            HardwareCapability.BLE -> PackageManager.FEATURE_BLUETOOTH_LE
            HardwareCapability.INFRARED -> PackageManager.FEATURE_CONSUMER_IR
            HardwareCapability.USB_HOST -> PackageManager.FEATURE_USB_HOST
            HardwareCapability.WIFI -> PackageManager.FEATURE_WIFI
            HardwareCapability.GPS -> PackageManager.FEATURE_LOCATION_GPS
            HardwareCapability.CAMERA -> PackageManager.FEATURE_CAMERA_ANY
            HardwareCapability.MICROPHONE -> PackageManager.FEATURE_MICROPHONE
        }
        val available = packageManager.hasSystemFeature(feature)
        return CapabilityReport(
            capability = capability,
            state = if (available) CapabilityState.AVAILABLE else CapabilityState.UNAVAILABLE
        )
    }
}
