// SPDX-FileCopyrightText: 2026 Krishna Kumar
// SPDX-License-Identifier: GPL-3.0-only
package com.krishna.omnishizuku.modules.deviceexperience

import org.junit.Assert.*
import org.junit.Test

class DeviceExperiencePolicyTest {
    @Test fun materialColorProfileRejectsMalformedColorAndSaturation() {
        assertNotNull(DisplayPolicy.validate(MaterialColorProfile("night", "yellow", 40)))
        assertNotNull(DisplayPolicy.validate(MaterialColorProfile("night", "#FFCC00", 101)))
        assertNull(DisplayPolicy.validate(MaterialColorProfile("night", "#FFCC00", 40)))
    }

    @Test fun darkModeScheduleRequiresBothValidBoundaries() {
        assertNotNull(DarkModePolicy.validate(PerAppDarkModeRule("com.example.app", true, 60, null)))
        assertNotNull(DarkModePolicy.validate(PerAppDarkModeRule("com.example.app", true, 1440, 10)))
        assertNull(DarkModePolicy.validate(PerAppDarkModeRule("com.example.app", true, 60, 120)))
    }

    @Test fun connectivityPolicyNeverClaimsToDisableEmergencyServices() {
        assertTrue(ConnectivityPolicy.emergencyServicesAlwaysAllowed())
        assertNotNull(ConnectivityPolicy.validate(ConnectivityProfile(AvailabilityMode.RESTORE_PREVIOUS, true, false)))
        assertNull(ConnectivityPolicy.validate(ConnectivityProfile(AvailabilityMode.QUIET_PROFILE, true, true)))
    }

    @Test fun audioControlsValidatePackageAndRanges() {
        assertNotNull(AudioPolicy.validate(AppVolume("bad", 50)))
        assertNotNull(AudioPolicy.validate(AppVolume("com.example.app", 101)))
        assertNotNull(AudioPolicy.validate(EqualizerProfile(listOf(0, 1, 2, 3, 4), 13)))
        assertNull(AudioPolicy.validate(AppAudioRoute("com.example.app", AudioOutput.BLUETOOTH, true)))
    }

    @Test fun microphoneProcessingRequiresRuntimeConsent() {
        assertNotNull(MicrophonePolicy.validate(MicrophoneEffectsProfile(true, false, false, false)))
        assertNull(MicrophonePolicy.validate(MicrophoneEffectsProfile(true, true, true, true)))
    }

    @Test fun routinesAreBoundedAndDoNotAcceptMultilinePayloads() {
        assertNotNull(RoutinePolicy.validate(DeviceRoutine("r1", RoutineTrigger.CHARGING, emptyList(), true)))
        assertNotNull(RoutinePolicy.validate(DeviceRoutine("r1", RoutineTrigger.CHARGING, listOf(RoutineAction(RoutineActionType.SET_RINGER_MODE, "NORMAL\nexec")), true)))
        assertNull(RoutinePolicy.validate(DeviceRoutine("r1", RoutineTrigger.CHARGING, listOf(RoutineAction(RoutineActionType.SET_RINGER_MODE, "NORMAL")), true)))
    }

    @Test fun splitScreenRequiresDistinctValidAppsAndSafeRatio() {
        assertNotNull(MultitaskingPolicy.validate(SplitScreenPlan("com.example.app", "com.example.app", 50, true)))
        assertNotNull(MultitaskingPolicy.validate(SplitScreenPlan("com.example.one", "com.example.two", 90, true)))
        assertNull(MultitaskingPolicy.validate(SplitScreenPlan("com.example.one", "com.example.two", 50, true)))
    }

    @Test fun mediaCommandsArePackageScoped() {
        assertNotNull(MediaPolicy.validate(MediaControlRequest("unknown", PlaybackCommand.PAUSE)))
        assertNull(MediaPolicy.validate(MediaControlRequest("com.example.player", PlaybackCommand.NEXT)))
    }

    @Test fun quietConnectivityProfileRequiresExplicitConfirmation() {
        val action = DeviceExperienceAction.SetConnectivityProfile(
            ConnectivityProfile(AvailabilityMode.QUIET_PROFILE, true, true)
        )
        assertTrue(DeviceExperienceActionPolicy.requiresConfirmation(action))
    }
}
