package com.example.widgets

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

/**
 * Synchronous read (and a few write) access to the Agami local workspace stored by
 * [com.example.data.LocalAgamiRepository] in SharedPreferences. Widgets run in their own
 * process and cannot use the repository's coroutine flows, so this reads the same JSON
 * the app writes.
 */
object WidgetData {
    private const val PREFS = "agami_local_workspace_v1"
    private const val KEY_PROFILE = "profile_json"
    private const val KEY_TASKS = "tasks_json"
    private const val KEY_NOTES = "notes_json"
    private const val KEY_ROUTINES = "routines_json"
    private const val KEY_OCCASIONS = "occasions_json"
    private const val KEY_BUDGETS = "budgets_json"
    private const val KEY_GROCERIES = "groceries_json"
    const val KEY_TIMER = "wg_focus_timer_state"

    data class WgProfile(
        val displayName: String = "Ayan",
        val focusMinutesToday: Int = 45,
        val focusSessionsToday: Int = 2,
        val streakDays: Int = 12
    )

    data class WgTask(
        val id: String, val title: String, val quadrant: String,
        val due: String, val time: String, val completed: Boolean, val status: String
    )

    data class WgNote(
        val id: String, val title: String, val tag: String,
        val color: String, val pinned: Boolean, val body: String
    )

    data class WgRoutine(
        val id: String, val title: String, val time: String,
        val doneToday: Boolean, val streakDays: Int
    )

    data class WgOccasion(
        val id: String, val title: String, val category: String,
        val dateLabel: String, val daysAway: Int,
        val prepTotal: Int, val prepDone: Int
    )

    data class WgBudgetCat(val id: String, val name: String, val subtitle: String, val spent: Int, val limit: Int, val iconKey: String = "GROCERIES")

    data class WgBudget(
        val id: String, val monthLabel: String, val monthOrder: Int,
        val takeHome: Int, val spent: Int, val saved: Int, val categories: List<WgBudgetCat>
    )

    data class WgGrocery(val id: String, val name: String, val unit: String, val price: Int, val store: String)

    data class TimerState(val running: Boolean, val targetEpochMs: Long, val durationMs: Long)

    private fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun profile(context: Context): WgProfile {
        val json = prefs(context).getString(KEY_PROFILE, null) ?: return WgProfile()
        return runCatching {
            val o = JSONObject(json)
            WgProfile(
                displayName = o.optString("displayName", "Ayan"),
                focusMinutesToday = o.optInt("focusMinutesToday", 45),
                focusSessionsToday = o.optInt("focusSessionsToday", 2),
                streakDays = o.optInt("streakDays", 12)
            )
        }.getOrDefault(WgProfile())
    }

    fun tasks(context: Context): List<WgTask> = readArray(prefs(context).getString(KEY_TASKS, null)) { o ->
        WgTask(
            id = o.optString("id"),
            title = o.optString("title"),
            quadrant = o.optString("quadrant", "Q1"),
            due = o.optString("dueDateLabel", "Today"),
            time = o.optString("timeLabel", ""),
            completed = o.optBoolean("completed", false),
            status = o.optString("status", "TODO")
        )
    }

    fun notes(context: Context): List<WgNote> = readArray(prefs(context).getString(KEY_NOTES, null)) { o ->
        WgNote(
            id = o.optString("id"),
            title = o.optString("title"),
            tag = o.optString("tag", ""),
            color = o.optString("color", "SKY"),
            pinned = o.optBoolean("pinned", false),
            body = o.optString("body", "")
        )
    }

    fun routines(context: Context): List<WgRoutine> = readArray(prefs(context).getString(KEY_ROUTINES, null)) { o ->
        WgRoutine(
            id = o.optString("id"),
            title = o.optString("title"),
            time = o.optString("timeLabel", "08:00"),
            doneToday = o.optBoolean("doneToday", false),
            streakDays = o.optInt("streakDays", 0)
        )
    }

    fun occasions(context: Context): List<WgOccasion> =
        readArray(prefs(context).getString(KEY_OCCASIONS, null)) { o ->
            val preps = o.optJSONArray("prepItems")
            val done = (0 until (preps?.length() ?: 0)).count { preps?.getJSONObject(it)?.optBoolean("done", false) == true }
            WgOccasion(
                id = o.optString("id"),
                title = o.optString("title"),
                category = o.optString("category", "BIRTHDAY"),
                dateLabel = o.optString("dateLabel", ""),
                daysAway = o.optInt("daysAway", 0),
                prepTotal = preps?.length() ?: 0,
                prepDone = done
            )
        }.sortedBy { it.daysAway }

    fun budgets(context: Context): List<WgBudget> =
        readArray(prefs(context).getString(KEY_BUDGETS, null)) { o ->
            val cats = o.optJSONArray("categories")
            val list = (0 until (cats?.length() ?: 0)).map {
                val c = cats!!.getJSONObject(it)
                WgBudgetCat(c.optString("id"), c.optString("name"), c.optString("subtitle"), c.optInt("spent"), c.optInt("limit"))
            }
            WgBudget(
                id = o.optString("id"),
                monthLabel = o.optString("monthLabel", "This month"),
                monthOrder = o.optInt("monthOrder", 202612),
                takeHome = o.optInt("takeHome", 65000),
                spent = o.optInt("spent", 0),
                saved = o.optInt("saved", 0),
                categories = list
            )
        }.sortedBy { it.monthOrder }

    /** Latest month in the workspace — the one the app edits. */
    fun currentBudget(context: Context): WgBudget? = budgets(context).lastOrNull()

    fun groceries(context: Context): List<WgGrocery> = readArray(prefs(context).getString(KEY_GROCERIES, null)) { o ->
        WgGrocery(o.optString("id"), o.optString("name"), o.optString("unit"), o.optInt("price"), o.optString("store"))
    }

    private fun <T> readArray(json: String?, parse: (JSONObject) -> T): List<T> {
        if (json.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            (0 until arr.length()).map { parse(arr.getJSONObject(it)) }
        }.getOrDefault(emptyList())
    }

    // ---- Mutations used by interactive widgets (same prefs the app writes) ----

    private fun writeBudgets(context: Context, budgets: List<WgBudget>) {
        val arr = JSONArray()
        budgets.forEach { b ->
            arr.put(JSONObject().apply {
                put("id", b.id)
                put("monthLabel", b.monthLabel)
                put("monthOrder", b.monthOrder)
                put("takeHome", b.takeHome)
                put("spent", b.spent)
                put("saved", b.saved)
                val cats = JSONArray()
                b.categories.forEach { c ->
                    cats.put(JSONObject().apply {
                        put("id", c.id); put("name", c.name); put("subtitle", c.subtitle)
                        put("spent", c.spent); put("limit", c.limit); put("iconKey", "GROCERIES")
                    })
                }
                put("categories", cats)
            })
        }
        prefs(context).edit().putString(KEY_BUDGETS, arr.toString()).apply()
    }

    /** Adds [amount] to the current month's spent total and returns the new spent value. */
    fun logExpense(context: Context, amount: Int): Int {
        val all = budgets(context)
        if (all.isEmpty()) return amount
        val next = all.map { b ->
            val isNewest = b.monthOrder == all.maxOf { it.monthOrder }
            if (!isNewest) return@map b
            b.copy(spent = (b.spent + amount).coerceIn(0, 100_000_000))
        }
        writeBudgets(context, next)
        return next.last { it.monthOrder == all.maxOf { m -> m.monthOrder } }.spent
    }

    /** Records a finished focus session into the profile so focus widgets pick it up. */
    fun recordFocusSession(context: Context, minutes: Int) {
        val p = profile(context)
        val o = JSONObject(prefs(context).getString(KEY_PROFILE, "{}"))
        o.put("focusMinutesToday", ((o.optInt("focusMinutesToday") + minutes).coerceIn(0, 1440)))
        o.put("focusSessionsToday", ((o.optInt("focusSessionsToday") + 1).coerceIn(0, 100)))
        prefs(context).edit().putString(KEY_PROFILE, o.toString()).apply()
    }

    /** Toggles a task's completed state (also syncs its kanban status). */
    fun toggleTask(context: Context, taskId: String) {
        val json = prefs(context).getString(KEY_TASKS, null) ?: return
        runCatching {
            val arr = JSONArray(json)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                if (o.optString("id") == taskId) {
                    val done = !o.optBoolean("completed", false)
                    o.put("completed", done)
                    o.put("status", if (done) "DONE" else "TODO")
                    break
                }
            }
            prefs(context).edit().putString(KEY_TASKS, arr.toString()).apply()
        }
    }

    /** Toggles a routine's done-today state and its streak counter. */
    fun toggleRoutine(context: Context, routineId: String) {
        val json = prefs(context).getString(KEY_ROUTINES, null) ?: return
        runCatching {
            val arr = JSONArray(json)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                if (o.optString("id") == routineId) {
                    val done = !o.optBoolean("doneToday", false)
                    o.put("doneToday", done)
                    o.put("streakDays", if (done) (o.optInt("streakDays", 0) + 1) else (o.optInt("streakDays", 0) - 1).coerceAtLeast(0))
                    break
                }
            }
            prefs(context).edit().putString(KEY_ROUTINES, arr.toString()).apply()
        }
    }

    // ---- Per-widget UI state (calendar month selection etc.) ----

    private const val KEY_STATE = "wg_widget_state"

    /** A small int value the widget itself mutates between renders (e.g. selected month). */
    fun widgetState(context: Context, key: String, default: Int): Int =
        prefs(context).getInt(KEY_STATE + "_" + key, default)

    fun setWidgetState(context: Context, key: String, value: Int) {
        prefs(context).edit().putInt(KEY_STATE + "_" + key, value).apply()
    }

    // ---- Focus timer state (kept next to the workspace so widgets share it) ----

    fun timer(context: Context, defaultMinutes: Int = 25): TimerState =
        runCatching {
            val o = JSONObject(prefs(context).getString(KEY_TIMER, "{}"))
            TimerState(
                running = o.optBoolean("running", false),
                targetEpochMs = o.optLong("targetEpochMs", 0),
                durationMs = o.optLong("durationMs", defaultMinutes * 60_000L)
            )
        }.getOrDefault(TimerState(false, 0, defaultMinutes * 60_000L))

    /**
     * Starts or pauses the shared focus timer. Starting stamps a target; pausing records
     * the elapsed whole minutes as a focus session (so focus widgets update) then idles.
     */
    fun toggleTimer(context: Context): TimerState {
        val now = System.currentTimeMillis()
        val cur = timer(context)
        val next = if (cur.running) {
            val elapsedMs = (now - (cur.targetEpochMs - cur.durationMs)).coerceAtLeast(0)
            val mins = (elapsedMs / 60_000L).toInt()
            if (mins > 0) recordFocusSession(context, mins)
            TimerState(running = false, targetEpochMs = 0, durationMs = cur.durationMs)
        } else {
            TimerState(running = true, targetEpochMs = now + cur.durationMs, durationMs = cur.durationMs)
        }
        setTimer(context, next)
        return next
    }

    fun setTimer(context: Context, state: TimerState) {
        prefs(context).edit()
            .putString(KEY_TIMER, JSONObject().apply {
                put("running", state.running)
                put("targetEpochMs", state.targetEpochMs)
                put("durationMs", state.durationMs)
            }.toString())
            .apply()
    }
}
