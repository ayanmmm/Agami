package com.example.widgets

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent

/** Triggers a refresh of every registered Agami widget. Call from the app after any data change. */
object WidgetRefresher {
    const val ACTION_REFRESH = "com.example.action.REFRESH_ALL_WIDGETS"

    fun refreshAll(context: Context) {
        val intent = Intent(ACTION_REFRESH).setPackage(context.packageName)
        context.sendBroadcast(intent)
    }
}
