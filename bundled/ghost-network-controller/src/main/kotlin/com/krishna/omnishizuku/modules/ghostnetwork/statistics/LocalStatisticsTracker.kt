// SPDX-FileCopyrightText: 2026 Krishna Kumar
// SPDX-License-Identifier: GPL-3.0-only
package com.krishna.omnishizuku.modules.ghostnetwork.statistics

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

data class SessionRecord(
    val startEpochMs: Long,
    val endEpochMs: Long?,
    val presetId: String,
    val targetSlots: List<Int>,
    val succeeded: Boolean
) {
    fun durationMs(nowEpochMs: Long): Long =
        ((endEpochMs ?: nowEpochMs) - startEpochMs).coerceAtLeast(0L)
}

data class StatisticsSnapshot(
    val todayDurationMs: Long,
    val weeklyDurationMs: Long,
    val totalDurationMs: Long,
    val totalSessions: Int,
    val failedOperationCount: Int,
    val recoveryCount: Int,
    val lastSevenDaysMs: Map<LocalDate, Long>,
    val recentSessions: List<SessionRecord>
)

class LocalStatisticsTracker {
    private val sessions = mutableListOf<SessionRecord>()
    private var failedOperations = 0
    private var recoveries = 0

    fun startSession(epochMs: Long, presetId: String, targetSlots: List<Int>) {
        sessions.add(SessionRecord(epochMs, null, presetId, targetSlots, true))
    }

    fun endActiveSession(epochMs: Long, succeeded: Boolean) {
        val idx = sessions.indexOfLast { it.endEpochMs == null }
        if (idx >= 0) {
            val active = sessions[idx]
            sessions[idx] = active.copy(endEpochMs = epochMs.coerceAtLeast(active.startEpochMs), succeeded = succeeded)
        }
    }

    fun recordFailure() {
        failedOperations += 1
    }

    fun recordRecovery() {
        recoveries += 1
    }

    fun snapshot(nowEpochMs: Long): StatisticsSnapshot {
        val today = Instant.ofEpochMilli(nowEpochMs).atZone(ZoneOffset.UTC).toLocalDate()
        val buckets = linkedMapOf<LocalDate, Long>()
        for (i in 6 downTo 0) {
            buckets[today.minusDays(i.toLong())] = 0L
        }

        var total = 0L
        for (session in sessions) {
            val dur = session.durationMs(nowEpochMs)
            total += dur
            val sessionDay = Instant.ofEpochMilli(session.startEpochMs).atZone(ZoneOffset.UTC).toLocalDate()
            if (sessionDay in buckets) {
                buckets[sessionDay] = (buckets[sessionDay] ?: 0L) + dur
            }
        }

        return StatisticsSnapshot(
            todayDurationMs = buckets[today] ?: 0L,
            weeklyDurationMs = buckets.values.sum(),
            totalDurationMs = total,
            totalSessions = sessions.size,
            failedOperationCount = failedOperations,
            recoveryCount = recoveries,
            lastSevenDaysMs = buckets,
            recentSessions = sessions.takeLast(20).reversed()
        )
    }
}
