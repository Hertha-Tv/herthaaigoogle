package tv.own.owntv.core.content

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import org.json.JSONObject

data class BerlinWeather(
    val temperatureC: Double,
    val weatherCode: Int,
    val conditionLabel: String
)

class WeatherRepository {
    private val client = HttpClientProvider.client

    suspend fun fetchBerlinWeather(): BerlinWeather? = withContext(Dispatchers.IO) {
        runCatching {
            val url = "https://api.open-meteo.com/v1/forecast?latitude=52.52&longitude=13.405&current=temperature_2m,weather_code"
            val req = Request.Builder().url(url).build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext null
                val json = JSONObject(resp.body?.string().orEmpty())
                val current = json.optJSONObject("current") ?: return@withContext null
                val temp = current.optDouble("temperature_2m", Double.NaN)
                val code = current.optInt("weather_code", -1)
                if (temp.isNaN()) null else BerlinWeather(temp, code, labelForCode(code))
            }
        }.getOrNull()
    }

    private fun labelForCode(code: Int): String = when (code) {
        0 -> "Klar"
        1, 2, 3 -> "Bewölkt"
        45, 48 -> "Nebel"
        51, 53, 55, 61, 63, 65, 80, 81, 82 -> "Regen"
        71, 73, 75, 77, 85, 86 -> "Schnee"
        95, 96, 99 -> "Gewitter"
        else -> "Berlin"
    }
}
