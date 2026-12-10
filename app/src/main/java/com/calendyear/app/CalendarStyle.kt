package com.calendyear.app

/** Visual options for the rendered calendar. */
data class CalendarStyle(
    val darkTheme: Boolean = true,
    val accentColor: Int = DEFAULT_ACCENT,
    val weekStartsMonday: Boolean = true,
    val dimPastDays: Boolean = true,
    val seasonDisplay: SeasonDisplay = SeasonDisplay.NONE,
    val southernHemisphere: Boolean = false,
) {
    companion object {
        const val DEFAULT_ACCENT = 0xFFE53935.toInt()

        /** Accent colours offered in the settings screen. */
        val ACCENTS = intArrayOf(
            0xFFE53935.toInt(), // red
            0xFFFB8C00.toInt(), // orange
            0xFFFDD835.toInt(), // yellow
            0xFF43A047.toInt(), // green
            0xFF1E88E5.toInt(), // blue
            0xFF8E24AA.toInt(), // purple
        )
    }
}
