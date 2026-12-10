package com.calendyear.app

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import android.widget.RadioButton
import java.io.File
import java.time.Duration
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "es-rES-w411dp-h1600dp")
class MainActivityTest {

    @Test
    fun seasonOptionsAreSavedAndEnableHemisphereSwitch() {
        val activity = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        val southern = activity.findViewById<View>(R.id.switch_southern)

        // Default: no seasons, hemisphere switch disabled.
        assertTrue(activity.findViewById<RadioButton>(R.id.season_none).isChecked)
        assertFalse(southern.isEnabled)

        activity.findViewById<RadioButton>(R.id.season_cards).performClick()
        assertEquals(SeasonDisplay.MONTH_CARDS, Settings(activity).seasonDisplay)
        assertTrue(southern.isEnabled)

        southern.performClick()
        assertTrue(Settings(activity).southernHemisphere)

        activity.findViewById<RadioButton>(R.id.season_tiles).performClick()
        assertEquals(SeasonDisplay.DAY_TILES, Settings(activity).style().seasonDisplay)

        // Let the background preview render and the toggle animations finish.
        Thread.sleep(1500)
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(2))
        assertTrue(activity.findViewById<RadioButton>(R.id.season_tiles).isChecked)
        assertFalse(activity.findViewById<RadioButton>(R.id.season_none).isChecked)
        assertFalse(activity.findViewById<RadioButton>(R.id.season_cards).isChecked)
        saveScreenshot(activity.window.decorView.rootView, "settings-screen")
    }

    private fun saveScreenshot(view: View, name: String) {
        view.jumpDrawablesToCurrentState()
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
        val dir = File("build/calendar-previews").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
