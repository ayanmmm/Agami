package com.example.widgets

import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.R

/**
 * "Today's Tasks" widget — today's task list with a small completion ring; tap a row to
 * complete it straight from the home screen.
 */
class WgTodaySTasksProvider : AgamiWidgetBase() {
    override val layoutResId: Int = R.layout.wg_today_s_tasks

    override fun fill(views: RemoteViews, context: Context) {
        val tasks = WidgetData.tasks(context)
        val open = tasks.filter { !it.completed }
        Wg.text(views, R.id.wg_headline, "${tasks.count { it.completed }}/${tasks.size}")
        val pct = Wg.percentOf(tasks.count { it.completed }, tasks.size)
        Wg.text(views, R.id.wg_sub, "$pct% done")
        Wg.graphic(context, views, R.id.wg_ring, RingProgressDraw(pct / 100f), 480, 480)

        // Show the fewest open tasks first, fall back to any tasks when all are done.
        val shown = (open.ifEmpty { tasks }).take(5)
        val rows = shown.map { t ->
            val r = Wg.taskRow(context, t)
            Wg.click(r, R.id.wg_row_root, pendingAction(context, t.id.hashCode(), ACTION_TASK_TOGGLE, "task_id" to t.id))
            r
        }
        Wg.addRows(views, R.id.wg_list, rows)
        Wg.openApp(context, views, R.id.wg_title, "tasks")
    }

    override fun handleAction(context: Context, intent: Intent) {
        if (intent.action == ACTION_TASK_TOGGLE) {
            val id = intent.getStringExtra("task_id") ?: return
            WidgetData.toggleTask(context, id)
            refreshSelf(context)
            refreshAll(context)
        }
    }
}
