// SPDX-FileCopyrightText: 2026 Krishna Kumar
// SPDX-License-Identifier: GPL-3.0-only
package com.krishna.omnishizuku.modules.enforcedoze

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DozePolicyTest {
    private val screenOff = DozeSignals(false, false, false)

    @Test fun disabledSettingsNeverRequestIdle() {
        assertEquals(DozePlan.Disabled, DozePolicy.evaluate(DozeSettings(), screenOff))
    }

    @Test fun interactiveScreenDefersUntilScreenOff() {
        assertEquals(DozePlan.WaitForScreenOff,
            DozePolicy.evaluate(DozeSettings(enabled = true), screenOff.copy(screenInteractive = true)))
    }

    @Test fun chargingAndMotionDeferIdle() {
        val settings = DozeSettings(enabled = true)
        assertEquals(DozePlan.WaitUntilUnplugged,
            DozePolicy.evaluate(settings, screenOff.copy(charging = true)))
        assertEquals(DozePlan.WaitUntilStationary,
            DozePolicy.evaluate(settings, screenOff.copy(deviceMoving = true)))
    }

    @Test fun musicAndHotspotExceptionsAreRespected() {
        val settings = DozeSettings(enabled = true)
        assertTrue(DozePolicy.evaluate(settings, screenOff.copy(musicActive = true)) is DozePlan.Preserve)
        assertTrue(DozePolicy.evaluate(settings, screenOff.copy(hotspotActive = true)) is DozePlan.Preserve)
    }

    @Test fun delayIsBoundedAndScheduled() {
        assertEquals(DozePlan.ScheduleIdle(120),
            DozePolicy.evaluate(DozeSettings(enabled = true, screenOffDelaySeconds = 120), screenOff))
    }

    @Test fun invalidAllowlistAndDelayAreRejected() {
        assertTrue(runCatching { DozeSettings(enabled = true, screenOffDelaySeconds = 3601) }.isFailure)
        assertTrue(runCatching { DozeSettings(packageAllowlist = setOf("bad;package")) }.isFailure)
    }

    @Test fun unavailableBackendFailsClosed() {
        val backend = FakeBackend(DozeAccessState.PERMISSION_REQUIRED)
        val result = EnforceDozeController(backend).apply(DozeSettings(enabled = true), screenOff)
        assertTrue(result is DozeOperationResult.Failure)
        assertEquals(0, backend.mutations)
    }

    @Test fun disabledOrPreservedPlanCancelsStaleSchedule() {
        val backend = FakeBackend()
        val controller = EnforceDozeController(backend)
        assertEquals(DozeOperationResult.Success, controller.apply(DozeSettings(), screenOff))
        assertEquals(1, backend.cancelCalls)
        assertEquals(0, backend.requestCalls)
    }

    @Test fun immediateIdleCancelsScheduleBeforeRequesting() {
        val backend = FakeBackend()
        val result = EnforceDozeController(backend)
            .apply(DozeSettings(enabled = true), screenOff)
        assertEquals(DozeOperationResult.Success, result)
        assertEquals(1, backend.cancelCalls)
        assertEquals(1, backend.requestCalls)
    }

    @Test fun scheduleFailureIsPropagated() {
        val backend = FakeBackend(scheduleResult = DozeOperationResult.Failure("scheduler rejected"))
        val result = EnforceDozeController(backend)
            .apply(DozeSettings(enabled = true, screenOffDelaySeconds = 30), screenOff)
        assertEquals(DozeOperationResult.Failure("scheduler rejected"), result)
    }

    @Test fun backendExceptionsBecomeFailures() {
        val backend = FakeBackend(throwsOnAccess = true)
        val result = EnforceDozeController(backend).apply(DozeSettings(enabled = true), screenOff)
        assertTrue(result is DozeOperationResult.Failure)
        assertEquals(0, backend.mutations)
    }

    private class FakeBackend(
        private val state: DozeAccessState = DozeAccessState.READY,
        private val scheduleResult: DozeOperationResult = DozeOperationResult.Success,
        private val throwsOnAccess: Boolean = false
    ) : DozeBackend {
        var mutations = 0
        var cancelCalls = 0
        var requestCalls = 0
        override fun accessState(): DozeAccessState {
            if (throwsOnAccess) error("binder unavailable")
            return state
        }
        override fun scheduleIdle(delaySeconds: Int): DozeOperationResult {
            mutations++
            return scheduleResult
        }
        override fun cancelScheduledIdle(): DozeOperationResult {
            mutations++
            cancelCalls++
            return DozeOperationResult.Success
        }
        override fun requestIdleMode(): DozeOperationResult {
            mutations++
            requestCalls++
            return DozeOperationResult.Success
        }
        override fun updatePackageAllowlist(packages: Set<String>): DozeOperationResult {
            mutations++
            return DozeOperationResult.Success
        }
    }
}
