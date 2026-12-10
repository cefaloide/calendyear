package com.calendyear.app

import android.app.WallpaperManager
import android.content.Context
import android.hardware.display.DisplayManager
import android.util.DisplayMetrics
import android.view.Display
import java.time.LocalDate

/** Renders the calendar at screen resolution and sets it as lock screen wallpaper. */
object LockScreenWallpaper {

    sealed interface Result {
        data object Success : Result
        data object NotAllowed : Result
        data class Failed(val error: Throwable) : Result
    }

    /** Must be called off the main thread: rendering and setting the wallpaper are slow. */
    fun apply(context: Context, today: LocalDate = LocalDate.now()): Result {
        val wallpaperManager = WallpaperManager.getInstance(context)
        if (!wallpaperManager.isWallpaperSupported || !wallpaperManager.isSetWallpaperAllowed) {
            return Result.NotAllowed
        }
        return try {
            val (width, height) = screenSize(context)
            val settings = Settings(context)
            val language = settings.language
            val localized = language.wrap(context)
            val bitmap = YearCalendarRenderer.render(
                width, height, settings.style(), today,
                locale = language.locale(),
                seasonLabel = { it.label(localized) },
            )
            wallpaperManager.setBitmap(bitmap, null, true, WallpaperManager.FLAG_LOCK)
            bitmap.recycle()
            Result.Success
        } catch (e: Exception) {
            Result.Failed(e)
        }
    }

    /** Physical screen size in portrait orientation (width < height). */
    fun screenSize(context: Context): Pair<Int, Int> {
        val display = context.getSystemService(DisplayManager::class.java)
            .getDisplay(Display.DEFAULT_DISPLAY)
        val metrics = DisplayMetrics()
        @Suppress("DEPRECATION")
        display.getRealMetrics(metrics)
        val w = minOf(metrics.widthPixels, metrics.heightPixels)
        val h = maxOf(metrics.widthPixels, metrics.heightPixels)
        return w to h
    }
}
