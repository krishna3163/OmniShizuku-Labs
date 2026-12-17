// SPDX-FileCopyrightText: 2026 Krishna Kumar
// SPDX-License-Identifier: GPL-3.0-only
package com.krishna.omnishizuku.modules.ghostnetwork.sim

import com.krishna.omnishizuku.modules.ghostnetwork.core.DeviceProfile
import com.krishna.omnishizuku.modules.ghostnetwork.core.OemFamily
import com.krishna.omnishizuku.modules.ghostnetwork.core.SimSlotInfo

data class OemCapabilityEntry(
    val oemFamily: OemFamily,
    val minRecommendedApi: Int,
    val supportsPerSimToggle: Boolean,
    val supportsImsVoiceSuppression: Boolean,
    val requiresManualCarrierVerification: Boolean,
    val guidance: String
)

object SimAndOemRegistry {

    private val matrix: Map<OemFamily, OemCapabilityEntry> = mapOf(
        OemFamily.PIXEL_AOSP to OemCapabilityEntry(
            oemFamily = OemFamily.PIXEL_AOSP,
            minRecommendedApi = 31,
            supportsPerSimToggle = true,
            supportsImsVoiceSuppression = true,
            requiresManualCarrierVerification = true,
            guidance = "Use documented telephony controls where available; verify LTE/5G data and emergency calling after changes."
        ),
        OemFamily.SAMSUNG_ONE_UI to OemCapabilityEntry(
            oemFamily = OemFamily.SAMSUNG_ONE_UI,
            minRecommendedApi = 31,
            supportsPerSimToggle = true,
            supportsImsVoiceSuppression = false,
            requiresManualCarrierVerification = true,
            guidance = "Samsung IMS behavior varies by CSC and firmware; unsupported IMS toggles are disabled gracefully."
        ),
        OemFamily.XIAOMI_HYPER_OS to OemCapabilityEntry(
            oemFamily = OemFamily.XIAOMI_HYPER_OS,
            minRecommendedApi = 31,
            supportsPerSimToggle = true,
            supportsImsVoiceSuppression = true,
            requiresManualCarrierVerification = true,
            guidance = "HyperOS/MIUI may reset telephony policies after radio restart or reboot."
        ),
        OemFamily.ONEPLUS_OXYGEN_OS to OemCapabilityEntry(
            oemFamily = OemFamily.ONEPLUS_OXYGEN_OS,
            minRecommendedApi = 31,
            supportsPerSimToggle = true,
            supportsImsVoiceSuppression = true,
            requiresManualCarrierVerification = true,
            guidance = "Validate VoLTE registration on dual-SIM devices before relying on call suppression."
        ),
        OemFamily.VIVO_IQOO to OemCapabilityEntry(
            oemFamily = OemFamily.VIVO_IQOO,
            minRecommendedApi = 31,
            supportsPerSimToggle = true,
            supportsImsVoiceSuppression = false,
            requiresManualCarrierVerification = true,
            guidance = "Some Funtouch/OriginOS builds restrict non-system telephony commands."
        ),
        OemFamily.LEGACY_ANDROID to OemCapabilityEntry(
            oemFamily = OemFamily.LEGACY_ANDROID,
            minRecommendedApi = 26,
            supportsPerSimToggle = false,
            supportsImsVoiceSuppression = false,
            requiresManualCarrierVerification = true,
            guidance = "Android 8-11 lacks newer telephony shell APIs; features operate in limited inspection mode."
        ),
        OemFamily.OTHER_AOSP to OemCapabilityEntry(
            oemFamily = OemFamily.OTHER_AOSP,
            minRecommendedApi = 31,
            supportsPerSimToggle = true,
            supportsImsVoiceSuppression = false,
            requiresManualCarrierVerification = true,
            guidance = "Start with the Universal Android profile and verify behavior manually."
        )
    )

    fun classifyOem(manufacturer: String, apiLevel: Int): OemFamily {
        if (apiLevel < 31) return OemFamily.LEGACY_ANDROID
        val normalized = manufacturer.trim().lowercase()
        return when {
            normalized.contains("google") -> OemFamily.PIXEL_AOSP
            normalized.contains("samsung") -> OemFamily.SAMSUNG_ONE_UI
            normalized.contains("xiaomi") || normalized.contains("redmi") || normalized.contains("poco") -> OemFamily.XIAOMI_HYPER_OS
            normalized.contains("oneplus") -> OemFamily.ONEPLUS_OXYGEN_OS
            normalized.contains("vivo") || normalized.contains("iqoo") -> OemFamily.VIVO_IQOO
            else -> OemFamily.OTHER_AOSP
        }
    }

    fun capabilityFor(oemFamily: OemFamily): OemCapabilityEntry =
        matrix[oemFamily] ?: matrix.getValue(OemFamily.OTHER_AOSP)

    fun activeSimSlots(profile: DeviceProfile): List<SimSlotInfo> =
        profile.simSlots.filter { it.isPresent }.sortedBy { it.slotIndex }

    fun hasEsim(profile: DeviceProfile): Boolean =
        profile.simSlots.any { it.isPresent && it.isEmbedded }

    fun isDualSimActive(profile: DeviceProfile): Boolean =
        activeSimSlots(profile).size >= 2

    fun detectSimChanges(
        recordedFingerprints: Map<Int, String>,
        currentProfile: DeviceProfile
    ): List<Int> {
        val currentMap = currentProfile.simSlots
            .filter { it.isPresent }
            .associate { it.slotIndex to it.fingerprintHash }
        return recordedFingerprints.entries
            .filter { (slot, oldHash) -> currentMap[slot] != oldHash }
            .map { it.key }
            .sorted()
    }
}
