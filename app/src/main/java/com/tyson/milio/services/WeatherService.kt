package com.tyson.milio.services

import android.util.Log
import com.tyson.milio.core.Constants
import com.tyson.milio.data.entities.WeatherCache
import com.tyson.milio.data.entities.WeatherCondition
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.*

/**
 * Weather service for fetching and caching weather data.
 * Used to determine if outdoor activities should be rescheduled.
 */
object WeatherService {
    private const val TAG = "WeatherService"

    // Default location: Mount Vernon, Illinois
    private const val DEFAULT_LAT = 38.3173
    private const val DEFAULT_LON = -88.9031

    private val _currentWeather = MutableStateFlow<WeatherCache?>(null)
    val currentWeather: StateFlow<WeatherCache?> = _currentWeather.asStateFlow()

    private val _weekForecast = MutableStateFlow<List<WeatherCache>>(emptyList())
    val weekForecast: StateFlow<List<WeatherCache>> = _weekForecast.asStateFlow()

    /**
     * Fetches weather data from Open-Meteo API (free, no API key required).
     */
    suspend fun fetchWeather(latitude: Double = DEFAULT_LAT, longitude: Double = DEFAULT_LON): Result<List<WeatherCache>> {
        return withContext(Dispatchers.IO) {
            try {
                val url = URL(
                    "https://api.open-meteo.com/v1/forecast?" +
                    "latitude=$latitude&longitude=$longitude" +
                    "&daily=temperature_2m_max,temperature_2m_min,precipitation_probability_max," +
                    "weather_code,wind_speed_10m_max" +
                    "&hourly=temperature_2m,precipitation_probability,weather_code" +
                    "&temperature_unit=fahrenheit&wind_speed_unit=mph" +
                    "&timezone=America/Chicago&forecast_days=7"
                )

                val connection = url.openConnection() as HttpURLConnection
                connection.requestMethod = "GET"
                connection.connectTimeout = 10000
                connection.readTimeout = 10000

                if (connection.responseCode == HttpURLConnection.HTTP_OK) {
                    val response = connection.inputStream.bufferedReader().readText()
                    val weatherList = parseWeatherResponse(response)

                    _weekForecast.value = weatherList
                    if (weatherList.isNotEmpty()) {
                        _currentWeather.value = weatherList.first()
                    }

                    Result.success(weatherList)
                } else {
                    Result.failure(Exception("HTTP ${connection.responseCode}"))
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error fetching weather", e)
                Result.failure(e)
            }
        }
    }

    private fun parseWeatherResponse(response: String): List<WeatherCache> {
        val weatherList = mutableListOf<WeatherCache>()
        val json = JSONObject(response)
        val daily = json.getJSONObject("daily")

        val dates = daily.getJSONArray("time")
        val tempMax = daily.getJSONArray("temperature_2m_max")
        val tempMin = daily.getJSONArray("temperature_2m_min")
        val precipProb = daily.getJSONArray("precipitation_probability_max")
        val weatherCodes = daily.getJSONArray("weather_code")
        val windSpeed = daily.getJSONArray("wind_speed_10m_max")

        val calendar = Calendar.getInstance()
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)

        for (i in 0 until dates.length()) {
            val dateMillis = calendar.timeInMillis + (i * 24 * 60 * 60 * 1000L)

            weatherList.add(
                WeatherCache(
                    date = dateMillis,
                    temperatureHigh = tempMax.getDouble(i),
                    temperatureLow = tempMin.getDouble(i),
                    condition = parseWeatherCode(weatherCodes.getInt(i)),
                    precipitationChance = if (!precipProb.isNull(i)) precipProb.getInt(i) else 0,
                    windSpeed = if (!windSpeed.isNull(i)) windSpeed.getDouble(i) else 0.0,
                    humidity = 50, // Not provided in daily, default to 50%
                    sunrise = "6:30 AM",
                    sunset = "7:30 PM",
                    hourlyForecast = null,
                    lastUpdated = System.currentTimeMillis()
                )
            )
        }

        return weatherList
    }

    private fun parseWeatherCode(code: Int): WeatherCondition {
        return when (code) {
            0 -> WeatherCondition.SUNNY
            1, 2 -> WeatherCondition.PARTLY_CLOUDY
            3 -> WeatherCondition.CLOUDY
            45, 48 -> WeatherCondition.FOG
            51, 53, 55, 61, 63, 65, 80, 81, 82 -> WeatherCondition.RAIN
            71, 73, 75, 77, 85, 86 -> WeatherCondition.SNOW
            95, 96, 99 -> WeatherCondition.THUNDERSTORM
            else -> WeatherCondition.UNKNOWN
        }
    }

    /**
     * Checks if an outdoor activity should be cancelled based on weather.
     */
    fun shouldCancelOutdoorActivity(weather: WeatherCache?): CancelReason? {
        if (weather == null) return null

        return when {
            weather.precipitationChance > Constants.Weather.RAIN_THRESHOLD_PERCENT ->
                CancelReason.RAIN(weather.precipitationChance)
            weather.condition == WeatherCondition.RAIN ->
                CancelReason.RAIN(weather.precipitationChance)
            weather.condition == WeatherCondition.THUNDERSTORM ->
                CancelReason.THUNDERSTORM
            weather.condition == WeatherCondition.SNOW ->
                CancelReason.SNOW
            weather.windSpeed > Constants.Weather.WIND_THRESHOLD_MPH ->
                CancelReason.WIND(weather.windSpeed)
            else -> null
        }
    }

    /**
     * Checks if an activity is outdoor based on its title.
     */
    fun isOutdoorActivity(activityTitle: String): Boolean {
        val title = activityTitle.lowercase()
        return Constants.Weather.OUTDOOR_ACTIVITIES.any {
            title.contains(it.lowercase())
        }
    }

    /**
     * Gets weather emoji for a condition.
     */
    fun getWeatherEmoji(condition: WeatherCondition): String {
        return when (condition) {
            WeatherCondition.SUNNY -> "☀️"
            WeatherCondition.PARTLY_CLOUDY -> "⛅"
            WeatherCondition.CLOUDY -> "☁️"
            WeatherCondition.RAIN -> "🌧️"
            WeatherCondition.THUNDERSTORM -> "⛈️"
            WeatherCondition.SNOW -> "❄️"
            WeatherCondition.FOG -> "🌫️"
            WeatherCondition.WINDY -> "💨"
            WeatherCondition.UNKNOWN -> "🌡️"
        }
    }

    /**
     * Gets weather description for a condition.
     */
    fun getWeatherDescription(condition: WeatherCondition): String {
        return when (condition) {
            WeatherCondition.SUNNY -> "Sunny"
            WeatherCondition.PARTLY_CLOUDY -> "Partly Cloudy"
            WeatherCondition.CLOUDY -> "Cloudy"
            WeatherCondition.RAIN -> "Rain"
            WeatherCondition.THUNDERSTORM -> "Thunderstorm"
            WeatherCondition.SNOW -> "Snow"
            WeatherCondition.FOG -> "Foggy"
            WeatherCondition.WINDY -> "Windy"
            WeatherCondition.UNKNOWN -> "Unknown"
        }
    }

    sealed class CancelReason {
        data class RAIN(val chance: Int) : CancelReason()
        data object THUNDERSTORM : CancelReason()
        data object SNOW : CancelReason()
        data class WIND(val speed: Double) : CancelReason()

        fun getMessage(): String {
            return when (this) {
                is RAIN -> "$chance% chance of rain"
                is THUNDERSTORM -> "Thunderstorms expected"
                is SNOW -> "Snow expected"
                is WIND -> "High winds (${String.format("%.0f", speed)} mph)"
            }
        }
    }
}
