package com.calendyear.app

import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import java.util.Locale

/** Languages the user can pick in the app; [SYSTEM] follows the phone. */
enum class AppLanguage(val tag: String?) {
    SYSTEM(null),
    SPANISH("es"),
    CATALAN("ca"),
    ENGLISH("en");

    /**
     * Locale used to draw the calendar: the chosen language, keeping the
     * system's region when it matches (e.g. es-MX), or the system locale.
     */
    fun locale(system: Locale = systemLocale()): Locale = when {
        tag == null -> system
        system.language == tag -> system
        else -> Locale.forLanguageTag(tag)
    }

    companion object {
        /** The phone's language, unaffected by the language chosen in the app. */
        fun systemLocale(): Locale = Resources.getSystem().configuration.locales[0]
    }

    /** Makes the app UI use this language (persisted by AppCompat). */
    fun applyToApp() {
        val locales = if (tag == null) LocaleListCompat.getEmptyLocaleList()
        else LocaleListCompat.forLanguageTags(tag)
        AppCompatDelegate.setApplicationLocales(locales)
    }

    /**
     * A context whose resources are in this language, for use outside
     * activities (e.g. the midnight wallpaper update in a receiver).
     */
    fun wrap(context: Context): Context {
        if (tag == null) return context
        val config = Configuration(context.resources.configuration)
        config.setLocale(locale())
        return context.createConfigurationContext(config)
    }
}
