package com.example.widgets

import android.content.Context
import android.widget.RemoteViews
import com.example.R

/** "Budget" widget — current month's money left, a per-category bar and a colour legend. */
class WgBudgetOverviewProvider : AgamiWidgetBase() {
    override val layoutResId: Int = R.layout.wg_budget_overview

    private val dotColors = intArrayOf(
        0xFF3B82F6.toInt(), 0xFF22C55E.toInt(), 0xFFF87171.toInt(),
        0xFF92400E.toInt(), 0xFFA855F7.toInt(), 0xFF0EA5E9.toInt()
    )

    override fun fill(views: RemoteViews, context: Context) {
        val b = WidgetData.currentBudget(context)
        Wg.text(views, R.id.wg_headline, if (b == null) "No budget yet" else "${Wg.inr(b.takeHome - b.spent)} left")
        if (b == null) {
            Wg.graphic(context, views, R.id.wg_bars, BarsDraw(emptyList(), context.getColor(R.color.wg_bar), -1), 640, 256)
            return
        }
        Wg.text(views, R.id.wg_chip, "${Wg.percentOf(b.spent, b.takeHome)}% used")
        val fracs = b.categories.map { (it.spent.toFloat() / it.limit.coerceAtLeast(1)).coerceIn(0.05f, 1f) }
        Wg.graphic(context, views, R.id.wg_bars, BarsDraw(fracs, context.getColor(R.color.wg_bar), -1), 640, 256)
        val legend = b.categories.map { c ->
            val row = Wg.row(context, R.layout.wg_budget_legend_item)
            Wg.dot(row, R.id.wg_legend_dot, dotColors[(c.id.length + c.name.length) % dotColors.size])
            Wg.text(row, R.id.wg_legend_label, c.name)
            row
        }
        Wg.addRows(views, R.id.wg_legend, legend)
        Wg.openApp(context, views, R.id.wg_title, "budget")
    }
}
