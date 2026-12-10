package com.calendyear.app

import androidx.test.core.app.ApplicationProvider
import android.content.Context
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "es-rES")
class AppLanguageTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun localeForDrawing() {
        val mexico = Locale.forLanguageTag("es-MX")
        assertEquals(mexico, AppLanguage.SYSTEM.locale(mexico))
        // Same language as the phone: keep the phone's region.
        assertEquals(mexico, AppLanguage.SPANISH.locale(mexico))
        assertEquals("ca", AppLanguage.CATALAN.locale(mexico).language)
        assertEquals("en", AppLanguage.ENGLISH.locale(mexico).language)
    }

    @Test
    fun wrappedContextUsesChosenLanguage() {
        assertEquals("Invierno", AppLanguage.SYSTEM.wrap(context).getString(R.string.season_winter))
        assertEquals("Invierno", AppLanguage.SPANISH.wrap(context).getString(R.string.season_winter))
        assertEquals("Hivern", AppLanguage.CATALAN.wrap(context).getString(R.string.season_winter))
        assertEquals("Winter", AppLanguage.ENGLISH.wrap(context).getString(R.string.season_winter))
        assertEquals("Lock screen", AppLanguage.ENGLISH.wrap(context).getString(R.string.section_lock_screen))
    }

    @Test
    fun languageIsSaved() {
        val settings = Settings(context)
        assertEquals(AppLanguage.SYSTEM, settings.language)
        settings.language = AppLanguage.CATALAN
        assertEquals(AppLanguage.CATALAN, Settings(context).language)
    }
}
