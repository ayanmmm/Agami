package com.example.widgets

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews

/**
 * Shared base for all Agami home-screen widgets. Each widget fills a [RemoteViews] from the
 * local workspace ([WidgetData]); a broadcast refresh ([WidgetRefresher.ACTION_REFRESH])
 * re-renders every widget after any data mutation.
 */
abstract class AgamiWidgetBase : AppWidgetProvider() {

    /** Widget layout to render. */
    protected abstract val layoutResId: Int

    /** Populates [views] with the widget's live content. */
    protected abstract fun fill(views: RemoteViews, context: Context)

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (id in appWidgetIds) {
            val views = RemoteViews(context.packageName, layoutResId)
            fill(views, context)
            appWidgetManager.updateAppWidget(id, views)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == WidgetRefresher.ACTION_REFRESH) {
            refreshSelf(context)
            return
        }
        handleAction(context, intent)
    }

    /** Widget-specific action broadcasts (checkbox toggles, quick expense, timer play...). */
    protected open fun handleAction(context: Context, intent: Intent) {}

    /** Re-renders every instance of this widget. */
    protected fun refreshSelf(context: Context) {
        val mgr = AppWidgetManager.getInstance(context)
        val ids = mgr.getAppWidgetIds(ComponentName(context, javaClass))
        if (ids.isNotEmpty()) onUpdate(context, mgr, ids)
    }

    /**
     * Re-renders every registered Agami widget, not just this one. Use after a widget-driven
     * mutation (task toggle, quick expense, timer pause) so sibling widgets showing the same
     * data refresh immediately instead of waiting for the periodic update.
     */
    protected fun refreshAll(context: Context) {
        WidgetRefresher.refreshAll(context)
    }

    /** A PendingIntent that opens [com.example.MainActivity] with an optional [action] deep-link. */
    protected fun pendingOpenApp(context: Context, requestCode: Int, action: String = ""): PendingIntent =
        android.app.PendingIntent.getActivity(
            context,
            requestCode,
            Intent(context, com.example.MainActivity::class.java).apply {
                putExtra("wg_action", action)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE
        )

    /** A PendingIntent that broadcasts an action back to this widget's provider. */
    protected fun pendingAction(context: Context, requestCode: Int, action: String, vararg extras: Pair<String, String>): PendingIntent =
        android.app.PendingIntent.getBroadcast(
            context,
            requestCode,
            Intent(context, javaClass).apply {
                setAction(action)
                extras.forEach { (k, v) -> putExtra(k, v) }
            },
            android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE
        )

    companion object {
        const val ACTION_TASK_TOGGLE = "com.example.wg.task.toggle"
        const val ACTION_ROUTINE_TOGGLE = "com.example.wg.routine.toggle"
        const val ACTION_EXPENSE_LOG = "com.example.wg.expense.log"
        const val ACTION_FOCUS_TOGGLE = "com.example.wg.focus.toggle"
    }
}
