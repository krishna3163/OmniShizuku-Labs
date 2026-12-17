// SPDX-FileCopyrightText: 2026 Krishna Kumar
// SPDX-License-Identifier: GPL-3.0-only
package com.krishna.omnishizuku.modules.ghostnetwork.scheduling

import java.time.DayOfWeek
import java.time.LocalTime

data class ScheduleWindow(
    val id: String,
    val label: String,
    val startTime: LocalTime,
    val endTime: LocalTime,
    val activeDays: Set<DayOfWeek>,
    val enabled: Boolean = true,
    val presetId: String = "universal-android",
    val targetSlots: List<Int> = listOf(0)
) {
    val isOvernight: Boolean get() = endTime <= startTime
}

class ScheduleManager {
    private val windows = linkedMapOf<String, ScheduleWindow>()

    fun addOrUpdate(window: ScheduleWindow) {
        require(window.activeDays.isNotEmpty()) { "Schedule window must include at least one day." }
        windows[window.id] = window
    }

    fun remove(id: String): Boolean = windows.remove(id) != null

    fun setEnabled(id: String, enabled: Boolean): Boolean {
        val current = windows[id] ?: return false
        windows[id] = current.copy(enabled = enabled)
        return true
    }

    fun listAll(): List<ScheduleWindow> = windows.values.toList()

    fun isActiveAt(day: DayOfWeek, time: LocalTime, window: ScheduleWindow): Boolean {
        if (!window.enabled) return false
        return if (!window.isOvernight) {
            day in window.activeDays && !time.isBefore(window.startTime) && time.isBefore(window.endTime)
        } else {
            // Overnight window spans startTime..23:59 on day in activeDays and 00:00..endTime on the following day.
            val inEveningPart = day in window.activeDays && !time.isBefore(window.startTime)
            val previousDay = day.minus(1)
            val inMorningPart = previousDay in window.activeDays && time.isBefore(window.endTime)
            inEveningPart || inMorningPart
        }
    }

    fun findConflicts(): List<Pair<ScheduleWindow, ScheduleWindow>> {
        val enabled = windows.values.filter { it.enabled }.toList()
        val conflicts = mutableListOf<Pair<ScheduleWindow, ScheduleWindow>>()
        for (i in enabled.indices) {
            for (j in i + 1 until enabled.size) {
                val a = enabled[i]
                val b = enabled[j]
                if (overlaps(a, b)) {
                    conflicts.add(a to b)
                }
            }
        }
        return conflicts
    }

    private fun overlaps(a: ScheduleWindow, b: ScheduleWindow): Boolean {
        val aRanges = expandMinuteRanges(a)
        val bRanges = expandMinuteRanges(b)
        return aRanges.any { (aStart, aEnd) ->
            bRanges.any { (bStart, bEnd) -> aStart < bEnd && bStart < aEnd }
        }
    }

    private fun expandMinuteRanges(w: ScheduleWindow): List<Pair<Int, Int>> {
        val startMin = w.startTime.hour * 60 + w.startTime.minute
        val endMin = w.endTime.hour * 60 + w.endTime.minute
        val ranges = mutableListOf<Pair<Int, Int>>()
        for (day in w.activeDays) {
            val dayOffset = (day.value - 1) * 1440
            if (!w.isOvernight) {
                ranges.add((dayOffset + startMin) to (dayOffset + endMin))
            } else {
                ranges.add((dayOffset + startMin) to (dayOffset + 1440))
                val nextDayOffset = (day.value % 7) * 1440
                ranges.add(nextDayOffset to (nextDayOffset + endMin))
            }
        }
        return ranges
    }
}
