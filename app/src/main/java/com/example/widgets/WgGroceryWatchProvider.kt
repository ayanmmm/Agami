package com.example.widgets

import android.content.Context
import android.widget.RemoteViews
import com.example.R

/** "Grocery Watch" widget — tracked grocery items with price and a (sample) price-change chip. */
class WgGroceryWatchProvider : AgamiWidgetBase() {
    override val layoutResId: Int = R.layout.wg_grocery_watch

    override fun fill(views: RemoteViews, context: Context) {
        val items = WidgetData.groceries(context).take(5)
        val rows = items.map { g -> groceryWatchRow(context, g) }
        Wg.addRows(views, R.id.wg_list, rows)
        Wg.openApp(context, views, R.id.wg_add, "groceries")
    }

    private fun groceryWatchRow(context: Context, g: WidgetData.WgGrocery): RemoteViews {
        val r = Wg.row(context, R.layout.wg_row_grocery_watch)
        Wg.text(r, R.id.wg_gro_title, g.name)
        Wg.text(r, R.id.wg_gro_store, g.store)
        Wg.text(r, R.id.wg_gro_price, Wg.inr(g.price))
        // No live price feed, so show a stable, item-specific sample change.
        val delta = (g.name.length * 7) % 21 - 10 // -10..+10
        Wg.text(r, R.id.wg_gro_pct, if (delta <= 0) "${delta}%" else "+$delta%")
        Wg.show(r, R.id.wg_gro_pct, delta != 0)
        return r
    }
}
