package com.calendyear.app

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Test

class MonthGridTest {

    @Test
    fun weekDaysStartOnChosenDay() {
        assertEquals(DayOfWeek.MONDAY, MonthGrid.weekDays(true).first())
        assertEquals(DayOfWeek.SUNDAY, MonthGrid.weekDays(false).first())
        assertEquals(7, MonthGrid.weekDays(true).size)
    }

    @Test
    fun leadingBlanks() {
        // 1 December 2026 is a Tuesday.
        val dec = YearMonth.of(2026, 12)
        assertEquals(1, MonthGrid.leadingBlanks(dec, weekStartsMonday = true))
        assertEquals(2, MonthGrid.leadingBlanks(dec, weekStartsMonday = false))

        // 1 March 2026 is a Sunday.
        val mar = YearMonth.of(2026, 3)
        assertEquals(6, MonthGrid.leadingBlanks(mar, weekStartsMonday = true))
        assertEquals(0, MonthGrid.leadingBlanks(mar, weekStartsMonday = false))
    }

    @Test
    fun cellOfDate() {
        // 9 December 2026 is a Wednesday: second week, third column when weeks start on Monday.
        assertEquals(1 to 2, MonthGrid.cellOf(LocalDate.of(2026, 12, 9), weekStartsMonday = true))
        assertEquals(1 to 3, MonthGrid.cellOf(LocalDate.of(2026, 12, 9), weekStartsMonday = false))
    }

    @Test
    fun everyMonthFitsInSixRows() {
        for (year in 2020..2040) for (m in 1..12) for (monday in listOf(true, false)) {
            val month = YearMonth.of(year, m)
            val (row, _) = MonthGrid.cellOf(month.atEndOfMonth(), monday)
            assert(row < MonthGrid.MAX_ROWS)
        }
    }
}
