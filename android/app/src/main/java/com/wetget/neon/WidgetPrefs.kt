package com.wetget.neon

import android.content.Context
import android.graphics.Color

enum class WidgetStyle(val key: String, val layoutRes: Int) {
    NEON_SPLIT("neon_split", R.layout.widget_neon),
    FROSTED_GLASS("frosted_glass", R.layout.widget_glass),
    RETRO_MATRIX("retro_matrix", R.layout.widget_retro),
    MATERIAL_PASTEL("material_pastel", R.layout.widget_material),
    AMOLED_BLACK("amoled_black", R.layout.widget_amoled);

    companion object {
        fun fromKey(key: String?): WidgetStyle =
            entries.firstOrNull { it.key == key } ?: NEON_SPLIT
    }
}

enum class NeonTheme(val key: String, val drawableRes: Int, val accentColor: Int) {
    CYAN("cyan", R.drawable.bg_neon_cyan, Color.parseColor("#00F5FF")),
    PINK("pink", R.drawable.bg_neon_pink, Color.parseColor("#FF2E93")),
    EMERALD("emerald", R.drawable.bg_neon_emerald, Color.parseColor("#00FF9D")),
    AMBER("amber", R.drawable.bg_neon_amber, Color.parseColor("#FFB703"));

    companion object {
        fun fromKey(key: String?): NeonTheme =
            entries.firstOrNull { it.key == key } ?: CYAN
    }
}

object WidgetPrefs {
    private const val PREF_NAME = "wetget_neon_prefs"
    private const val KEY_CITY = "city"
    private const val KEY_LAT = "lat"
    private const val KEY_LON = "lon"
    private const val KEY_THEME = "theme"
    private const val KEY_STYLE = "style"
    private const val KEY_TEMP = "last_temp"
    private const val KEY_COND = "last_cond"

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    fun getCity(context: Context): String =
        prefs(context).getString(KEY_CITY, "Dhaka") ?: "Dhaka"

    fun getLat(context: Context): Double =
        prefs(context).getFloat(KEY_LAT, 23.8103f).toDouble()

    fun getLon(context: Context): Double =
        prefs(context).getFloat(KEY_LON, 90.4125f).toDouble()

    fun getTheme(context: Context): NeonTheme =
        NeonTheme.fromKey(prefs(context).getString(KEY_THEME, NeonTheme.CYAN.key))

    fun getStyle(context: Context): WidgetStyle =
        WidgetStyle.fromKey(prefs(context).getString(KEY_STYLE, WidgetStyle.NEON_SPLIT.key))

    fun getLastTemp(context: Context): String =
        prefs(context).getString(KEY_TEMP, "--°C") ?: "--°C"

    fun getLastCondition(context: Context): String =
        prefs(context).getString(KEY_COND, "Tap to refresh") ?: "Tap to refresh"

    fun saveLocation(context: Context, city: String, lat: Double, lon: Double) {
        prefs(context).edit()
            .putString(KEY_CITY, city)
            .putFloat(KEY_LAT, lat.toFloat())
            .putFloat(KEY_LON, lon.toFloat())
            .apply()
    }

    fun saveTheme(context: Context, theme: NeonTheme) {
        prefs(context).edit().putString(KEY_THEME, theme.key).apply()
    }

    fun saveStyle(context: Context, style: WidgetStyle) {
        prefs(context).edit().putString(KEY_STYLE, style.key).apply()
    }

    fun saveWeather(context: Context, temp: String, condition: String) {
        prefs(context).edit()
            .putString(KEY_TEMP, temp)
            .putString(KEY_COND, condition)
            .apply()
    }
}
