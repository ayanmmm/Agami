package com.example.widgets

import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.R

/** Square "Focus" widget — a large countdown with a play/pause control. */
class WgFocusTimerProvider : AgamiWidgetBase() {
    override val layoutResId: Int = R.layout.wg_focus_timer

    override fun fill(views: RemoteViews, context: Context) {
        val t = WidgetData.timer(context)
        Wg.text(views, R.id.wg_time, Wg.clock(Wg.timerRemaining(context)))
        Wg.imgRes(views, R.id.wg_play, if (t.running) R.drawable.wg_pause else R.drawable.wg_play)
        Wg.click(views, R.id.wg_play, pendingAction(context, 0, ACTION_FOCUS_TOGGLE))
        Wg.openApp(context, views, R.id.wg_menu, "focus")
        // Home-screen widgets can't tick every second, so this shows the target time or the
        // last known remaining time; tap play/pause to start or pause, or open the app to live-view.
    }

    override fun handleAction(context: Context, intent: Intent) {
        if (intent.action == ACTION_FOCUS_TOGGLE) {
            WidgetData.toggleTimer(context)
            refreshSelf(context)
            refreshAll(context)
        }
    }
}
