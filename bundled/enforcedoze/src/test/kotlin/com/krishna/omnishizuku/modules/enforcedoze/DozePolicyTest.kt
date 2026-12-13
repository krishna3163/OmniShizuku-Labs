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

    private class FakeBackend(private val state: DozeAccessState) : DozeBackend {
        var mutations = 0
        override fun accessState() = state
        override fun scheduleIdle(delaySeconds: Int): DozeOperationResult { mutations++; return DozeOperationResult.Success }
        override fun requestIdleMode(): DozeOperationResult { mutations++; return DozeOperationResult.Success }
        override fun updatePackageAllowlist(packages: Set<String>): DozeOperationResult { mutations++; return DozeOperationResult.Success }
    }
}
