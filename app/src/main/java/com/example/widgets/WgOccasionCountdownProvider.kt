package com.example.widgets

import android.content.Context
import android.widget.RemoteViews
import com.example.R

/** "Occasion" widget — the next occasion with a big days-left counter and prep progress. */
class WgOccasionCountdownProvider : AgamiWidgetBase() {
    override val layoutResId: Int = R.layout.wg_occasion_countdown

    override fun fill(views: RemoteViews, context: Context) {
        val next = WidgetData.occasions(context).firstOrNull()
        if (next == null) {
            Wg.text(views, R.id.wg_title, "No upcoming occasions")
            Wg.text(views, R.id.wg_days, "0")
            Wg.text(views, R.id.wg_prep, "Add one in Agami")
        } else {
            Wg.text(views, R.id.wg_title, next.title)
            Wg.text(views, R.id.wg_days, if (next.daysAway <= 0) "0" else next.daysAway.toString())
            Wg.text(views, R.id.wg_prep, "${next.prepDone}/${next.prepTotal} prep done")
        }
        Wg.openApp(context, views, R.id.wg_title, "occasions")
    }
}
