package com.wetget.neon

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
        val themeGroup = findViewById<RadioGroup>(R.id.theme_group)
        val saveBtn = findViewById<Button>(R.id.btn_save_refresh)
        val statusText = findViewById<TextView>(R.id.status_text)

        cityInput.setText(WidgetPrefs.getCity(this))
        when (WidgetPrefs.getTheme(this)) {
            NeonTheme.CYAN -> themeGroup.check(R.id.theme_cyan)
            NeonTheme.PINK -> themeGroup.check(R.id.theme_pink)
            NeonTheme.EMERALD -> themeGroup.check(R.id.theme_emerald)
            NeonTheme.AMBER -> themeGroup.check(R.id.theme_amber)
        }

        saveBtn.setOnClickListener {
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
                runOnUiThread {
                    if (statusText.text == "Updating widget...") {
                        statusText.text = "Saved! Home screen widget updated."
                    }
                }
            }
        }
    }
}
