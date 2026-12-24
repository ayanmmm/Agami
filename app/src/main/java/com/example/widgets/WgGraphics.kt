package com.example.widgets

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.drawable.Drawable
import kotlin.math.max
import kotlin.math.min

/** Draws the three concentric 3D-style progress rings for the "Today" widget. */
class RingDraw(
    private val taskFrac: Float,
    private val habitFrac: Float,
    private val focusFrac: Float
) : Drawable() {
    private val outer = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND
    }
    private val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeCap = Paint.Cap.BUTT
    }

    private fun ring(c: Canvas, cx: Float, cy: Float, r: Float, w: Float, frac: Float, color: Int, light: Int) {
        bg.color = Color.argb(40, 4, 28, 54)
        c.drawArc(cx - r, cy - r, 2 * r, 2 * r, 0f, 360f, false, bg)
        outer.color = color
        c.drawArc(cx - r, cy - r, 2 * r, 2 * r, -90f, 360f * frac.coerceIn(0f, 1f), false, outer)
        outer.color = light
        c.drawArc(cx - r + w * 0.5f, cy - r + w * 0.5f, 2 * r - w, 2 * r - w, -95f, 360f * frac.coerceIn(0f, 1f) * 0.55f, false, outer)
    }

    override fun draw(canvas: Canvas) {
        val cx: Float; val cy: Float; val r0: Float
        if (bounds.isEmpty) {
            val d = 96
            cx = d / 2f; cy = d / 2f; r0 = d * 0.42f
        } else {
            val b = bounds
            val size = min(b.width(), b.height())
            cx = b.left + size / 2f; cy = b.top + size / 2f; r0 = size * 0.46f
        }
        val w = r0 * 0.30f
        ring(canvas, cx, cy, r0, w, taskFrac, 0xFF1D5A8A.toInt(), 0x66A3CBE8)
        ring(canvas, cx, cy, r0 - w * 1.25f, w, habitFrac, 0xFFE2543E.toInt(), 0x66FFB3A3)
        ring(canvas, cx, cy, r0 - w * 2.5f, w, focusFrac, 0xFF22C55E.toInt(), 0x66B8F5CE)
    }

    override fun setAlpha(alpha: Int) {}
    override fun setColorFilter(colorFilter: ColorFilter?) {}
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}

/** Draws a columnar bar chart (e.g. focus hours). [activeIdx] is highlighted in a lighter shade. */
class BarsDraw(private val fracs: List<Float>, private val baseColor: Int, private val activeIdx: Int) : Drawable() {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val grid = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; color = 0x2241474F
    }
    private val active = 0xFF5AA9E6.toInt()

    override fun draw(canvas: Canvas) {
        if (bounds.isEmpty) return
        val b = bounds
        for (i in 1..3) {
            val gy = b.top + (b.height() - 8f) * i / 4f
            canvas.drawLine(b.left + 4f, gy, b.right - 4f, gy, grid)
        }
        val n = fracs.size.coerceAtLeast(1)
        val gap = b.width() * 0.05f
        val bw = (b.width() - gap * (n + 1)) / n
        fracs.forEachIndexed { i, f ->
            val frac = f.coerceIn(0.05f, 1f)
            val h = (b.height() - 8f) * frac
            val left = b.left + gap + i * (bw + gap)
            val top = b.bottom - 8f - h
            p.color = if (i == activeIdx) active else baseColor
            canvas.drawRoundRect(left + bw * 0.15f, top, left + bw * 0.85f, b.bottom - 8f, 6f, 6f, p)
        }
    }

    override fun setAlpha(alpha: Int) {}
    override fun setColorFilter(colorFilter: ColorFilter?) {}
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}

/** Draws a 5-week x 7-day habit heat-map grid. */
class HeatmapDraw(private val cells: List<Boolean>) : Drawable() {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)

    override fun draw(canvas: Canvas) {
        if (bounds.isEmpty) return
        val b = bounds
        val weeks = 5
        val days = 7
        val n = (weeks * days).coerceAtLeast(1)
        val availW = b.width()
        val availH = b.height()
        val gap = availW * 0.03f.coerceAtMost(4f)
        val cell = min((availW - gap * (weeks - 1)) / weeks, (availH - gap * (days - 1)) / days)
        val gridW = weeks * cell + (weeks - 1) * gap
        val offX = (availW - gridW) / 2f
        cells.forEachIndexed { i, done ->
            val w = i % weeks
            val d = i / weeks
            val left = b.left + offX + w * (cell + gap)
            val top = b.top + d * (cell + gap)
            p.color = if (done) 0xFF4ADE80.toInt() else 0x2622C55E.toInt()
            val r = cell / 2
            canvas.drawRoundRect(left + r * 0.2f, top + r * 0.2f, left + cell - r * 0.2f, top + cell - r * 0.2f, r, r, p)
        }
    }

    override fun setAlpha(alpha: Int) {}
    override fun setColorFilter(colorFilter: ColorFilter?) {}
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}

/** A single rounded progress ring (task completion, today's tasks...). */
class RingProgressDraw(
    private val frac: Float,
    private val color: Int = 0xFF22C55E.toInt(),
    private val track: Int = 0x26041C36,
    private val strokeWidth: Float = 0.14f
) : Drawable() {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND }

    override fun draw(canvas: Canvas) {
        if (bounds.isEmpty) return
        val b = bounds
        val size = min(b.width(), b.height())
        val cx = b.left + size / 2f
        val cy = b.top + size / 2f
        val r = size / 2f - size * strokeWidth - 2f
        val w = size * strokeWidth
        p.color = track
        p.strokeWidth = w
        canvas.drawCircle(cx, cy, r, p)
        p.color = color
        val sweep = 360f * frac.coerceIn(0f, 1f)
        if (sweep > 0.5f) canvas.drawArc(cx - r, cy - r, 2 * r, 2 * r, -90f, sweep, false, p)
    }

    override fun setAlpha(alpha: Int) {}
    override fun setColorFilter(colorFilter: ColorFilter?) {}
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}

/**
 * A month calendar grid (7 columns x up to 6 weeks). Marks today with a filled
 * blue circle and shows a green dot on days that carry events.
 */
class CalendarGridDraw(
    private val daysInMonth: Int,
    private val firstWeekdayIndex: Int, // 0 = Sunday
    private val todayIndex: Int,         // 1..31, 0 if not the current month
    private val eventDays: Set<Int>       // days 1..31
) : Drawable() {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val pText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        color = 0xFF041C36.toInt()
        isFakeBoldText = false
    }

    override fun draw(canvas: Canvas) {
        if (bounds.isEmpty) return
        val b = bounds
        val cols = 7
        val weeks = ((daysInMonth - 1) / cols + 1 + firstWeekdayIndex) / cols
        val cell = min(b.width() / cols.toFloat(), b.height() / weeks.toFloat())
        val offX = (b.width() - cell * cols) / 2f
        val offY = (b.height() - cell * weeks) / 2f
        pText.textSize = cell * 0.34f
        var day = 1
        for (w in 0 until weeks) {
            for (c in 0 until cols) {
                val idx = w * cols + c
                val left = b.left + offX + c * cell
                val top = b.top + offY + w * cell
                if (idx < firstWeekdayIndex || day > daysInMonth) continue
                val cx = left + cell / 2f
                val cy = top + cell / 2f
                if (day == todayIndex) {
                    p.color = 0xFF3B82F6.toInt()
                    canvas.drawCircle(cx, cy, cell * 0.38f, p)
                    pText.color = 0xFFFFFFFF.toInt()
                } else {
                    pText.color = 0xFF041C36.toInt()
                }
                canvas.drawText(day.toString(), cx, cy + pText.textSize * 0.35f, pText)
                if (day in eventDays && day != todayIndex) {
                    p.color = 0xFF22C55E.toInt()
                    canvas.drawCircle(cx, top + cell - cell * 0.14f, cell * 0.055f, p)
                }
                day++
            }
        }
    }

    override fun setAlpha(alpha: Int) {}
    override fun setColorFilter(colorFilter: ColorFilter?) {}
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}

/** A 12-month strip; the [activeMonth] (0-based) cell is filled blue. */
class MonthStripDraw(private val activeMonth: Int) : Drawable() {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val pText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        color = 0xFF41474F.toInt()
    }

    override fun draw(canvas: Canvas) {
        if (bounds.isEmpty) return
        val b = bounds
        val cell = b.width() / 12f
        pText.textSize = b.height() * 0.30f
        for (m in 0 until 12) {
            val left = b.left + m * cell
            val top = b.top + b.height() * 0.16f
            if (m == activeMonth) {
                p.color = 0xFF3B82F6.toInt()
                canvas.drawRoundRect(left + cell * 0.06f, top - b.height() * 0.14f, left + cell * 0.94f, top + b.height() * 0.86f, b.height() * 0.3f, b.height() * 0.3f, p)
                pText.color = 0xFFFFFFFF.toInt()
            } else {
                pText.color = 0xFF41474F.toInt()
            }
            canvas.drawText("JFMAMJJASOND"[m].toString(), left + cell / 2f, top + b.height() * 0.78f, pText)
        }
    }

    override fun setAlpha(alpha: Int) {}
    override fun setColorFilter(colorFilter: ColorFilter?) {}
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}

/**
 * A single row of 7 dots (one per weekday). Each slot is either empty (light ring) or
 * filled with its [colors] entry — used by the weekly-routines grid.
 */
class RowDotsDraw(private val filled: List<Boolean>, private val colors: List<Int>) : Drawable() {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val ringP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; color = 0x3341474F; strokeWidth = 1.5f
    }

    override fun draw(canvas: Canvas) {
        if (bounds.isEmpty) return
        val b = bounds
        val n = filled.size.coerceAtLeast(7)
        val gap = b.width() / (n + 1f)
        val r = min(gap * 0.32f, b.height() * 0.28f).coerceAtLeast(3f)
        filled.forEachIndexed { i, isFilled ->
            val cx = b.left + gap * (i + 1)
            val cy = b.top + b.height() / 2f
            if (i >= filled.size) return@forEachIndexed
            if (isFilled) {
                p.color = colors[i]
                canvas.drawCircle(cx, cy, r, p)
            } else {
                canvas.drawCircle(cx, cy, r, ringP)
            }
        }
    }

    override fun setAlpha(alpha: Int) {}
    override fun setColorFilter(colorFilter: ColorFilter?) {}
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}

/**
 * Stacked vertical bar chart — one bar per day, stacked segments per category
 * (bottom-to-top). Each column is a list of [StackedSegment].
 */
class StackedBarsDraw(
    private val columns: List<List<StackedSegment>>
) : Drawable() {
    data class StackedSegment(val color: Int, val value: Int)

    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val grid = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; color = 0x2241474F
    }
    private val maxTotal = columns.maxOfOrNull { it.sumOf { s -> s.value.toLong() } }?.toInt() ?: 1

    override fun draw(canvas: Canvas) {
        if (bounds.isEmpty) return
        val b = bounds
        for (i in 1..3) {
            val gy = b.top + (b.height() - 8f) * i / 4f
            canvas.drawLine(b.left + 4f, gy, b.right - 4f, gy, grid)
        }
        val n = columns.size.coerceAtLeast(1)
        val gap = b.width() * 0.07f
        val bw = (b.width() - gap * (n + 1)) / n
        val maxH = b.height() - 8f
        columns.forEachIndexed { colIdx, segs ->
            val barW = bw * 0.55f
            val left = b.left + gap + colIdx * (bw + gap) + (bw - barW) / 2f
            var yCursor = b.bottom - 8f
            segs.forEach { s ->
                val h = if (maxTotal <= 0) 0f else maxH * s.value / maxTotal
                p.color = s.color
                canvas.drawRoundRect(left, yCursor - h, left + barW, yCursor, 3f, 3f, p)
                yCursor -= h
            }
        }
    }

    override fun setAlpha(alpha: Int) {}
    override fun setColorFilter(colorFilter: ColorFilter?) {}
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}
