package com.example.util

import com.example.data.CitySearchResult
import com.example.data.WeatherState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

object WeatherService {
    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .build()

    private fun wmoCondition(code: Int): String = when (code) {
        0 -> "Clear"
        1, 2 -> "Partly Cloudy"
        3 -> "Cloudy"
        45, 48 -> "Foggy"
        51, 53, 55, 56, 57 -> "Drizzle"
        61, 63, 65, 66, 67, 80, 81, 82 -> "Rain"
        71, 73, 75, 77, 85, 86 -> "Snow"
        95, 96, 99 -> "Storm"
        else -> "Fair"
    }

    suspend fun fetchCurrentWeather(lat: Double, lon: Double, city: String): WeatherState =
        withContext(Dispatchers.IO) {
            try {
                val url = "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon&current=temperature_2m,relative_humidity_2m,weather_code,wind_speed_10m"
                val req = Request.Builder().url(url).build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        return@withContext WeatherState(city = city, latitude = lat, longitude = lon, loading = false, error = "Weather unavailable")
                    }
                    val body = resp.body?.string().orEmpty()
                    val current = JSONObject(body).getJSONObject("current")
                    val code = current.optInt("weather_code", 0)
                    val rawTemp = current.optDouble("temperature_2m", Double.NaN)
                    val rawWind = current.optDouble("wind_speed_10m", 0.0)
                    WeatherState(
                        tempC = if (rawTemp.isNaN()) null else rawTemp,
                        condition = wmoCondition(code),
                        weatherCode = code,
                        city = city,
                        latitude = lat,
                        longitude = lon,
                        windKmh = if (rawWind.isNaN()) 0.0 else rawWind,
                        humidity = current.optInt("relative_humidity_2m", 0),
                        loading = false
                    )
                }
            } catch (_: Exception) {
                WeatherState(city = city, latitude = lat, longitude = lon, loading = false, error = "Offline — cached location")
            }
        }

    suspend fun searchCity(query: String): List<CitySearchResult> = withContext(Dispatchers.IO) {
        val q = query.trim()
        if (q.length < 2) return@withContext emptyList()
        try {
            val encoded = URLEncoder.encode(q, "UTF-8")
            val url = "https://geocoding-api.open-meteo.com/v1/search?name=$encoded&count=6&language=en&format=json"
            val req = Request.Builder().url(url).build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext emptyList()
                val json = JSONObject(resp.body?.string().orEmpty())
                val arr = json.optJSONArray("results") ?: return@withContext emptyList()
                (0 until arr.length()).mapNotNull { i ->
                    val o = arr.optJSONObject(i) ?: return@mapNotNull null
                    CitySearchResult(
                        name = o.optString("name"),
                        country = o.optString("country"),
                        admin1 = o.optString("admin1").takeIf { it.isNotBlank() },
                        latitude = o.optDouble("latitude"),
                        longitude = o.optDouble("longitude")
                    )
                }
            }
        } catch (_: Exception) { emptyList() }
    }

    suspend fun reverseGeocode(lat: Double, lon: Double): String = withContext(Dispatchers.IO) {
        try {
            val url = "https://api.bigdatacloud.net/data/reverse-geocode-client?latitude=$lat&longitude=$lon&localityLanguage=en"
            val req = Request.Builder().url(url).build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext "Current Location"
                val json = JSONObject(resp.body?.string().orEmpty())
                json.optString("city").ifBlank { json.optString("locality") }.ifBlank { "Current Location" }
            }
        } catch (_: Exception) { "Current Location" }
    }
}
