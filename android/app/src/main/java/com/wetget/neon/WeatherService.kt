package com.wetget.neon

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlin.math.roundToInt

data class WeatherResult(
    val tempText: String,
    val condition: String,
)

data class CityCoords(
    val name: String,
    val lat: Double,
    val lon: Double,
)

object WeatherService {

    fun fetchCurrentWeather(lat: Double, lon: Double): WeatherResult? {
        val url =
            "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon" +
                "&current=temperature_2m,weather_code&timezone=auto"
        val body = httpGet(url) ?: return null
        val current = JSONObject(body).optJSONObject("current") ?: return null
        val tempC = current.optDouble("temperature_2m", Double.NaN)
        if (tempC.isNaN()) return null
        val code = current.optInt("weather_code", -1)
        return WeatherResult(
            tempText = "${tempC.roundToInt()}°C",
            condition = mapWmoCode(code),
        )
    }

    fun geocodeCity(query: String): CityCoords? {
        val encoded = URLEncoder.encode(query.trim(), "UTF-8")
        val url =
            "https://geocoding-api.open-meteo.com/v1/search?name=$encoded&count=1&language=en&format=json"
        val body = httpGet(url) ?: return null
        val results = JSONObject(body).optJSONArray("results") ?: return null
        if (results.length() == 0) return null
        val first = results.getJSONObject(0)
        return CityCoords(
            name = first.optString("name", query.trim()),
            lat = first.optDouble("latitude"),
            lon = first.optDouble("longitude"),
        )
    }

    private fun httpGet(urlStr: String): String? {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8000
                readTimeout = 8000
            }
            if (conn.responseCode in 200..299) {
                conn.inputStream.bufferedReader().use { it.readText() }
            } else {
                null
            }
        } catch (_: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }

    private fun mapWmoCode(code: Int): String = when (code) {
        0 -> "Clear Sky"
        1, 2 -> "Partly Cloudy"
        3 -> "Overcast"
        45, 48 -> "Foggy"
        51, 53, 55, 56, 57, 61, 63, 65, 66, 67, 80, 81, 82 -> "Rainy"
        71, 73, 75, 77, 85, 86 -> "Snow"
        95, 96, 99 -> "Thunderstorm"
        else -> "Cloudy"
    }
}
