package com.example.widgets

import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.R

/** "Quick Expense" widget — tap a preset amount to log a spend against the current month's budget. */
class WgQuickExpenseProvider : AgamiWidgetBase() {
    override val layoutResId: Int = R.layout.wg_quick_expense

    private val presets = intArrayOf(50, 100, 500, 1000, 5000)

    override fun fill(views: RemoteViews, context: Context) {
        val b = WidgetData.currentBudget(context)
        Wg.text(views, R.id.wg_spent, if (b == null) "No budget yet" else Wg.inr(b.spent))

        val buttons = presets.map { amt ->
            val row = Wg.row(context, R.layout.wg_expense_button)
            Wg.text(row, R.id.wg_exp_btn, "+${Wg.inr(amt)}")
            Wg.click(row, R.id.wg_exp_btn, pendingAction(context, amt, ACTION_EXPENSE_LOG, "amount" to amt.toString()))
            row
        }
        Wg.addRows(views, R.id.wg_buttons, buttons)
        Wg.openApp(context, views, R.id.wg_title, "budget")
    }

    override fun handleAction(context: Context, intent: Intent) {
        val amount = intent.getStringExtra("amount")?.toIntOrNull() ?: return
        WidgetData.logExpense(context, amount)
        refreshSelf(context)
        refreshAll(context)
    }
}
