package com.calendyear.app

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import androidx.core.graphics.ColorUtils
import java.time.LocalDate
import java.time.Month
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.TextStyle
import java.util.Locale

/**
 * Draws a whole year (12 months in a 3 x 4 grid) highlighting [today].
 *
 * The top and bottom of the image are left free so the lock screen clock
 * and shortcuts don't cover the calendar. Seasons can optionally be shown
 * as tinted day tiles or tinted month cards that follow the real dates of
 * equinoxes and solstices.
 */
object YearCalendarRenderer {

    /** Fraction of the height kept free at the top for the lock screen clock. */
    private const val TOP_FREE = 0.30f

    /** Fraction of the height kept free at the bottom for lock screen shortcuts. */
    private const val BOTTOM_FREE = 0.10f

    private const val GRID_COLS = 3
    private const val GRID_ROWS = 4

    /** Opacity of the season tint over the background (0–255). */
    private const val TINT_ALPHA_DARK = 44
    private const val TINT_ALPHA_LIGHT = 70

    private val BOLD: Typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)

    fun render(
        width: Int,
        height: Int,
        style: CalendarStyle,
        today: LocalDate = LocalDate.now(),
        locale: Locale = Locale.getDefault(),
        zone: ZoneId = ZoneId.systemDefault(),
        seasonLabel: (Season) -> String = { it.fallbackLabel },
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        draw(Canvas(bitmap), width, height, style, today, locale, zone, seasonLabel)
        return bitmap
    }

    fun draw(
        canvas: Canvas,
        width: Int,
        height: Int,
        style: CalendarStyle,
        today: LocalDate,
        locale: Locale,
        zone: ZoneId = ZoneId.systemDefault(),
        seasonLabel: (Season) -> String = { it.fallbackLabel },
    ) {
        val frame = Frame(style, today, locale, zone)
        canvas.drawColor(frame.background)

        val w = width.toFloat()
        val h = height.toFloat()
        val sidePad = w * 0.06f
        var top = h * TOP_FREE
        var bottom = h * (1f - BOTTOM_FREE)
        val paint = frame.paint

        // Year title
        paint.typeface = BOLD
        paint.textSize = w * 0.07f
        paint.color = frame.textColor
        val titleBaseline = top - paint.fontMetrics.ascent
        canvas.drawText(today.year.toString(), w / 2f, titleBaseline, paint)
        top = titleBaseline + paint.fontMetrics.descent + h * 0.015f

        // Season legend at the bottom
        if (frame.seasons != null) {
            val legendH = w * 0.06f
            drawLegend(canvas, frame, sidePad, bottom - legendH, w - 2 * sidePad, legendH, seasonLabel)
            bottom -= legendH + h * 0.01f
        }

        // Month grid
        val gridW = w - 2 * sidePad
        val gridH = bottom - top
        val hGap = w * 0.04f
        val vGap = gridH * 0.025f
        val monthW = (gridW - (GRID_COLS - 1) * hGap) / GRID_COLS
        val monthH = (gridH - (GRID_ROWS - 1) * vGap) / GRID_ROWS

        for (m in 1..12) {
            val col = (m - 1) % GRID_COLS
            val row = (m - 1) / GRID_COLS
            val box = MonthBox(
                left = sidePad + col * (monthW + hGap),
                top = top + row * (monthH + vGap),
                width = monthW,
                height = monthH,
                padX = hGap * 0.35f,
                padY = vGap * 0.25f,
            )
            drawMonth(canvas, frame, YearMonth.of(today.year, m), box)
        }
    }

    /** Everything that stays the same while drawing one image. */
    private class Frame(
        val style: CalendarStyle,
        val today: LocalDate,
        val locale: Locale,
        zone: ZoneId,
    ) {
        val background = if (style.darkTheme) 0xFF101418.toInt() else 0xFFF6F5F0.toInt()
        val textColor = if (style.darkTheme) 0xFFE8EAED.toInt() else 0xFF202124.toInt()
        val mutedColor = ColorUtils.setAlphaComponent(textColor, 90)
        val onAccent = if (ColorUtils.calculateLuminance(style.accentColor) > 0.5) Color.BLACK else Color.WHITE
        val tintAlpha = if (style.darkTheme) TINT_ALPHA_DARK else TINT_ALPHA_LIGHT
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER }
        val weekDays = MonthGrid.weekDays(style.weekStartsMonday)
            .map { it.getDisplayName(TextStyle.NARROW, locale) }
        val seasons: SeasonCalendar? =
            if (style.seasonDisplay == SeasonDisplay.NONE) null
            else SeasonCalendar(today.year, zone, style.southernHemisphere)

        fun tint(season: Season) = ColorUtils.setAlphaComponent(season.color, tintAlpha)
    }

    /** Area of one month; [padX]/[padY] is the extra margin of its card. */
    private class MonthBox(
        val left: Float,
        val top: Float,
        val width: Float,
        val height: Float,
        val padX: Float,
        val padY: Float,
    ) {
        // Vertical units: title (1.4) + weekday header (1) + 6 week rows (1 each)
        val unit = height / (1.4f + 1f + MonthGrid.MAX_ROWS)
        val colW = width / MonthGrid.COLUMNS
        val cell = minOf(unit, colW)
        val daysTop = top + unit * 2.4f
        val card = RectF(left - padX, top - padY, left + width + padX, top + height)

        fun cellLeft(col: Int) = left + colW * col
        fun rowTop(row: Int) = daysTop + unit * row
        fun cellCenterX(col: Int) = left + colW * (col + 0.5f)
        fun cellCenterY(row: Int) = daysTop + unit * (row + 0.5f)
    }

    private fun drawMonth(canvas: Canvas, frame: Frame, month: YearMonth, box: MonthBox) {
        val style = frame.style
        val today = frame.today
        val paint = frame.paint

        when (style.seasonDisplay) {
            SeasonDisplay.MONTH_CARDS -> drawSeasonCard(canvas, frame, month, box)
            SeasonDisplay.DAY_TILES -> drawSeasonTiles(canvas, frame, month, box)
            SeasonDisplay.NONE -> Unit
        }

        val isCurrentMonth = month == YearMonth.from(today)
        val isPastMonth = month.isBefore(YearMonth.from(today))

        // Month name
        paint.typeface = BOLD
        paint.textSize = box.unit * 0.95f
        val name = monthName(month.month, frame.locale)
        val nameWidth = paint.measureText(name)
        if (nameWidth > box.width) paint.textSize *= box.width / nameWidth
        paint.color = when {
            isCurrentMonth -> style.accentColor
            isPastMonth && style.dimPastDays -> frame.mutedColor
            else -> frame.textColor
        }
        drawCentered(canvas, paint, name, box.left + box.width / 2f, box.top + box.unit * 0.7f)

        // Weekday initials
        paint.typeface = Typeface.DEFAULT
        paint.textSize = box.cell * 0.55f
        paint.color = frame.mutedColor
        val headerCenter = box.top + box.unit * 1.9f
        frame.weekDays.forEachIndexed { i, label ->
            drawCentered(canvas, paint, label, box.cellCenterX(i), headerCenter)
        }

        // Days
        paint.textSize = box.cell * 0.6f
        for (day in 1..month.lengthOfMonth()) {
            val date = month.atDay(day)
            val (r, c) = MonthGrid.cellOf(date, style.weekStartsMonday)
            val cx = box.cellCenterX(c)
            val cy = box.cellCenterY(r)

            if (date == today) {
                paint.color = style.accentColor
                canvas.drawCircle(cx, cy, box.cell * 0.5f, paint)
                paint.color = frame.onAccent
                paint.typeface = BOLD
            } else {
                paint.color = if (style.dimPastDays && date.isBefore(today)) frame.mutedColor else frame.textColor
                paint.typeface = Typeface.DEFAULT
            }
            drawCentered(canvas, paint, day.toString(), cx, cy)
        }
    }

    /** One rounded tile per day, tinted with that day's season. */
    private fun drawSeasonTiles(canvas: Canvas, frame: Frame, month: YearMonth, box: MonthBox) {
        val seasons = frame.seasons ?: return
        val paint = frame.paint
        val inset = box.cell * 0.08f
        val radius = box.cell * 0.22f
        val rect = RectF()
        for (day in 1..month.lengthOfMonth()) {
            val date = month.atDay(day)
            val (r, c) = MonthGrid.cellOf(date, frame.style.weekStartsMonday)
            rect.set(
                box.cellLeft(c) + inset,
                box.rowTop(r) + inset,
                box.cellLeft(c) + box.colW - inset,
                box.rowTop(r) + box.unit - inset,
            )
            paint.color = frame.tint(seasons.seasonOf(date))
            canvas.drawRoundRect(rect, radius, radius, paint)
        }
    }

    /**
     * A rounded card behind the month, tinted with the season of day 1.
     * If a season begins later in the month, the card is split in a
     * staircase that follows the weeks from that day on.
     */
    private fun drawSeasonCard(canvas: Canvas, frame: Frame, month: YearMonth, box: MonthBox) {
        val seasons = frame.seasons ?: return
        val paint = frame.paint
        val card = box.card
        val radius = box.cell * 0.45f
        val firstSeason = seasons.seasonOf(month.atDay(1))
        val change = seasons.starts.firstOrNull {
            YearMonth.from(it.date) == month && it.date.dayOfMonth > 1
        }

        canvas.save()
        val cardPath = Path().apply { addRoundRect(card, radius, radius, Path.Direction.CW) }
        canvas.clipPath(cardPath)

        if (change == null) {
            paint.color = frame.tint(firstSeason)
            canvas.drawRect(card, paint)
        } else {
            val weekStartsMonday = frame.style.weekStartsMonday
            val (startRow, startCol) = MonthGrid.cellOf(change.date, weekStartsMonday)
            val (lastRow, _) = MonthGrid.cellOf(month.atEndOfMonth(), weekStartsMonday)
            val newRegion = Path()
            for (row in startRow..lastRow) {
                val x0 = if (row == startRow && startCol > 0) box.cellLeft(startCol) else card.left
                val y1 = if (row == lastRow) card.bottom else box.rowTop(row + 1)
                newRegion.addRect(x0, box.rowTop(row), card.right, y1, Path.Direction.CW)
            }

            canvas.save()
            canvas.clipOutPath(newRegion)
            paint.color = frame.tint(firstSeason)
            canvas.drawRect(card, paint)
            canvas.restore()

            paint.color = frame.tint(change.season)
            canvas.drawPath(newRegion, paint)
        }
        canvas.restore()
    }

    /** Coloured dot + "Season d MMM" for each season that begins this year. */
    private fun drawLegend(
        canvas: Canvas,
        frame: Frame,
        left: Float,
        top: Float,
        width: Float,
        height: Float,
        seasonLabel: (Season) -> String,
    ) {
        val seasons = frame.seasons ?: return
        val paint = frame.paint
        val items = seasons.starts.map { start ->
            val monthShort = start.date.month
                .getDisplayName(TextStyle.SHORT_STANDALONE, frame.locale)
                .trimEnd('.')
            start.season to "${seasonLabel(start.season)} ${start.date.dayOfMonth} $monthShort"
        }
        val slot = width / items.size
        val cy = top + height / 2f
        paint.typeface = Typeface.DEFAULT
        paint.textAlign = Paint.Align.LEFT

        // One text size for all items: the largest at which every item fits its slot.
        paint.textSize = height * 0.42f
        val scale = items.minOf { (_, text) ->
            val available = slot * 0.95f - paint.textSize * 1.1f // dot + gap
            minOf(1f, available / paint.measureText(text))
        }
        paint.textSize *= scale
        val dot = paint.textSize * 0.7f
        val gap = paint.textSize * 0.4f

        items.forEachIndexed { i, (season, text) ->
            val total = dot + gap + paint.measureText(text)
            val x0 = left + slot * (i + 0.5f) - total / 2f
            paint.color = season.color
            canvas.drawCircle(x0 + dot / 2f, cy, dot / 2f, paint)
            val fm = paint.fontMetrics
            canvas.drawText(text, x0 + dot + gap, cy - (fm.ascent + fm.descent) / 2f, paint)
        }
        paint.textAlign = Paint.Align.CENTER
    }

    private fun monthName(month: Month, locale: Locale): String =
        month.getDisplayName(TextStyle.FULL_STANDALONE, locale)
            .replaceFirstChar { if (it.isLowerCase()) it.titlecase(locale) else it.toString() }

    private fun drawCentered(canvas: Canvas, paint: Paint, text: String, cx: Float, cy: Float) {
        val fm = paint.fontMetrics
        canvas.drawText(text, cx, cy - (fm.ascent + fm.descent) / 2f, paint)
    }
}
