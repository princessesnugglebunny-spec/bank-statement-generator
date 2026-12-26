package com.desiigna.statement.core.weather

import android.content.Context
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class WeatherLocation(val name: String, val lat: Double, val lon: Double, val country: String = "")

class WeatherStore(context: Context) {
    private val prefs = context.getSharedPreferences("pirax_weather", Context.MODE_PRIVATE)

    fun loadHomeTown(): String = prefs.getString("hometown", "") ?: ""
    fun saveHomeTown(value: String) { prefs.edit().putString("hometown", value.trim()).apply() }

    fun loadLocation(): WeatherLocation? {
        val lat = prefs.getString("lat", null)?.toDoubleOrNull()
        val lon = prefs.getString("lon", null)?.toDoubleOrNull()
        return if (lat != null && lon != null) {
            WeatherLocation(prefs.getString("loc_name", "") ?: "", lat, lon, prefs.getString("country", "") ?: "")
        } else {
            null
        }
    }

    fun loadReading(): WeatherReading? {
        val raw = prefs.getString("reading_json", null) ?: return null
        return parseReading(raw)
    }

    fun loadFetchedAt(): Long = prefs.getLong("fetched_at", 0L)

    fun fetch(hometown: String, force: Boolean = false): WeatherReading? {
        val now = System.currentTimeMillis()
        val cached = loadReading()
        val freshEnough = !force && cached != null && now - loadFetchedAt() < 15 * 60_000L
        if (freshEnough) return cached
        val location = geocode(hometown)
        val reading = if (location == null) {
            cached
        } else {
            prefs.edit()
                .putString("lat", location.lat.toString())
                .putString("lon", location.lon.toString())
                .putString("loc_name", location.name)
                .putString("country", location.country)
                .apply()
            val url = "https://api.open-meteo.com/v1/forecast?latitude=${location.lat}&longitude=${location.lon}" +
                "&current=temperature_2m,weather_code,is_day,wind_speed_10m&timezone=auto"
            val raw = getText(url)
            val parsed = if (raw == null) null else parseReading(raw)
            if (parsed != null) {
                prefs.edit().putString("reading_json", raw).putLong("fetched_at", now).apply()
            }
            parsed ?: cached
        }
        return reading
    }

    private fun geocode(query: String): WeatherLocation? {
        val q = query.trim()
        val direct = if (q.isBlank()) {
            null
        } else {
            val parts = q.split(",").map { it.trim() }
            val fromCoords = if (parts.size == 2) {
                val lat = parts[0].toDoubleOrNull()
                val lon = parts[1].toDoubleOrNull()
                if (lat != null && lon != null) WeatherLocation(q, lat, lon) else null
            } else {
                null
            }
            if (fromCoords != null) {
                fromCoords
            } else {
                val url = "https://geocoding-api.open-meteo.com/v1/search?name=" + URLEncoder.encode(q, "UTF-8") + "&count=1&language=en&format=json"
                val raw = getText(url)
                val first = raw?.let { runCatching { JSONObject(it).optJSONArray("results") }.getOrNull()?.optJSONObject(0) }
                val lat = first?.optDouble("latitude", Double.NaN) ?: Double.NaN
                val lon = first?.optDouble("longitude", Double.NaN) ?: Double.NaN
                if (first != null && !lat.isNaN() && !lon.isNaN()) {
                    WeatherLocation(first.optString("name", q), lat, lon, first.optString("country_code", first.optString("country", "")))
                } else {
                    null
                }
            }
        }
        return direct
    }

    private fun parseReading(raw: String): WeatherReading? = runCatching {
        val current = JSONObject(raw).getJSONObject("current")
        val temp = current.optDouble("temperature_2m", Double.NaN)
        val code = current.optInt("weather_code", -1)
        if (temp.isNaN() || code < 0) return null
        WeatherReading(
            temperatureC = temp,
            condition = WeatherRules.conditionFrom(code),
            isDay = current.optInt("is_day", 1) == 1,
            windKph = current.optDouble("wind_speed_10m", 0.0),
        )
    }.getOrNull()

    private fun getText(urlStr: String): String? = runCatching {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10000
            readTimeout = 10000
            setRequestProperty("User-Agent", "Pirax/1.0")
        }
        conn.inputStream.bufferedReader().use { it.readText() }.also { conn.disconnect() }
    }.getOrNull()
}
