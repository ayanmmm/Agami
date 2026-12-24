package com.example.widgets

import android.content.Context
import android.widget.RemoteViews
import com.example.R

/** "New note" widget — surfaces the most recent note; + opens the note editor. */
class WgQuickNoteProvider : AgamiWidgetBase() {
    override val layoutResId: Int = R.layout.wg_quick_note

    override fun fill(views: RemoteViews, context: Context) {
        val note = WidgetData.notes(context).lastOrNull()
        if (note == null) {
            Wg.text(views, R.id.wg_title, "New note")
            Wg.text(views, R.id.wg_tag, "Note")
            Wg.text(views, R.id.wg_body, "Tap + to start a note in Agami.")
        } else {
            Wg.text(views, R.id.wg_title, note.title.ifEmpty { "Untitled" })
            Wg.text(views, R.id.wg_tag, note.tag.ifEmpty { "Note" })
            Wg.text(views, R.id.wg_body, note.body.ifEmpty { "No details yet." })
        }
        Wg.openApp(context, views, R.id.wg_add, "add_note")
        Wg.openApp(context, views, R.id.wg_title, "notes")
    }
}
