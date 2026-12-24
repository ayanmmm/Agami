package com.example.widgets

import android.content.Context
import android.widget.RemoteViews
import com.example.R

/** "Tasks Completed" widget — an overall completion ring for the task list. */
class WgTaskCompletionsProvider : AgamiWidgetBase() {
    override val layoutResId: Int = R.layout.wg_task_completions

    override fun fill(views: RemoteViews, context: Context) {
        val tasks = WidgetData.tasks(context)
        val done = tasks.count { it.completed }
        val frac = if (tasks.isEmpty()) 0f else done.toFloat() / tasks.size
        Wg.text(views, R.id.wg_headline, "$done/${tasks.size}")
        Wg.text(views, R.id.wg_sub, "${Wg.percentOf(done, tasks.size)}% of ${tasks.size} tasks")
        Wg.graphic(context, views, R.id.wg_ring, RingProgressDraw(frac), 480, 480)
        Wg.openApp(context, views, R.id.wg_title, "tasks")
    }
}
