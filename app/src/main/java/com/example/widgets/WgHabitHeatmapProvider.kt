package com.example.widgets

import android.content.Context
import android.widget.RemoteViews
import com.example.R

/** "Habit Streak" widget — a 5-week heat-map of the strongest routine's completions. */
class WgHabitHeatmapProvider : AgamiWidgetBase() {
    override val layoutResId: Int = R.layout.wg_habit_heat_map

    override fun fill(views: RemoteViews, context: Context) {
        val routines = WidgetData.routines(context)
        val best = routines.maxByOrNull { it.streakDays }
        Wg.text(views, R.id.wg_streak, "${best?.streakDays ?: 0}d")
        Wg.text(views, R.id.wg_sub, if (best == null) "No habits yet" else "${best.title} · last 35 days")

        val cells = buildCells(context, best?.streakDays ?: 0, best?.doneToday ?: false)
        Wg.graphic(context, views, R.id.wg_heatmap, HeatmapDraw(cells), 640, 320)
        Wg.openApp(context, views, R.id.wg_title, "habits")
    }

    /** 35 cells (5 weeks). Mark the most recent days up to the streak as done. */
    private fun buildCells(context: Context, streak: Int, doneToday: Boolean): List<Boolean> {
        val n = 35
        val s = streak.coerceIn(0, n)
        val recent = if (doneToday) s + 1 else s
        return (0 until n).map { i -> i >= n - recent }
    }
}
