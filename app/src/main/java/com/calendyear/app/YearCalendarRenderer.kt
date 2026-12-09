package com.calendyear.app

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import androidx.core.graphics.ColorUtils
import java.time.LocalDate
import java.time.Month
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

/**
 * Draws a whole year (12 months in a 3 x 4 grid) highlighting [today].
 *
 * The top and bottom of the image are left free so the lock screen clock
 * and shortcuts don't cover the calendar.
 */
object YearCalendarRenderer {

    /** Fraction of the height kept free at the top for the lock screen clock. */
    private const val TOP_FREE = 0.30f

    /** Fraction of the height kept free at the bottom for lock screen shortcuts. */
    private const val BOTTOM_FREE = 0.10f

    private const val GRID_COLS = 3
    private const val GRID_ROWS = 4

    fun render(
        width: Int,
        height: Int,
        style: CalendarStyle,
        today: LocalDate = LocalDate.now(),
        locale: Locale = Locale.getDefault(),
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        draw(Canvas(bitmap), width, height, style, today, locale)
        return bitmap
    }

    fun draw(
        canvas: Canvas,
        width: Int,
        height: Int,
        style: CalendarStyle,
        today: LocalDate,
        locale: Locale,
    ) {
        val background = if (style.darkTheme) 0xFF101418.toInt() else 0xFFF6F5F0.toInt()
        val textColor = if (style.darkTheme) 0xFFE8EAED.toInt() else 0xFF202124.toInt()
        val mutedColor = ColorUtils.setAlphaComponent(textColor, 90)
        val onAccent = if (ColorUtils.calculateLuminance(style.accentColor) > 0.5) Color.BLACK else Color.WHITE

        canvas.drawColor(background)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER }

        val w = width.toFloat()
        val h = height.toFloat()
        val sidePad = w * 0.06f
        var top = h * TOP_FREE
        val bottom = h * (1f - BOTTOM_FREE)

        // Year title
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        paint.textSize = w * 0.07f
        paint.color = textColor
        val titleBaseline = top - paint.fontMetrics.ascent
        canvas.drawText(today.year.toString(), w / 2f, titleBaseline, paint)
        top = titleBaseline + paint.fontMetrics.descent + h * 0.015f

        // Month grid
        val gridW = w - 2 * sidePad
        val gridH = bottom - top
        val hGap = w * 0.04f
        val vGap = gridH * 0.025f
        val monthW = (gridW - (GRID_COLS - 1) * hGap) / GRID_COLS
        val monthH = (gridH - (GRID_ROWS - 1) * vGap) / GRID_ROWS

        val weekDays = MonthGrid.weekDays(style.weekStartsMonday)
            .map { it.getDisplayName(TextStyle.NARROW, locale) }

        for (m in 1..12) {
            val col = (m - 1) % GRID_COLS
            val row = (m - 1) / GRID_COLS
            val left = sidePad + col * (monthW + hGap)
            val monthTop = top + row * (monthH + vGap)
            drawMonth(
                canvas, paint, YearMonth.of(today.year, m), left, monthTop, monthW, monthH,
                style, today, locale, weekDays, textColor, mutedColor, onAccent,
            )
        }
    }

    private fun drawMonth(
        canvas: Canvas,
        paint: Paint,
        month: YearMonth,
        left: Float,
        top: Float,
        width: Float,
        height: Float,
        style: CalendarStyle,
        today: LocalDate,
        locale: Locale,
        weekDays: List<String>,
        textColor: Int,
        mutedColor: Int,
        onAccent: Int,
    ) {
        // Vertical units: title (1.4) + weekday header (1) + 6 week rows (1 each)
        val unit = height / (1.4f + 1f + MonthGrid.MAX_ROWS)
        val colW = width / MonthGrid.COLUMNS
        val cell = minOf(unit, colW)
        val isCurrentMonth = month.year == today.year && month.month == today.month
        val isPastMonth = month.isBefore(YearMonth.from(today))

        // Month name
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        paint.textSize = unit * 0.95f
        val name = monthName(month.month, locale)
        val nameWidth = paint.measureText(name)
        if (nameWidth > width) paint.textSize *= width / nameWidth
        paint.color = when {
            isCurrentMonth -> style.accentColor
            isPastMonth && style.dimPastDays -> mutedColor
            else -> textColor
        }
        drawCentered(canvas, paint, name, left + width / 2f, top + unit * 0.7f)

        // Weekday initials
        paint.typeface = Typeface.DEFAULT
        paint.textSize = cell * 0.55f
        paint.color = mutedColor
        val headerCenter = top + unit * 1.4f + unit / 2f
        weekDays.forEachIndexed { i, label ->
            drawCentered(canvas, paint, label, left + colW * (i + 0.5f), headerCenter)
        }

        // Days
        val daysTop = top + unit * 2.4f
        paint.textSize = cell * 0.6f
        for (day in 1..month.lengthOfMonth()) {
            val date = month.atDay(day)
            val (r, c) = MonthGrid.cellOf(date, style.weekStartsMonday)
            val cx = left + colW * (c + 0.5f)
            val cy = daysTop + unit * (r + 0.5f)

            if (date == today) {
                paint.color = style.accentColor
                canvas.drawCircle(cx, cy, cell * 0.5f, paint)
                paint.color = onAccent
                paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            } else {
                paint.color = if (style.dimPastDays && date.isBefore(today)) mutedColor else textColor
                paint.typeface = Typeface.DEFAULT
            }
            drawCentered(canvas, paint, day.toString(), cx, cy)
        }
    }

    private fun monthName(month: Month, locale: Locale): String =
        month.getDisplayName(TextStyle.FULL_STANDALONE, locale)
            .replaceFirstChar { if (it.isLowerCase()) it.titlecase(locale) else it.toString() }

    private fun drawCentered(canvas: Canvas, paint: Paint, text: String, cx: Float, cy: Float) {
        val fm = paint.fontMetrics
        canvas.drawText(text, cx, cy - (fm.ascent + fm.descent) / 2f, paint)
    }
}
