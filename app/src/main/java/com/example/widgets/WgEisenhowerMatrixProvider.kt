package com.example.widgets

import android.content.Context
import android.widget.RemoteViews
import com.example.R

/** "Plan Your Day" widget — an Eisenhower matrix with open-task counts and one headline task per quadrant. */
class WgEisenhowerMatrixProvider : AgamiWidgetBase() {
    override val layoutResId: Int = R.layout.wg_eisenhower_matrix

    override fun fill(views: RemoteViews, context: Context) {
        val tasks = WidgetData.tasks(context).filter { !it.completed }
        fun q(code: String, countId: Int, titleId: Int) {
            val qTasks = tasks.filter { it.quadrant == code }
            Wg.text(views, countId, qTasks.size.toString())
            val headline = qTasks.firstOrNull()?.title
            Wg.text(views, titleId, if (headline == null) "—" else headline)
        }
        q("Q1", R.id.wg_q1c, R.id.wg_q1t)
        q("Q2", R.id.wg_q2c, R.id.wg_q2t)
        q("Q3", R.id.wg_q3c, R.id.wg_q3t)
        q("Q4", R.id.wg_q4c, R.id.wg_q4t)

        val upcoming = tasks.firstOrNull { it.quadrant == "Q3" }
        if (upcoming != null) {
            val row = Wg.taskRow(context, upcoming, showChip = false)
            Wg.addRows(views, R.id.wg_upcoming, listOf(row))
        }
        Wg.openApp(context, views, R.id.wg_title, "eisenhower")
    }
}
