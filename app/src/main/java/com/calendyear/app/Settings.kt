package com.calendyear.app

import android.content.Context
import androidx.core.content.edit

/** User preferences persisted in SharedPreferences. */
class Settings(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences("calendyear", Context.MODE_PRIVATE)

    var darkTheme: Boolean
        get() = prefs.getBoolean(KEY_DARK, true)
        set(value) = prefs.edit { putBoolean(KEY_DARK, value) }

    var accentColor: Int
        get() = prefs.getInt(KEY_ACCENT, CalendarStyle.DEFAULT_ACCENT)
        set(value) = prefs.edit { putInt(KEY_ACCENT, value) }

    var weekStartsMonday: Boolean
        get() = prefs.getBoolean(KEY_MONDAY, true)
        set(value) = prefs.edit { putBoolean(KEY_MONDAY, value) }

    var dimPastDays: Boolean
        get() = prefs.getBoolean(KEY_DIM_PAST, true)
        set(value) = prefs.edit { putBoolean(KEY_DIM_PAST, value) }

    /** Whether the lock screen wallpaper is refreshed automatically every day. */
    var autoUpdate: Boolean
        get() = prefs.getBoolean(KEY_AUTO, false)
        set(value) = prefs.edit { putBoolean(KEY_AUTO, value) }

    fun style() = CalendarStyle(
        darkTheme = darkTheme,
        accentColor = accentColor,
        weekStartsMonday = weekStartsMonday,
        dimPastDays = dimPastDays,
    )

    private companion object {
        const val KEY_DARK = "dark_theme"
        const val KEY_ACCENT = "accent_color"
        const val KEY_MONDAY = "week_starts_monday"
        const val KEY_DIM_PAST = "dim_past_days"
        const val KEY_AUTO = "auto_update"
    }
}
