package com.example.widgets

import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.R
import java.util.Calendar
import java.util.Locale

/**
 * "Calendar" widget — a navigable month grid (today ringed in blue) beside that day's
 * tasks, which can be completed from the home screen.
 */
class WgCalendarTasksProvider : AgamiWidgetBase() {
    override val layoutResId: Int = R.layout.wg_calendar_tasks

    override fun fill(views: RemoteViews, context: Context) {
        val sel = Calendar.getInstance()
        // A persisted selection is a (year*12 + month0) offset from today; apply it.
        val offset = WidgetData.widgetState(context, STATE_KEY, 0)
        sel.add(Calendar.MONTH, offset)

        sel.set(Calendar.DAY_OF_MONTH, 1)
        val daysInMonth = sel.getActualMaximum(Calendar.DAY_OF_MONTH)
        val firstWeekday = (sel.firstDayOfWeek - 1) // 0 = Sunday

        val isCurrentMonth = offset == 0
        val todayDay = Calendar.getInstance().get(Calendar.DAY_OF_MONTH)

        Wg.graphic(context, views, R.id.wg_grid, CalendarGridDraw(daysInMonth, firstWeekday, if (isCurrentMonth) todayDay else 0, emptySet()), 640, 256)
        val monthName = sel.getDisplayName(Calendar.MONTH, Calendar.LONG, Locale.getDefault())
        Wg.text(views, R.id.wg_month, "$monthName ${sel.get(Calendar.YEAR)}")

        // The side panel always shows *today's* tasks, regardless of the viewed month.
        Wg.text(views, R.id.wg_day, "Today · ${Wg.todayShort()}")
        val tasks = WidgetData.tasks(context).take(4)
        val rows = tasks.map { t ->
            val r = Wg.taskRow(context, t)
            Wg.click(r, R.id.wg_row_root, pendingAction(context, t.id.hashCode(), ACTION_TASK_TOGGLE, "task_id" to t.id))
            r
        }
        Wg.addRows(views, R.id.wg_list, rows)

        Wg.click(views, R.id.wg_prev, pendingAction(context, 100, ACTION_CAL_MONTH, "delta" to "-1"))
        Wg.click(views, R.id.wg_next, pendingAction(context, 101, ACTION_CAL_MONTH, "delta" to "1"))
    }

    override fun handleAction(context: Context, intent: Intent) {
        when (intent.action) {
            ACTION_TASK_TOGGLE -> {
                val id = intent.getStringExtra("task_id") ?: return
                WidgetData.toggleTask(context, id)
                refreshSelf(context)
                refreshAll(context)
            }
            ACTION_CAL_MONTH -> {
                val delta = intent.getStringExtra("delta")?.toIntOrNull() ?: 0
                val cur = WidgetData.widgetState(context, STATE_KEY, 0)
                WidgetData.setWidgetState(context, STATE_KEY, cur + delta)
                refreshSelf(context)
            }
        }
    }

    companion object {
        const val ACTION_CAL_MONTH = "com.example.wg.cal.month"
        const val STATE_KEY = "cal_month"
    }
}
