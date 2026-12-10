package com.calendyear.app

import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SeasonsTest {

    private val madrid = ZoneId.of("Europe/Madrid")

    /** Published times (UTC, rounded to the minute) of equinoxes and solstices. */
    private val published = mapOf(
        2024 to listOf("2024-03-20T03:06:00Z", "2024-06-20T20:51:00Z", "2024-09-22T12:44:00Z", "2024-12-21T09:20:00Z"),
        2025 to listOf("2025-03-20T09:01:00Z", "2025-06-21T02:42:00Z", "2025-09-22T18:19:00Z", "2025-12-21T15:03:00Z"),
        2026 to listOf("2026-03-20T14:46:00Z", "2026-06-21T08:24:00Z", "2026-09-23T00:05:00Z", "2026-12-21T20:50:00Z"),
    )

    @Test
    fun equinoxesAndSolsticesMatchPublishedTimes() {
        for ((year, times) in published) {
            Equinoxes.Event.entries.forEachIndexed { i, event ->
                val expected = Instant.parse(times[i])
                val actual = Equinoxes.instant(year, event)
                val diff = Duration.between(expected, actual).abs()
                assertTrue("$year $event: $actual vs $expected", diff <= Duration.ofMinutes(2))
            }
        }
    }

    @Test
    fun seasonStartDatesIn2026ForSpain() {
        val starts = SeasonCalendar(2026, madrid, southernHemisphere = false).starts
        assertEquals(
            listOf(
                SeasonStart(LocalDate.of(2026, 3, 20), Season.SPRING),
                SeasonStart(LocalDate.of(2026, 6, 21), Season.SUMMER),
                SeasonStart(LocalDate.of(2026, 9, 23), Season.AUTUMN),
                SeasonStart(LocalDate.of(2026, 12, 21), Season.WINTER),
            ),
            starts,
        )
    }

    @Test
    fun timeZoneCanMoveTheStartDate() {
        // The 2026 September equinox is at 00:05 UTC on the 23rd: still the 22nd in New York.
        val ny = SeasonCalendar(2026, ZoneId.of("America/New_York"), southernHemisphere = false)
        assertEquals(LocalDate.of(2026, 9, 22), ny.starts[2].date)
    }

    @Test
    fun seasonOfDates() {
        val north = SeasonCalendar(2026, madrid, southernHemisphere = false)
        assertEquals(Season.WINTER, north.seasonOf(LocalDate.of(2026, 1, 1)))
        assertEquals(Season.WINTER, north.seasonOf(LocalDate.of(2026, 3, 19)))
        assertEquals(Season.SPRING, north.seasonOf(LocalDate.of(2026, 3, 20)))
        assertEquals(Season.SPRING, north.seasonOf(LocalDate.of(2026, 6, 20)))
        assertEquals(Season.SUMMER, north.seasonOf(LocalDate.of(2026, 6, 21)))
        assertEquals(Season.AUTUMN, north.seasonOf(LocalDate.of(2026, 12, 10)))
        assertEquals(Season.WINTER, north.seasonOf(LocalDate.of(2026, 12, 21)))
    }

    @Test
    fun southernHemisphereIsReversed() {
        val south = SeasonCalendar(2026, madrid, southernHemisphere = true)
        assertEquals(Season.SUMMER, south.seasonOf(LocalDate.of(2026, 1, 1)))
        assertEquals(Season.AUTUMN, south.seasonOf(LocalDate.of(2026, 4, 1)))
        assertEquals(Season.SPRING, south.seasonOf(LocalDate.of(2026, 12, 10)))
    }
}
