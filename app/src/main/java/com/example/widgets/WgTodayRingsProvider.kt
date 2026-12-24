package com.example.widgets

import android.content.Context
import android.widget.RemoteViews
import com.example.R

/** "Today" widget — three concentric progress rings for tasks, habits and focus, with live stats. */
class WgTodayRingsProvider : AgamiWidgetBase() {
    override val layoutResId: Int = R.layout.wg_today_rings

    override fun fill(views: RemoteViews, context: Context) {
        val tasks = WidgetData.tasks(context)
        val done = tasks.count { it.completed }
        val taskFrac = if (tasks.isEmpty()) 0f else done.toFloat() / tasks.size

        val routines = WidgetData.routines(context)
        val habitsDone = routines.count { it.doneToday }
        val habitFrac = if (routines.isEmpty()) 0f else habitsDone.toFloat() / routines.size

        val profile = WidgetData.profile(context)
        val focusTarget = 4 * 60 // 4h target
        val focusFrac = (profile.focusMinutesToday.toFloat() / focusTarget).coerceIn(0f, 1f)

        Wg.graphic(context, views, R.id.wg_rings, RingDraw(taskFrac, habitFrac, focusFrac), 640, 480)
        Wg.text(views, R.id.wg_headline, Wg.todayShort())
        Wg.text(views, R.id.wg_stat1v, "$done/${tasks.size}")
        Wg.text(views, R.id.wg_stat2v, "$habitsDone/${routines.size}")
        Wg.text(views, R.id.wg_stat3v, "${Wg.humanMinutes(profile.focusMinutesToday)}")
        Wg.openApp(context, views, R.id.wg_title, "today")
    }
}
