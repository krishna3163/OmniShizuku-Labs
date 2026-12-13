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
        assertNull(ConnectivityPolicy.validate(ConnectivityProfile(AvailabilityMode.RESTORE_PREVIOUS, false, false)))
        assertNull(ConnectivityPolicy.validate(ConnectivityProfile(AvailabilityMode.QUIET_PROFILE, true, true)))
        assertNotNull(ConnectivityPolicy.validate(ConnectivityProfile(AvailabilityMode.QUIET_PROFILE, false, true)))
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

    @Test fun routineActionsAreValidatedAgainstTheirDeclaredType() {
        assertNotNull(RoutinePolicy.validate(DeviceRoutine(
            "brightness", RoutineTrigger.TIME_WINDOW,
            listOf(RoutineAction(RoutineActionType.SET_BRIGHTNESS, "180")), true, "08:00-09:00"
        )))
        assertNotNull(RoutinePolicy.validate(DeviceRoutine(
            "dark-mode", RoutineTrigger.TIME_WINDOW,
            listOf(RoutineAction(RoutineActionType.SET_DARK_MODE, "run-shell")), true, "08:00-09:00"
        )))
        assertNull(RoutinePolicy.validate(DeviceRoutine(
            "safe", RoutineTrigger.TIME_WINDOW,
            listOf(RoutineAction(RoutineActionType.SET_BRIGHTNESS, "75")), true, "08:00-09:00"
        )))
    }

    @Test fun timeWindowTriggersValidateAndSupportOvernightRanges() {
        val overnight = DeviceRoutine(
            "overnight", RoutineTrigger.TIME_WINDOW,
            listOf(RoutineAction(RoutineActionType.SET_RINGER_MODE, "VIBRATE")),
            true, "22:00-06:00"
        )
        assertNull(RoutinePolicy.validate(overnight))
        assertTrue(RoutinePolicy.isTimeWindowActive(overnight, 23 * 60))
        assertTrue(RoutinePolicy.isTimeWindowActive(overnight, 2 * 60))
        assertFalse(RoutinePolicy.isTimeWindowActive(overnight, 12 * 60))
        assertNotNull(RoutinePolicy.validate(overnight.copy(triggerValue = "bad")))
        assertNotNull(RoutinePolicy.validate(overnight.copy(triggerValue = "08:00-08:00")))
    }

    @Test fun controllerRejectsUnavailableAccessWithoutExecuting() {
        var executed = false
        val host = object : DeviceExperienceHost {
            override fun accessState(requirement: AccessRequirement) = HostAccessState.SHIZUKU_UNAVAILABLE
            override fun execute(action: DeviceExperienceAction): ExperienceResult {
                executed = true
                return ExperienceResult.Success
            }
        }
        val result = DeviceExperienceController(host).execute(
            DeviceExperienceAction.SetAppVolume(AppVolume("com.example.player", 50))
        )
        assertTrue(result is ExperienceResult.Rejected)
        assertFalse(executed)
    }

    @Test fun controllerRequiresConfirmationBeforeQuietConnectivityAction() {
        var executed = false
        val host = object : DeviceExperienceHost {
            override fun accessState(requirement: AccessRequirement) = HostAccessState.READY
            override fun execute(action: DeviceExperienceAction): ExperienceResult {
                executed = true
                return ExperienceResult.Success
            }
        }
        val action = DeviceExperienceAction.SetConnectivityProfile(
            ConnectivityProfile(AvailabilityMode.QUIET_PROFILE, true, true)
        )
        val result = DeviceExperienceController(host).execute(action)
        assertTrue(result is ExperienceResult.Rejected)
        assertFalse(executed)
        assertEquals(ExperienceResult.Success, DeviceExperienceController(host).execute(action, true))
        assertTrue(executed)
    }

    @Test fun controllerConvertsHostExceptionsIntoRejectedResults() {
        val host = object : DeviceExperienceHost {
            override fun accessState(requirement: AccessRequirement) = HostAccessState.READY
            override fun execute(action: DeviceExperienceAction): ExperienceResult =
                throw IllegalStateException("adapter unavailable")
        }
        val result = DeviceExperienceController(host).execute(
            DeviceExperienceAction.SetAppVolume(AppVolume("com.example.player", 50))
        )
        assertEquals(ExperienceResult.Rejected("adapter unavailable"), result)
    }
}
