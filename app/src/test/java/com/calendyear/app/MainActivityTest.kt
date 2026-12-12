package com.calendyear.app

import android.app.AlarmManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import android.widget.RadioButton
import android.widget.TextView
import androidx.appcompat.app.AppCompatDelegate
import androidx.test.core.app.ApplicationProvider
import java.io.File
import java.time.Duration
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import com.google.android.material.materialswitch.MaterialSwitch
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "es-rES-w411dp-h1900dp")
class MainActivityTest {

    @Test
    fun autoUpdateIsOnByDefaultAndSchedulesTheNightlyAlarm() {
        val activity = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        assertTrue(Settings(activity).autoUpdate)
        assertTrue(activity.findViewById<MaterialSwitch>(R.id.switch_auto).isChecked)
        val alarms = shadowOf(activity.getSystemService(AlarmManager::class.java))
        assertNotNull(alarms.nextScheduledAlarm)

        activity.findViewById<MaterialSwitch>(R.id.switch_auto).performClick()
        assertFalse(Settings(activity).autoUpdate)
        assertNull(alarms.nextScheduledAlarm)
    }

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

    @Test
    fun choosingALanguageSavesAndAppliesIt() {
        val activity = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        assertTrue(activity.findViewById<RadioButton>(R.id.language_system).isChecked)

        activity.findViewById<RadioButton>(R.id.language_en).performClick()
        shadowOf(Looper.getMainLooper()).idle()

        assertEquals(AppLanguage.ENGLISH, Settings(activity).language)
        assertEquals("en", AppCompatDelegate.getApplicationLocales().toLanguageTags())

        // Back to the system language clears the app-specific language.
        val recreated = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        assertTrue(recreated.findViewById<RadioButton>(R.id.language_en).isChecked)
        recreated.findViewById<RadioButton>(R.id.language_system).performClick()
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals(AppLanguage.SYSTEM, Settings(activity).language)
        assertTrue(AppCompatDelegate.getApplicationLocales().isEmpty)
    }

    @Test
    @Config(qualifiers = "en-rGB-w411dp-h1900dp")
    fun settingsScreenInEnglish() {
        Settings(ApplicationProvider.getApplicationContext()).language = AppLanguage.ENGLISH
        val activity = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        activity.findViewById<RadioButton>(R.id.season_cards).performClick()
        Thread.sleep(1500)
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(2))
        assertEquals("Language", activity.getString(R.string.section_language))
        assertTrue(activity.findViewById<RadioButton>(R.id.language_en).isChecked)
        saveScreenshot(activity.window.decorView.rootView, "settings-screen-en")
    }

    @Test
    fun settingsScreenInSpanish() {
        val activity = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        activity.findViewById<RadioButton>(R.id.season_cards).performClick()
        Thread.sleep(1500)
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(2))
        assertEquals("Idioma", activity.getString(R.string.section_language))
        assertTrue(activity.findViewById<RadioButton>(R.id.language_system).isChecked)
        assertEquals(
            "Versión ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
            activity.findViewById<TextView>(R.id.version).text.toString(),
        )
        saveScreenshot(activity.window.decorView.rootView, "settings-screen-es")
    }

    private fun saveScreenshot(view: View, name: String) {
        view.jumpDrawablesToCurrentState()
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
        val dir = File("build/calendar-previews").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
