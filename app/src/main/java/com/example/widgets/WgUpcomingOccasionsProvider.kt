package com.example.widgets

import android.content.Context
import android.widget.RemoteViews
import com.example.R
import java.util.Calendar
import java.util.Locale

/** "Occasions" widget — the next few occasions as coloured date pills with a status chip. */
class WgUpcomingOccasionsProvider : AgamiWidgetBase() {
    override val layoutResId: Int = R.layout.wg_upcoming_occasions

    // Pill colour cycles by position so the list reads like the mockup (red, blue, purple).
    private val pillRes = listOf(
        R.drawable.wg_pill_red, R.drawable.wg_pill_blue, R.drawable.wg_pill_purple
    )

    override fun fill(views: RemoteViews, context: Context) {
        val occasions = WidgetData.occasions(context).take(4)
        val rows = occasions.mapIndexed { i, o -> occasionPillRow(context, o, i) }
        Wg.addRows(views, R.id.wg_list, rows)
        Wg.openApp(context, views, R.id.wg_add, "occasions")
        Wg.openApp(context, views, R.id.wg_title, "occasions")
    }

    private fun occasionPillRow(context: Context, o: WidgetData.WgOccasion, index: Int): RemoteViews {
        val r = Wg.row(context, R.layout.wg_row_occasion_pill)
        Wg.bgDrawable(r, R.id.wg_occ_pill, pillRes[index % pillRes.size])
        Wg.text(r, R.id.wg_occ_pill, pillText(o))
        Wg.text(r, R.id.wg_occ_title, o.title)

        // Status chip: green "ready" when all prep is done, amber when close, grey otherwise.
        val chip: String
        val chipRes: Int
        when {
            o.prepTotal > 0 && o.prepDone >= o.prepTotal -> { chip = "Ready ✓"; chipRes = R.drawable.wg_chip_green }
            o.daysAway <= 7 && o.daysAway >= 0 -> { chip = if (o.daysAway == 0) "Today" else "${o.daysAway}d left"; chipRes = R.drawable.wg_chip_amber }
            else -> { chip = "${o.daysAway}d"; chipRes = R.drawable.wg_chip_gray }
        }
        Wg.text(r, R.id.wg_occ_chip, chip)
        Wg.bgDrawable(r, R.id.wg_occ_chip, chipRes)

        Wg.openApp(context, r, R.id.wg_occ_root, "occasions")
        return r
    }

    /** "DEC 20" style pill text from the stored label, or a fallback from daysAway. */
    private fun pillText(o: WidgetData.WgOccasion): String {
        if (o.dateLabel.isNotEmpty()) return o.dateLabel.uppercase(Locale.getDefault())
        val c = Calendar.getInstance()
        c.add(Calendar.DAY_OF_MONTH, o.daysAway)
        val month = c.getDisplayName(Calendar.MONTH, Calendar.SHORT, Locale.getDefault())
        return String.format(Locale.getDefault(), "%s %02d", month.uppercase(Locale.getDefault()), c.get(Calendar.DAY_OF_MONTH))
    }
}
