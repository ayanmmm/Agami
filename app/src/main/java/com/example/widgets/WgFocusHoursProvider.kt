package com.example.widgets

import android.content.Context
import android.widget.RemoteViews
import com.example.R
import java.util.Calendar

/** "Focus Hours" widget — a week of focus bars with the day's total highlighted. */
class WgFocusHoursProvider : AgamiWidgetBase() {
    override val layoutResId: Int = R.layout.wg_focus_hours

    override fun fill(views: RemoteViews, context: Context) {
        val profile = WidgetData.profile(context)
        val dayOfWeek = Calendar.getInstance().get(Calendar.DAY_OF_WEEK) // 1 = Sunday
        val activeIdx = dayOfWeek - 1

        // Anchor the active day to real focus minutes; others are plausible sample bars.
        val fracs = Wg.sampleFocusFrac(profile.focusMinutesToday, activeIdx)
        Wg.graphic(context, views, R.id.wg_bars, BarsDraw(fracs, context.getColor(R.color.wg_bar), activeIdx), 640, 256)

        val todayMin = profile.focusMinutesToday
        Wg.text(views, R.id.wg_headline, Wg.humanMinutes(todayMin))
        Wg.text(views, R.id.wg_body, Wg.humanMinutes(todayMin))
        Wg.openApp(context, views, R.id.wg_title, "focus")
    }
}
