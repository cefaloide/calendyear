package com.calendyear.app

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.cos

/** The four astronomical seasons, with the colour used to tint them. */
enum class Season(val color: Int, val fallbackLabel: String) {
    SPRING(0xFF81C784.toInt(), "Primavera"),
    SUMMER(0xFFFFD54F.toInt(), "Verano"),
    AUTUMN(0xFFFF8A65.toInt(), "Otoño"),
    WINTER(0xFF64B5F6.toInt(), "Invierno");

    /** The season at the same time of year in the other hemisphere. */
    fun opposite(): Season = when (this) {
        SPRING -> AUTUMN
        SUMMER -> WINTER
        AUTUMN -> SPRING
        WINTER -> SUMMER
    }
}

/** How the seasons are shown in the calendar. */
enum class SeasonDisplay {
    /** No season colours. */
    NONE,

    /** Each day gets a small tile tinted with its season. */
    DAY_TILES,

    /** Each month gets a tinted card, split where a season begins. */
    MONTH_CARDS,
}

/** A season and the local date on which it begins. */
data class SeasonStart(val date: LocalDate, val season: Season)

/**
 * Equinoxes and solstices, computed with the algorithm from Jean Meeus,
 * "Astronomical Algorithms", chapter 27 (accurate to about a minute for
 * years 1000–3000).
 */
object Equinoxes {

    enum class Event { MARCH_EQUINOX, JUNE_SOLSTICE, SEPTEMBER_EQUINOX, DECEMBER_SOLSTICE }

    /** Moment (UTC) of [event] in [year]. */
    fun instant(year: Int, event: Event): Instant {
        val y = (year - 2000) / 1000.0
        val jde0 = when (event) {
            Event.MARCH_EQUINOX ->
                2451623.80984 + 365242.37404 * y + 0.05169 * y * y - 0.00411 * y * y * y - 0.00057 * y * y * y * y
            Event.JUNE_SOLSTICE ->
                2451716.56767 + 365241.62603 * y + 0.00325 * y * y + 0.00888 * y * y * y - 0.00030 * y * y * y * y
            Event.SEPTEMBER_EQUINOX ->
                2451810.21715 + 365242.01767 * y - 0.11575 * y * y + 0.00337 * y * y * y + 0.00078 * y * y * y * y
            Event.DECEMBER_SOLSTICE ->
                2451900.05952 + 365242.74049 * y - 0.06223 * y * y - 0.00823 * y * y * y + 0.00032 * y * y * y * y
        }
        val t = (jde0 - 2451545.0) / 36525.0
        val w = Math.toRadians(35999.373 * t - 2.47)
        val deltaLambda = 1 + 0.0334 * cos(w) + 0.0007 * cos(2 * w)
        var s = 0.0
        for (i in A.indices) {
            s += A[i] * cos(Math.toRadians(B[i] + C[i] * t))
        }
        val jde = jde0 + 0.00001 * s / deltaLambda // Terrestrial Time
        val utcDays = jde - deltaTSeconds(year) / 86400.0
        val millis = (utcDays - 2440587.5) * 86_400_000.0
        return Instant.ofEpochMilli(Math.round(millis))
    }

    /** Approximate TT − UTC in seconds (NASA polynomial for 2005–2050, clamped outside). */
    private fun deltaTSeconds(year: Int): Double {
        val t = (year.coerceIn(2005, 2050) - 2000).toDouble()
        return 62.92 + 0.32217 * t + 0.005589 * t * t
    }

    private val A = intArrayOf(
        485, 203, 199, 182, 156, 136, 77, 74, 70, 58, 52, 50,
        45, 44, 29, 18, 17, 16, 14, 12, 12, 12, 9, 8,
    )
    private val B = doubleArrayOf(
        324.96, 337.23, 342.08, 27.85, 73.14, 171.52, 222.54, 296.72, 243.58, 119.81, 297.17, 21.02,
        247.54, 325.15, 60.93, 155.12, 288.79, 198.04, 199.76, 95.39, 287.11, 320.81, 227.73, 15.45,
    )
    private val C = doubleArrayOf(
        1934.136, 32964.467, 20.186, 445267.112, 45036.886, 22518.443, 65928.934, 3034.906,
        9037.513, 33718.147, 150.678, 2281.226, 29929.562, 31555.956, 4443.417, 67555.328,
        4562.452, 62894.029, 31436.921, 14577.848, 31931.756, 34777.259, 1222.114, 16859.074,
    )
}

/** Season of every day of [year], seen from [zone] in the chosen hemisphere. */
class SeasonCalendar(
    val year: Int,
    zone: ZoneId,
    private val southernHemisphere: Boolean,
) {
    /** The four seasons that begin during [year], in date order. */
    val starts: List<SeasonStart> = listOf(
        Equinoxes.Event.MARCH_EQUINOX to Season.SPRING,
        Equinoxes.Event.JUNE_SOLSTICE to Season.SUMMER,
        Equinoxes.Event.SEPTEMBER_EQUINOX to Season.AUTUMN,
        Equinoxes.Event.DECEMBER_SOLSTICE to Season.WINTER,
    ).map { (event, northern) ->
        val date = Equinoxes.instant(year, event).atZone(zone).toLocalDate()
        SeasonStart(date, adjust(northern))
    }

    /** Season of [date]; dates outside [year] are not supported. */
    fun seasonOf(date: LocalDate): Season {
        require(date.year == year) { "$date is not in $year" }
        return starts.lastOrNull { !date.isBefore(it.date) }?.season ?: adjust(Season.WINTER)
    }

    private fun adjust(season: Season) = if (southernHemisphere) season.opposite() else season
}
