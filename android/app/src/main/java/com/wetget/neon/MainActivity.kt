package com.wetget.neon

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.os.Build
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.RadioGroup
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import java.util.concurrent.Executors

class MainActivity : AppCompatActivity() {

    private val executor = Executors.newSingleThreadExecutor()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val cityInput = findViewById<EditText>(R.id.input_city)
        val styleGroup = findViewById<RadioGroup>(R.id.style_group)
        val themeGroup = findViewById<RadioGroup>(R.id.theme_group)
        val saveBtn = findViewById<Button>(R.id.btn_save_refresh)
        val addWidgetBtn = findViewById<Button>(R.id.btn_add_widget)
        val statusText = findViewById<TextView>(R.id.status_text)

        cityInput.setText(WidgetPrefs.getCity(this))
        when (WidgetPrefs.getStyle(this)) {
            WidgetStyle.NEON_SPLIT -> styleGroup.check(R.id.style_neon)
            WidgetStyle.FROSTED_GLASS -> styleGroup.check(R.id.style_glass)
            WidgetStyle.RETRO_MATRIX -> styleGroup.check(R.id.style_retro)
            WidgetStyle.MATERIAL_PASTEL -> styleGroup.check(R.id.style_material)
            WidgetStyle.AMOLED_BLACK -> styleGroup.check(R.id.style_amoled)
        }
        when (WidgetPrefs.getTheme(this)) {
            NeonTheme.CYAN -> themeGroup.check(R.id.theme_cyan)
            NeonTheme.PINK -> themeGroup.check(R.id.theme_pink)
            NeonTheme.EMERALD -> themeGroup.check(R.id.theme_emerald)
            NeonTheme.AMBER -> themeGroup.check(R.id.theme_amber)
        }

        saveBtn.setOnClickListener {
            val selectedStyle = when (styleGroup.checkedRadioButtonId) {
                R.id.style_glass -> WidgetStyle.FROSTED_GLASS
                R.id.style_retro -> WidgetStyle.RETRO_MATRIX
                R.id.style_material -> WidgetStyle.MATERIAL_PASTEL
                R.id.style_amoled -> WidgetStyle.AMOLED_BLACK
                else -> WidgetStyle.NEON_SPLIT
            }
            WidgetPrefs.saveStyle(this, selectedStyle)

            val selectedTheme = when (themeGroup.checkedRadioButtonId) {
                R.id.theme_pink -> NeonTheme.PINK
                R.id.theme_emerald -> NeonTheme.EMERALD
                R.id.theme_amber -> NeonTheme.AMBER
                else -> NeonTheme.CYAN
            }
            WidgetPrefs.saveTheme(this, selectedTheme)

            val query = cityInput.text.toString().trim()
            statusText.text = "Updating widget..."

            executor.execute {
                if (query.isNotEmpty() && !query.equals(WidgetPrefs.getCity(this), ignoreCase = true)) {
                    val coords = WeatherService.geocodeCity(query)
                    if (coords != null) {
                        WidgetPrefs.saveLocation(this, coords.name, coords.lat, coords.lon)
                    } else {
                        runOnUiThread {
                            statusText.text = "City \"$query\" not found, keeping ${WidgetPrefs.getCity(this)}."
                        }
                    }
                }

                NeonWidgetProvider.updateAllWidgets(this)
                val placedCount = NeonWidgetProvider.getPlacedWidgetIds(this).size
                runOnUiThread {
                    if (statusText.text == "Updating widget...") {
                        statusText.text = if (placedCount > 0) {
                            "Saved! Updated $placedCount widget(s) on your home screen."
                        } else {
                            "Saved! Tap 'Add Widget to Home Screen' below to place it."
                        }
                    }
                }
            }
        }

        addWidgetBtn.setOnClickListener {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val manager = AppWidgetManager.getInstance(this)
                val provider = ComponentName(this, NeonWidgetProvider::class.java)
                if (manager.isRequestPinAppWidgetSupported) {
                    manager.requestPinAppWidget(provider, null, null)
                    statusText.text = "Follow the prompt to place the widget on your home screen."
                } else {
                    statusText.text = "Long-press Home Screen -> Widgets -> Wetget Neon to add."
                }
            } else {
                statusText.text = "Long-press Home Screen -> Widgets -> Wetget Neon to add."
            }
        }
    }
}
