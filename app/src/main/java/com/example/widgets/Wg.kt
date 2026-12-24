package com.example.widgets

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.widget.RemoteViews
import android.view.View
import com.example.MainActivity
import com.example.R
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Shared builders for the Agami home-screen widgets. */
object Wg {
    /** Glass card (the layout already carries the glass background). */
    fun card(context: Context, layoutRes: Int) = RemoteViews(context.packageName, layoutRes)

    /** One repeated row; append rows to a container with [addRows]. */
    fun row(context: Context, layoutRes: Int) = RemoteViews(context.packageName, layoutRes)

    fun text(v: RemoteViews, id: Int, value: String) = v.setTextViewText(id, value)

    fun show(v: RemoteViews, id: Int, visible: Boolean) =
        v.setViewVisibility(id, if (visible) View.VISIBLE else View.GONE)

    fun bg(v: RemoteViews, id: Int, color: Int) = v.setInt(id, "setBackgroundColor", color)

    fun imgRes(v: RemoteViews, id: Int, res: Int) = v.setInt(id, "setImageResource", res)

    /**
     * Renders [drawable] into a [Bitmap] and hands it to the target ImageView via
     * [RemoteViews.setImageViewBitmap] — modern Android can only transfer bitmaps,
     * resources, icons or URIs (not arbitrary [Drawable]s) across the binder.
     */
    fun graphic(ctx: Context, v: RemoteViews, id: Int, drawable: Drawable, wPx: Int = 640, hPx: Int = 480) {
        val bitmap = Bitmap.createBitmap(wPx, hPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, wPx, hPx)
        drawable.draw(canvas)
        v.setImageViewBitmap(id, bitmap)
    }

    fun progress(v: RemoteViews, id: Int, percent: Int) =
        v.setInt(id, "setProgress", percent.coerceIn(0, 100))

    /** Sets an ImageView's check image. */
    fun check(v: RemoteViews, id: Int, on: Boolean) =
        v.setInt(id, "setImageResource", if (on) R.drawable.wg_check_on else R.drawable.wg_check_off)

    /** Tints a white-dot ImageView to [color] (used for streak dots). */
    fun dot(v: RemoteViews, id: Int, color: Int) = v.setInt(id, "setColorFilter", color)

    /** Sets a TextView's text color to [color]. */
    fun textColor(v: RemoteViews, id: Int, color: Int) = v.setInt(id, "setTextColor", color)

    /** Adds a drawable background to a view (e.g. a coloured pill). */
    fun bgDrawable(v: RemoteViews, id: Int, res: Int) = v.setInt(id, "setBackgroundResource", res)

    /** Per-row / per-tile click target. */
    fun click(v: RemoteViews, id: Int, pi: PendingIntent) = v.setOnClickPendingIntent(id, pi)

    fun openApp(ctx: Context, v: RemoteViews, id: Int, action: String = "", requestCode: Int = -1) {
        val i = Intent(ctx, MainActivity::class.java).apply {
            putExtra("wg_action", action)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        // Distinct code per action so one pending intent never clobbers another's extras.
        val code = if (requestCode >= 0) requestCode else "wg_${action}".hashCode().and(0x3FFFFFFF)
        val pi = PendingIntent.getActivity(
            ctx, code, i,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        v.setOnClickPendingIntent(id, pi)
    }

    /** Adds [rows] to the vertical container [containerId] (top to bottom). */
    fun addRows(v: RemoteViews, containerId: Int, rows: List<RemoteViews>) {
        rows.forEach { v.addView(containerId, it) }
    }

    fun todayShort(): String = SimpleDateFormat("MMM d", Locale.getDefault()).format(Date())

    fun inr(amount: Int): String =
        "₹" + NumberFormat.getIntegerInstance(Locale.getDefault()).format(amount)

    fun percentOf(num: Int, den: Int): Int = if (den <= 0) 0 else (num * 100 / den)

    /** "25:00" style clock for [ms] (capped display, floors at 0). */
    fun clock(ms: Long): String {
        val total = ms.coerceAtLeast(0) / 1000
        val m = total / 60
        val s = total % 60
        return "%d:%02d".format(m, s)
    }

    /** "1h 20m" style for [minutes]. */
    fun humanMinutes(minutes: Int): String {
        val m = minutes.coerceAtLeast(0)
        val h = m / 60
        val rem = m % 60
        return if (h > 0) "${h}h ${rem}m" else "${rem}m"
    }

    /**
     * The remaining ms of the shared focus timer: a live value if running (and not yet
     * finished), the full duration if idle. [now] lets a refresh compute fresh values.
     */
    fun timerRemaining(context: Context, now: Long = System.currentTimeMillis()): Long {
        val t = WidgetData.timer(context)
        return when {
            !t.running -> t.durationMs
            now < t.targetEpochMs -> t.targetEpochMs - now
            else -> 0L
        }
    }

    /** A stable pseudo-random bar height in [0.3, 0.9] for a [seed] day. */
    private fun seededBar(seed: Int): Float = (30 + ((seed * 37) % 61)) / 100f

    /**
     * Seven plausible daily focus fractions (Mon..Sun). Only today's value is anchored to
     * the real [minutesToday]; the rest are stable sample heights so the chart looks live.
     */
    fun sampleFocusFrac(minutesToday: Int, activeDayIndex: Int): List<Float> =
        (0 until 7).map { i ->
            if (i == activeDayIndex) {
                (((minutesToday.coerceIn(0, 480)) / 480f) * 0.9f + 0.1f).coerceIn(0.3f, 0.9f)
            } else seededBar(minutesToday + i * 13)
        }

    // ---- row builders ----

    /** A task row (wg_row_task): check state, title, due/sub, optional time chip. */
    fun taskRow(context: Context, t: WidgetData.WgTask, showChip: Boolean = true): RemoteViews {
        val r = row(context, R.layout.wg_row_task)
        text(r, R.id.wg_row_title, t.title)
        text(r, R.id.wg_row_sub, t.due)
        check(r, R.id.wg_row_check, t.completed)
        if (showChip && t.time.isNotEmpty()) {
            show(r, R.id.wg_row_chip, true)
            text(r, R.id.wg_row_chip, t.time)
        } else show(r, R.id.wg_row_chip, false)
        return r
    }

    /** A pastel card row (wg_row_card): tint strip, title, sub, action button. */
    fun cardRow(
        context: Context,
        tintColor: Int,
        title: String,
        sub: String,
        on: Boolean = false
    ): RemoteViews {
        val r = row(context, R.layout.wg_row_card)
        bg(r, R.id.wg_item_tint, tintColor)
        text(r, R.id.wg_item_title, title)
        text(r, R.id.wg_item_sub, sub)
        check(r, R.id.wg_item_action, on)
        return r
    }

    /** An occasion row (wg_row_occasion). */
    fun occasionRow(context: Context, o: WidgetData.WgOccasion): RemoteViews {
        val r = row(context, R.layout.wg_row_occasion)
        text(r, R.id.wg_occ_title, o.title)
        text(r, R.id.wg_occ_sub, listOf(o.dateLabel, o.category).filter { it.isNotEmpty() }.joinToString(" · "))
        text(r, R.id.wg_occ_days, if (o.daysAway == 0) "Today" else "${o.daysAway}d")
        text(r, R.id.wg_occ_prep, "${o.prepDone}/${o.prepTotal}")
        return r
    }

    /** A grocery row (wg_row_grocery). */
    fun groceryRow(context: Context, g: WidgetData.WgGrocery): RemoteViews {
        val r = row(context, R.layout.wg_row_grocery)
        text(r, R.id.wg_gro_name, g.name)
        text(r, R.id.wg_gro_store, listOf(g.unit, g.store).filter { it.isNotEmpty() }.joinToString(" · "))
        text(r, R.id.wg_gro_price, inr(g.price))
        return r
    }
}
