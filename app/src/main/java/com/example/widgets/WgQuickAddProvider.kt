package com.example.widgets

import android.content.Context
import android.widget.RemoteViews
import com.example.R

/** "Quick Add" widget — four tiles that open the matching Agami screen (task, note, focus, expense). */
class WgQuickAddProvider : AgamiWidgetBase() {
    override val layoutResId: Int = R.layout.wg_quick_add

    override fun fill(views: RemoteViews, context: Context) {
        Wg.openApp(context, views, R.id.wg_qa_task, "add_task")
        Wg.openApp(context, views, R.id.wg_qa_note, "add_note")
        Wg.openApp(context, views, R.id.wg_qa_focus, "add_focus")
        Wg.openApp(context, views, R.id.wg_qa_expense, "add_expense")
    }
}
