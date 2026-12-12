package com.calendyear.app

import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.RadioGroup
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.materialswitch.MaterialSwitch
import java.util.concurrent.Executors

class MainActivity : AppCompatActivity() {

    private lateinit var settings: Settings
    private lateinit var preview: ImageView
    private lateinit var colorRow: LinearLayout

    private val executor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        settings = Settings(this)

        preview = findViewById(R.id.preview)
        colorRow = findViewById(R.id.color_row)

        bindSwitch(R.id.switch_dark, settings.darkTheme) { settings.darkTheme = it }
        bindSwitch(R.id.switch_monday, settings.weekStartsMonday) { settings.weekStartsMonday = it }
        bindSwitch(R.id.switch_dim_past, settings.dimPastDays) { settings.dimPastDays = it }
        bindSwitch(R.id.switch_southern, settings.southernHemisphere) { settings.southernHemisphere = it }
        bindSeasonOptions()
        bindLanguageOptions()

        findViewById<MaterialSwitch>(R.id.switch_auto).apply {
            isChecked = settings.autoUpdate
            setOnCheckedChangeListener { _, checked ->
                settings.autoUpdate = checked
                if (checked) {
                    DailyScheduler.scheduleNext(this@MainActivity)
                    applyWallpaper()
                } else {
                    DailyScheduler.cancel(this@MainActivity)
                }
            }
        }
        // Auto update is on by default: make sure the nightly alarm exists even
        // if the switch was never touched. Rescheduling replaces the same alarm.
        if (settings.autoUpdate) DailyScheduler.scheduleNext(this)

        findViewById<Button>(R.id.button_apply).setOnClickListener { applyWallpaper() }

        findViewById<TextView>(R.id.version).text =
            getString(R.string.version, BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE)

        buildColorRow()
        refreshPreview()
    }

    override fun onDestroy() {
        executor.shutdown()
        super.onDestroy()
    }

    private fun bindSwitch(id: Int, initial: Boolean, onChange: (Boolean) -> Unit) {
        findViewById<MaterialSwitch>(id).apply {
            isChecked = initial
            setOnCheckedChangeListener { _, checked ->
                onChange(checked)
                onStyleChanged()
            }
        }
    }

    private fun bindSeasonOptions() {
        val group = findViewById<RadioGroup>(R.id.season_group)
        val southern = findViewById<View>(R.id.switch_southern)
        val ids = mapOf(
            SeasonDisplay.NONE to R.id.season_none,
            SeasonDisplay.DAY_TILES to R.id.season_tiles,
            SeasonDisplay.MONTH_CARDS to R.id.season_cards,
        )
        group.check(ids.getValue(settings.seasonDisplay))
        southern.isEnabled = settings.seasonDisplay != SeasonDisplay.NONE
        group.setOnCheckedChangeListener { _, checkedId ->
            val display = ids.entries.first { it.value == checkedId }.key
            settings.seasonDisplay = display
            southern.isEnabled = display != SeasonDisplay.NONE
            onStyleChanged()
        }
    }

    private fun bindLanguageOptions() {
        val group = findViewById<RadioGroup>(R.id.language_group)
        val ids = mapOf(
            AppLanguage.SYSTEM to R.id.language_system,
            AppLanguage.SPANISH to R.id.language_es,
            AppLanguage.CATALAN to R.id.language_ca,
            AppLanguage.ENGLISH to R.id.language_en,
        )
        group.check(ids.getValue(settings.language))
        group.setOnCheckedChangeListener { _, checkedId ->
            val language = ids.entries.first { it.value == checkedId }.key
            if (language == settings.language) return@setOnCheckedChangeListener
            settings.language = language
            // Redraw the lock screen in the new language right away.
            if (settings.autoUpdate) applyWallpaper(showToast = false)
            // Recreates the activity with the new language.
            language.applyToApp()
        }
    }

    /** Re-render the preview and, if auto update is on, the wallpaper too. */
    private fun onStyleChanged() {
        refreshPreview()
        if (settings.autoUpdate) applyWallpaper(showToast = false)
    }

    private fun buildColorRow() {
        val size = resources.getDimensionPixelSize(R.dimen.color_swatch_size)
        val margin = resources.getDimensionPixelSize(R.dimen.color_swatch_margin)
        val stroke = resources.getDimensionPixelSize(R.dimen.color_swatch_stroke)
        val strokeColor = getColor(R.color.swatch_selected)

        colorRow.removeAllViews()
        for (color in CalendarStyle.ACCENTS) {
            val swatch = View(this).apply {
                layoutParams = LinearLayout.LayoutParams(size, size).apply {
                    marginEnd = margin
                }
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(color)
                    if (color == settings.accentColor) setStroke(stroke, strokeColor)
                }
                contentDescription = getString(R.string.accent_color)
                setOnClickListener {
                    settings.accentColor = color
                    buildColorRow()
                    onStyleChanged()
                }
            }
            colorRow.addView(swatch)
        }
    }

    private fun refreshPreview() {
        val style = settings.style()
        val (screenW, screenH) = LockScreenWallpaper.screenSize(this)
        // Half resolution is plenty for the on-screen preview.
        val w = screenW / 2
        val h = screenH / 2
        executor.execute {
            val bitmap = YearCalendarRenderer.render(
                w, h, style,
                locale = settings.language.locale(),
                seasonLabel = { it.label(this) },
            )
            mainHandler.post {
                if (!isDestroyed) preview.setImageBitmap(bitmap)
            }
        }
    }

    private fun applyWallpaper(showToast: Boolean = true) {
        val appContext = applicationContext
        executor.execute {
            val result = LockScreenWallpaper.apply(appContext)
            if (!showToast && result is LockScreenWallpaper.Result.Success) return@execute
            val message = when (result) {
                LockScreenWallpaper.Result.Success -> R.string.applied
                LockScreenWallpaper.Result.NotAllowed -> R.string.not_allowed
                is LockScreenWallpaper.Result.Failed -> R.string.failed
            }
            mainHandler.post {
                Toast.makeText(appContext, message, Toast.LENGTH_SHORT).show()
            }
        }
    }
}
