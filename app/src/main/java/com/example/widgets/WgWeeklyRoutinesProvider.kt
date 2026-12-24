package com.example.widgets

import android.content.Context
import android.widget.RemoteViews
import com.example.R
import java.util.Calendar

/**
 * "Weekly Routines" widget — each habit as a title with a 7-dot strip, and today's column
 * letter circled in blue. The filled dots show how far into the week the habit is done.
 */
class WgWeeklyRoutinesProvider : AgamiWidgetBase() {
    override val layoutResId: Int = R.layout.wg_weekly_routines

    private val dayIds = intArrayOf(
        R.id.wg_day0, R.id.wg_day1, R.id.wg_day2, R.id.wg_day3,
        R.id.wg_day4, R.id.wg_day5, R.id.wg_day6
    )
    private val dotColors = listOf(
        0xFF9FE0B6.toInt(), 0xFFE0C98F.toInt(), 0xFFA9C3E8.toInt(),
        0xFFD2A9C0.toInt(), 0xFFB9BFC7.toInt(), 0xFF9FE0B6.toInt(), 0xFFE0C98F.toInt()
    )

    override fun fill(views: RemoteViews, context: Context) {
        val todayIdx = Calendar.getInstance().get(Calendar.DAY_OF_WEEK) - 1 // 0 = Sunday
        Wg.bgDrawable(views, dayIds[todayIdx], R.drawable.wg_day_active)
        Wg.textColor(views, dayIds[todayIdx], 0xFFFFFFFF.toInt())

        val routines = WidgetData.routines(context).take(4)
        val rows = routines.map { r ->
            val row = Wg.row(context, R.layout.wg_row_weekly_routine)
            Wg.text(row, R.id.wg_wk_title, r.title)
            Wg.graphic(context, row, R.id.wg_wk_dots, RowDotsDraw(streakFilled(r, todayIdx), dotColors), 480, 90)
            row
        }
        Wg.addRows(views, R.id.wg_list, rows)
        Wg.openApp(context, views, R.id.wg_list, "routines")
    }

    /**
     * Seven slots: earlier days in the week read as filled (a consistent habit), today
     * is filled only if it's done today, and future days stay empty.
     */
    private fun streakFilled(r: WidgetData.WgRoutine, todayIdx: Int): List<Boolean> =
        (0 until 7).map { i ->
            when {
                i < todayIdx -> r.streakDays > 0
                i == todayIdx -> r.doneToday
                else -> false
            }
        }
}
