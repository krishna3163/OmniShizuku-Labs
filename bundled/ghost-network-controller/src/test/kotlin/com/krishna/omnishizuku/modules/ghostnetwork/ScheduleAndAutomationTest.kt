// SPDX-FileCopyrightText: 2026 Krishna Kumar
// SPDX-License-Identifier: GPL-3.0-only
package com.krishna.omnishizuku.modules.ghostnetwork

import com.krishna.omnishizuku.modules.ghostnetwork.automation.AutomationAction
import com.krishna.omnishizuku.modules.ghostnetwork.automation.AutomationDispatcher
import com.krishna.omnishizuku.modules.ghostnetwork.automation.AutomationRequest
import com.krishna.omnishizuku.modules.ghostnetwork.diagnostics.LogSanitizer
import com.krishna.omnishizuku.modules.ghostnetwork.scheduling.ScheduleManager
import com.krishna.omnishizuku.modules.ghostnetwork.scheduling.ScheduleWindow
import com.krishna.omnishizuku.modules.ghostnetwork.statistics.LocalStatisticsTracker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalTime

class ScheduleAndAutomationTest {

    @Test
    fun overnightScheduleEvaluatesEveningAndNextMorningProperly() {
        val manager = ScheduleManager()
        val window = ScheduleWindow(
            id = "night",
            label = "Night Focus",
            startTime = LocalTime.of(23, 0),
            endTime = LocalTime.of(7, 30),
            activeDays = setOf(DayOfWeek.MONDAY)
        )
        manager.addOrUpdate(window)

        assertTrue(manager.isActiveAt(DayOfWeek.MONDAY, LocalTime.of(23, 30), window))
        assertTrue(manager.isActiveAt(DayOfWeek.TUESDAY, LocalTime.of(6, 45), window))
        assertFalse(manager.isActiveAt(DayOfWeek.TUESDAY, LocalTime.of(8, 0), window))
        assertFalse(manager.isActiveAt(DayOfWeek.MONDAY, LocalTime.of(12, 0), window))
    }

    @Test
    fun detectsOverlappingScheduleConflicts() {
        val manager = ScheduleManager()
        manager.addOrUpdate(
            ScheduleWindow("a", "Morning", LocalTime.of(8, 0), LocalTime.of(12, 0), setOf(DayOfWeek.WEDNESDAY))
        )
        manager.addOrUpdate(
            ScheduleWindow("b", "Overlap", LocalTime.of(11, 0), LocalTime.of(14, 0), setOf(DayOfWeek.WEDNESDAY))
        )
        assertEquals(1, manager.findConflicts().size)
    }

    @Test
    fun automationEnforcesEnableFlagCallerReplayAndTimerPrecedence() {
        val dispatcher = AutomationDispatcher(allowedCallers = setOf("net.dinglisch.android.taskerm"))
        val now = 1_700_000_000_000L
        val req = AutomationRequest(
            action = AutomationAction.TURN_ON,
            callerPackage = "net.dinglisch.android.taskerm",
            nonce = "n-1",
            timestampEpochMs = now,
            minutesExtra = 60.0,
            secondsExtra = 120.0
        )

        assertFalse(dispatcher.validateAndResolveTimer(req, now).accepted)

        dispatcher.isAutomationEnabled = true
        val ok = dispatcher.validateAndResolveTimer(req, now)
        assertTrue(ok.accepted)
        // secondsExtra (120s) wins over minutesExtra (60m).
        assertEquals(now + 120_000L, ok.resolvedExpiryEpochMs)

        // Replay rejected.
        assertFalse(dispatcher.validateAndResolveTimer(req, now).accepted)

        // Unauthorized caller rejected.
        val unauthorized = req.copy(callerPackage = "com.example.untrusted", nonce = "n-2")
        assertFalse(dispatcher.validateAndResolveTimer(unauthorized, now).accepted)
    }

    @Test
    fun logSanitizerRedactsSensitiveIdentifiers() {
        val raw = "SIM imei=356938035643809 iccid=89910009001234567890 call=+91 98765 43210"
        val cleaned = LogSanitizer.redact(raw)
        assertFalse(cleaned.contains("356938035643809"))
        assertFalse(cleaned.contains("89910009001234567890"))
        assertFalse(cleaned.contains("98765 43210"))
    }

    @Test
    fun statisticsTracksSessionsFailuresRecoveriesAndSevenDayWindow() {
        val tracker = LocalStatisticsTracker()
        val base = 1_700_000_000_000L
        tracker.startSession(base, "universal-android", listOf(0))
        tracker.endActiveSession(base + 300_000L, true)
        tracker.recordFailure()
        tracker.recordRecovery()

        val snap = tracker.snapshot(base + 600_000L)
        assertEquals(300_000L, snap.todayDurationMs)
        assertEquals(300_000L, snap.totalDurationMs)
        assertEquals(1, snap.totalSessions)
        assertEquals(1, snap.failedOperationCount)
        assertEquals(1, snap.recoveryCount)
        assertEquals(7, snap.lastSevenDaysMs.size)
    }
}
