package com.calendyear.app

import android.content.Context

/** Localised name of a season, from the app's string resources. */
fun Season.label(context: Context): String = context.getString(
    when (this) {
        Season.SPRING -> R.string.season_spring
        Season.SUMMER -> R.string.season_summer
        Season.AUTUMN -> R.string.season_autumn
        Season.WINTER -> R.string.season_winter
    }
)
