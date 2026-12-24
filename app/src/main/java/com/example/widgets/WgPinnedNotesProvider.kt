package com.example.widgets

import android.content.Context
import android.widget.RemoteViews
import com.example.R

/** "Pinned Notes" widget — up to four pinned notes in two columns, coloured by their tint. */
class WgPinnedNotesProvider : AgamiWidgetBase() {
    override val layoutResId: Int = R.layout.wg_pinned_notes

    private val cardRes = mapOf(
        "SKY" to R.drawable.wg_note_card_sky,
        "PEACH" to R.drawable.wg_note_card_peach,
        "LAVENDER" to R.drawable.wg_note_card_lav,
        "MINT" to R.drawable.wg_note_card_mint,
        "SAND" to R.drawable.wg_note_card_sand,
        "NEUTRAL" to R.drawable.wg_note_card_sand
    )

    override fun fill(views: RemoteViews, context: Context) {
        val notes = WidgetData.notes(context).filter { it.pinned }.take(4)
        val left = notes.filterIndexed { i, _ -> i % 2 == 0 }
        val right = notes.filterIndexed { i, _ -> i % 2 == 1 }
        Wg.addRows(views, R.id.wg_left, left.map { noteCard(context, it) })
        Wg.addRows(views, R.id.wg_right, right.map { noteCard(context, it) })
        Wg.openApp(context, views, R.id.wg_add, "notes")
    }

    private fun noteCard(context: Context, n: WidgetData.WgNote): RemoteViews {
        val r = Wg.row(context, R.layout.wg_note_item)
        Wg.bgDrawable(r, R.id.wg_note_root, cardRes[n.color] ?: R.drawable.wg_note_card_sky)
        Wg.text(r, R.id.wg_note_title, n.title.ifEmpty { "Untitled" })
        Wg.text(r, R.id.wg_note_body, n.body)
        Wg.openApp(context, r, R.id.wg_note_root, "notes")
        return r
    }
}
