package com.calendyear.app

import android.graphics.Bitmap
import android.graphics.Color
import androidx.core.graphics.ColorUtils
import java.io.File
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.abs

/**
 * Renders the calendar with real Android graphics (Robolectric native mode)
 * and writes PNG previews to app/build/calendar-previews/.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class YearCalendarRendererTest {

    private val width = 1080
    private val height = 2400
    private val today = LocalDate.of(2026, 12, 10)
    private val spanish = Locale.forLanguageTag("es-ES")

    @Test
    fun todayIsHighlightedWithAccentColour() {
        val style = CalendarStyle(darkTheme = true, accentColor = CalendarStyle.DEFAULT_ACCENT)
        val bitmap = render(style, "dark")

        // The background is untouched in the free area reserved for the clock.
        assertEquals(0xFF101418.toInt(), bitmap.getPixel(width / 2, height / 10))
        // Some pixel in the image carries the accent colour (the today circle / month name).
        assertNotEquals(-1, findColour(bitmap, CalendarStyle.DEFAULT_ACCENT))
    }

    @Test
    fun lightThemeUsesLightBackground() {
        val bitmap = render(CalendarStyle(darkTheme = false, accentColor = 0xFF1E88E5.toInt()), "light")
        assertEquals(0xFFF6F5F0.toInt(), bitmap.getPixel(width / 2, height / 10))
    }

    @Test
    fun sundayStartWithoutDimming() {
        render(CalendarStyle(weekStartsMonday = false, dimPastDays = false, accentColor = 0xFF43A047.toInt()), "sunday")
    }

    @Test
    fun seasonDayTilesShowAllFourSeasons() {
        val bitmap = render(CalendarStyle(seasonDisplay = SeasonDisplay.DAY_TILES), "seasons-tiles")
        assertAllSeasonTints(bitmap)
    }

    @Test
    fun seasonMonthCardsShowAllFourSeasons() {
        val bitmap = render(CalendarStyle(seasonDisplay = SeasonDisplay.MONTH_CARDS), "seasons-cards")
        assertAllSeasonTints(bitmap)
    }

    @Test
    fun seasonCardsInCatalanLightAndSouthernHemisphere() {
        render(
            CalendarStyle(darkTheme = false, seasonDisplay = SeasonDisplay.MONTH_CARDS, southernHemisphere = true),
            "seasons-cards-light-south",
            catalan,
            catalanSeasons,
        )
        render(
            CalendarStyle(seasonDisplay = SeasonDisplay.MONTH_CARDS),
            "seasons-cards-catalan",
            catalan,
            catalanSeasons,
        )
    }

    @Test
    fun seasonCardsInEnglish() {
        render(
            CalendarStyle(seasonDisplay = SeasonDisplay.MONTH_CARDS),
            "seasons-cards-english",
            Locale.UK,
            mapOf(
                Season.SPRING to "Spring",
                Season.SUMMER to "Summer",
                Season.AUTUMN to "Autumn",
                Season.WINTER to "Winter",
            ),
        )
    }

    /** Each season's tint over the dark background must appear somewhere. */
    private fun assertAllSeasonTints(bitmap: Bitmap) {
        val pixels = IntArray(bitmap.width * bitmap.height)
        bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
        val background = 0xFF101418.toInt()
        for (season in Season.entries) {
            val expected = ColorUtils.compositeColors(
                ColorUtils.setAlphaComponent(season.color, 44), background,
            )
            val found = pixels.any { close(it, expected) }
            assertTrue("No ${season.name} tint found", found)
        }
    }

    private fun close(a: Int, b: Int) =
        abs(Color.red(a) - Color.red(b)) <= 3 &&
            abs(Color.green(a) - Color.green(b)) <= 3 &&
            abs(Color.blue(a) - Color.blue(b)) <= 3

    private val catalan = Locale.forLanguageTag("ca-ES")
    private val catalanSeasons = mapOf(
        Season.SPRING to "Primavera",
        Season.SUMMER to "Estiu",
        Season.AUTUMN to "Tardor",
        Season.WINTER to "Hivern",
    )

    private fun render(
        style: CalendarStyle,
        name: String,
        locale: Locale = spanish,
        seasonNames: Map<Season, String> = emptyMap(),
    ): Bitmap {
        val bitmap = YearCalendarRenderer.render(
            width, height, style, today, locale, ZoneId.of("Europe/Madrid"),
            seasonLabel = { seasonNames[it] ?: it.fallbackLabel },
        )
        val dir = File("build/calendar-previews").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
        return bitmap
    }

    /** Index of the first pixel with exactly [colour], or -1. */
    private fun findColour(bitmap: Bitmap, colour: Int): Int {
        val pixels = IntArray(bitmap.width * bitmap.height)
        bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
        return pixels.indexOfFirst { it == colour }
    }
}
