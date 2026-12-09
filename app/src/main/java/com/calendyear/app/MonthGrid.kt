package com.calendyear.app

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

/**
 * Pure layout logic for a month: where each day falls in a 7-column grid.
 * Kept free of Android classes so it can be unit-tested on the JVM.
 */
object MonthGrid {

    const val COLUMNS = 7
    const val MAX_ROWS = 6

    /** Days of the week in display order. */
    fun weekDays(weekStartsMonday: Boolean): List<DayOfWeek> {
        val first = if (weekStartsMonday) DayOfWeek.MONDAY else DayOfWeek.SUNDAY
        return (0L until 7L).map { first.plus(it) }
    }

    /** Number of empty cells before day 1 of the month. */
    fun leadingBlanks(month: YearMonth, weekStartsMonday: Boolean): Int {
        val dow = month.atDay(1).dayOfWeek.value // 1 = Monday ... 7 = Sunday
        return if (weekStartsMonday) dow - 1 else dow % 7
    }

    /** Returns (row, column) of [date] inside its month grid. */
    fun cellOf(date: LocalDate, weekStartsMonday: Boolean): Pair<Int, Int> {
        val index = leadingBlanks(YearMonth.from(date), weekStartsMonday) + date.dayOfMonth - 1
        return index / COLUMNS to index % COLUMNS
    }
}
