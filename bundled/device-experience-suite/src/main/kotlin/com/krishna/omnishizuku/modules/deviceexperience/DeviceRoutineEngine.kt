// SPDX-FileCopyrightText: 2026 Krishna Kumar
// SPDX-License-Identifier: GPL-3.0-only
package com.krishna.omnishizuku.modules.deviceexperience

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * Durable routine repository and typed event dispatcher. Platform receivers/observers in the
 * host should call dispatch() after receiving a real OS event; no background polling is used.
 */
class DeviceRoutineEngine(context: Context) {
    fun interface ActionExecutor {
        fun execute(action: RoutineAction): Boolean
    }

    data class DispatchResult(val matchedRoutines: Int, val completedActions: Int, val failedActions: Int)

    private val preferences = context.applicationContext.getSharedPreferences("device_experience_routines", Context.MODE_PRIVATE)

    @Synchronized
    fun save(routine: DeviceRoutine): Result<Unit> {
        RoutinePolicy.validate(routine)?.let { return Result.failure(IllegalArgumentException(it)) }
        return runCatching {
            val all = readAll().toMutableMap()
            all[routine.id] = routine
            check(preferences.edit().putString(KEY_ROUTINES, encode(all.values)).commit()) {
                "Unable to persist device routine."
            }
        }
    }

    @Synchronized
    fun remove(id: String): Boolean {
        val all = readAll().toMutableMap()
        if (all.remove(id) == null) return false
        return preferences.edit().putString(KEY_ROUTINES, encode(all.values)).commit()
    }

    @Synchronized
    fun routines(): List<DeviceRoutine> = readAll().values.toList()

    @Synchronized
    fun dispatch(trigger: RoutineTrigger, executor: ActionExecutor): DispatchResult {
        val matches = readAll().values.filter { it.enabled && it.trigger == trigger && trigger != RoutineTrigger.TIME_WINDOW }
        return execute(matches, executor)
    }

    @Synchronized
    fun dispatchTimeWindow(minuteOfDay: Int, executor: ActionExecutor): DispatchResult {
        val matches = readAll().values.filter { RoutinePolicy.isTimeWindowActive(it, minuteOfDay) }
        return execute(matches, executor)
    }

    /** Returns the next local minute-of-day boundary; the host schedules its alarm for that time. */
    @Synchronized
    fun nextTimeWindowBoundary(minuteOfDay: Int): Int? {
        if (minuteOfDay !in 0..1439) return null
        return readAll().values.asSequence()
            .filter { it.enabled && it.trigger == RoutineTrigger.TIME_WINDOW && RoutinePolicy.validate(it) == null }
            .flatMap { routine ->
                routine.triggerValue!!.split("-", limit = 2).asSequence().map { value ->
                    val parts = value.split(":")
                    parts[0].toInt() * 60 + parts[1].toInt()
                }
            }
            .map { boundary -> boundary to ((boundary - minuteOfDay + 1440) % 1440).let { if (it == 0) 1440 else it } }
            .minByOrNull { it.second }?.first
    }

    private fun execute(matches: List<DeviceRoutine>, executor: ActionExecutor): DispatchResult {
        var completed = 0
        var failed = 0
        matches.forEach { routine ->
            routine.actions.forEach { action ->
                if (runCatching { executor.execute(action) }.getOrDefault(false)) completed++ else failed++
            }
        }
        return DispatchResult(matches.size, completed, failed)
    }

    private fun readAll(): Map<String, DeviceRoutine> = runCatching {
        val json = preferences.getString(KEY_ROUTINES, null) ?: return@runCatching emptyMap()
        val array = JSONArray(json)
        buildMap {
            for (i in 0 until array.length()) {
                val item = array.getJSONObject(i)
                val actionsJson = item.getJSONArray("actions")
                val actions = buildList {
                    for (j in 0 until actionsJson.length()) {
                        val action = actionsJson.getJSONObject(j)
                        add(RoutineAction(RoutineActionType.valueOf(action.getString("type")), action.getString("value")))
                    }
                }
                val routine = DeviceRoutine(
                    item.getString("id"),
                    RoutineTrigger.valueOf(item.getString("trigger")),
                    actions,
                    item.getBoolean("enabled"),
                    item.optString("triggerValue").takeIf { it.isNotBlank() }
                )
                if (RoutinePolicy.validate(routine) == null) put(routine.id, routine)
            }
        }
    }.getOrDefault(emptyMap())

    private fun encode(routines: Collection<DeviceRoutine>): String {
        val array = JSONArray()
        routines.forEach { routine ->
            val actions = JSONArray()
            routine.actions.forEach { action ->
                actions.put(JSONObject().put("type", action.type.name).put("value", action.value))
            }
            array.put(JSONObject()
                .put("id", routine.id)
                .put("trigger", routine.trigger.name)
                .put("enabled", routine.enabled)
                .put("triggerValue", routine.triggerValue ?: JSONObject.NULL)
                .put("actions", actions))
        }
        return array.toString()
    }

    private companion object { const val KEY_ROUTINES = "routines_v1" }
}
