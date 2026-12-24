package com.example.widgets

import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.R

/** Slim "Focus" pill widget — a live timer and a play/pause control. */
class WgFocusBarProvider : AgamiWidgetBase() {
    override val layoutResId: Int = R.layout.wg_focus_bar

    override fun fill(views: RemoteViews, context: Context) {
        val t = WidgetData.timer(context)
        val remaining = Wg.timerRemaining(context)
        Wg.text(views, R.id.wg_time, Wg.clock(remaining))
        Wg.imgRes(views, R.id.wg_play, if (t.running) R.drawable.wg_pause else R.drawable.wg_play)
        Wg.click(views, R.id.wg_play, pendingAction(context, 0, ACTION_FOCUS_TOGGLE))
        Wg.openApp(context, views, R.id.wg_menu, "focus")
    }

    override fun handleAction(context: Context, intent: Intent) {
        if (intent.action == ACTION_FOCUS_TOGGLE) {
            WidgetData.toggleTimer(context)
            refreshSelf(context)
            refreshAll(context)
        }
    }
}
