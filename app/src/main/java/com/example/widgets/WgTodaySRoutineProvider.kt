package com.example.widgets

import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.R

/** "Today's Routine" widget — the day's routines with a progress bar; tap a row to complete it. */
class WgTodaySRoutineProvider : AgamiWidgetBase() {
    override val layoutResId: Int = R.layout.wg_today_s_routine

    private val tints = listOf(
        0xFFE3F1FD.toInt(), 0xFFFDECE5.toInt(), 0xFFEEE9FE.toInt(),
        0xFFE4F5EC.toInt(), 0xFFFDF3DE.toInt(), 0xFFF1F5F9.toInt()
    )

    override fun fill(views: RemoteViews, context: Context) {
        val routines = WidgetData.routines(context)
        val done = routines.count { it.doneToday }
        Wg.text(views, R.id.wg_headline, "$done/${routines.size}")
        Wg.text(views, R.id.wg_sub, "$done of ${routines.size} done")
        Wg.progress(views, R.id.wg_progress, Wg.percentOf(done, routines.size))

        val rows = routines.take(5).mapIndexed { i, r ->
            val row = Wg.cardRow(context, tints[i % tints.size], r.title, r.time, r.doneToday)
            Wg.click(row, R.id.wg_card_root, pendingAction(context, r.id.hashCode(), ACTION_ROUTINE_TOGGLE, "routine_id" to r.id))
            row
        }
        Wg.addRows(views, R.id.wg_list, rows)
        Wg.openApp(context, views, R.id.wg_title, "routines")
    }

    override fun handleAction(context: Context, intent: Intent) {
        val id = intent.getStringExtra("routine_id") ?: return
        WidgetData.toggleRoutine(context, id)
        refreshSelf(context)
        refreshAll(context)
    }
}
