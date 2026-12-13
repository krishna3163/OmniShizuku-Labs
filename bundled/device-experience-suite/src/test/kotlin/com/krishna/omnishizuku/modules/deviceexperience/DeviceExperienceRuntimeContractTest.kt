// SPDX-FileCopyrightText: 2026 Krishna Kumar
// SPDX-License-Identifier: GPL-3.0-only
package com.krishna.omnishizuku.modules.deviceexperience

import org.junit.Assert.*
import org.junit.Test

class DeviceExperienceRuntimeContractTest {
    @Test fun catalogContainsUniqueFeatureIdentifiers() {
        val ids = DeviceExperienceCatalog.features.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
        assertEquals(10, ids.size)
    }

    @Test fun equalizerProfilesAreValidatedBeforeReachingAndroidAdapter() {
        assertNotNull(DeviceExperienceActionPolicy.validate(
            DeviceExperienceAction.SetEqualizerProfile(EqualizerProfile(listOf(0, 0, 0, 0)))
        ))
        assertNull(DeviceExperienceActionPolicy.validate(
            DeviceExperienceAction.SetEqualizerProfile(EqualizerProfile(List(10) { 3 }))
        ))
    }

    @Test fun mediaControlsRemainLimitedToStandardTransportCommands() {
        assertNull(DeviceExperienceActionPolicy.validate(
            DeviceExperienceAction.ControlMedia(
                MediaControlRequest("com.example.player", PlaybackCommand.PAUSE)
            )
        ))
    }

    @Test fun unsupportedPackageNamesNeverPassAudioPolicy() {
        assertNotNull(DeviceExperienceActionPolicy.validate(
            DeviceExperienceAction.SetAudioRoute(AppAudioRoute("not a package", AudioOutput.USB, true))
        ))
    }
}
