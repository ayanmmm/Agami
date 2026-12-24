package com.example.widgets

import android.content.Context
import android.widget.RemoteViews
import com.example.R
import java.util.Calendar
import java.util.Locale

/** "Timeline" widget — a 12-month strip with the current month highlighted, plus upcoming occasions. */
class WgCalendarTimelineProvider : AgamiWidgetBase() {
    override val layoutResId: Int = R.layout.wg_calendar_timeline

    override fun fill(views: RemoteViews, context: Context) {
        val cal = Calendar.getInstance()
        val monthName = cal.getDisplayName(Calendar.MONTH, Calendar.LONG, Locale.getDefault()).uppercase(Locale.getDefault())
        val year = cal.get(Calendar.YEAR)
        val activeMonth = cal.get(Calendar.MONTH)

        Wg.graphic(context, views, R.id.wg_strip, MonthStripDraw(activeMonth), 1024, 128)
        Wg.text(views, R.id.wg_month, "$monthName $year")

        val occasions = WidgetData.occasions(context).take(4)
        val rows = occasions.map { o ->
            val r = Wg.occasionRow(context, o)
            Wg.openApp(context, r, R.id.wg_occ_root, "occasions")
            r
        }
        Wg.addRows(views, R.id.wg_events, rows)
        Wg.openApp(context, views, R.id.wg_add, "calendar")
    }
}
