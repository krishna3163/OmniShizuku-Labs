// SPDX-FileCopyrightText: 2026 Krishna Kumar
// SPDX-License-Identifier: GPL-3.0-only
package com.krishna.omnishizuku.modules.deviceexperience

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.app.UiModeManager
import java.util.Calendar

/**
 * Persists a host-app dark-mode rule and schedules its next daily boundary.
 * Android may defer inexact idle alarms; the receiver always recalculates the next boundary.
 */
class PerAppDarkModeScheduler(context: Context) {
    private val appContext = context.applicationContext
    private val alarms = appContext.getSystemService(AlarmManager::class.java)
    private val prefs = appContext.getSharedPreferences("device_experience_display", Context.MODE_PRIVATE)

    fun save(rule: PerAppDarkModeRule): Result<Unit> {
        DarkModePolicy.validate(rule)?.let { return Result.failure(IllegalArgumentException(it)) }
        if (rule.packageName != appContext.packageName) {
            return Result.failure(SecurityException("Only the host app's dark-mode rule can be scheduled."))
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            return Result.failure(UnsupportedOperationException("Application night mode requires Android 12 or newer."))
        }
        val encoded = listOf(rule.packageName, rule.enabled.toString(),
            rule.scheduleStartMinute?.toString() ?: "", rule.scheduleEndMinute?.toString() ?: "").joinToString("|")
        check(prefs.edit().putString(KEY_RULE, encoded).commit()) { "Unable to persist display rule." }
        applyCurrentRule(rule)
        scheduleNext(rule)
        return Result.success(Unit)
    }

    fun clear() {
        prefs.edit().remove(KEY_RULE).commit()
        alarms.cancel(pendingIntent())
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            appContext.getSystemService(UiModeManager::class.java)
                .setApplicationNightMode(UiModeManager.MODE_NIGHT_AUTO)
        }
    }

    internal fun onAlarm() {
        val rule = loadRule() ?: return
        applyCurrentRule(rule)
        scheduleNext(rule)
    }

    private fun loadRule(): PerAppDarkModeRule? = runCatching {
        val parts = (prefs.getString(KEY_RULE, null) ?: return null).split("|")
        PerAppDarkModeRule(parts[0], parts[1].toBoolean(),
            parts[2].takeIf { it.isNotEmpty() }?.toInt(),
            parts[3].takeIf { it.isNotEmpty() }?.toInt())
    }.getOrNull()

    private fun applyCurrentRule(rule: PerAppDarkModeRule) {
        val minute = Calendar.getInstance().let { it.get(Calendar.HOUR_OF_DAY) * 60 + it.get(Calendar.MINUTE) }
        val inWindow = rule.enabled && when {
            rule.scheduleStartMinute == null -> rule.enabled
            rule.scheduleStartMinute < rule.scheduleEndMinute!! ->
                minute >= rule.scheduleStartMinute && minute < rule.scheduleEndMinute
            else -> minute >= rule.scheduleStartMinute || minute < rule.scheduleEndMinute
        }
        val mode = if (inWindow) UiModeManager.MODE_NIGHT_YES else UiModeManager.MODE_NIGHT_NO
        appContext.getSystemService(UiModeManager::class.java).setApplicationNightMode(mode)
    }

    private fun scheduleNext(rule: PerAppDarkModeRule) {
        if (!rule.enabled || rule.scheduleStartMinute == null) {
            alarms.cancel(pendingIntent())
            return
        }
        val now = Calendar.getInstance()
        val currentMinute = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
        val boundaries = listOf(rule.scheduleStartMinute, rule.scheduleEndMinute!!)
        val next = boundaries.map { boundary ->
            (now.clone() as Calendar).apply {
                set(Calendar.HOUR_OF_DAY, boundary / 60)
                set(Calendar.MINUTE, boundary % 60)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                if (boundary <= currentMinute) add(Calendar.DAY_OF_YEAR, 1)
            }
        }.minByOrNull { it.timeInMillis } ?: return
        alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next.timeInMillis, pendingIntent())
    }

    private fun pendingIntent(): PendingIntent = PendingIntent.getBroadcast(
        appContext, REQUEST_CODE,
        Intent(appContext, DarkModeScheduleReceiver::class.java).setAction(ACTION_APPLY),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    private companion object {
        const val KEY_RULE = "dark_mode_rule_v1"
        const val REQUEST_CODE = 48123
        const val ACTION_APPLY = "com.krishna.omnishizuku.deviceexperience.APPLY_DARK_MODE"
    }
}

class DarkModeScheduleReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action == Intent.ACTION_BOOT_COMPLETED ||
            intent?.action == Intent.ACTION_TIME_CHANGED ||
            intent?.action == Intent.ACTION_TIMEZONE_CHANGED ||
            intent?.action == "com.krishna.omnishizuku.deviceexperience.APPLY_DARK_MODE"
        ) {
            PerAppDarkModeScheduler(context).onAlarm()
        }
    }
}
