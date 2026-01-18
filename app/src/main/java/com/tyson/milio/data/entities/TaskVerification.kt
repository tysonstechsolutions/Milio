package com.tyson.milio.data.entities

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

/**
 * Verification types for task completion.
 */
enum class VerificationType {
    NONE,           // No verification required
    PHOTO,          // Require photo proof
    LOCATION,       // Require location check-in
    TIME,           // Require time-based check-in
    PHOTO_LOCATION, // Require both photo and location
    MANUAL          // Manual confirmation (default)
}

/**
 * Stores verification data for completed tasks/schedule blocks.
 */
@Serializable
@Entity(tableName = "task_verifications")
data class TaskVerification(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val scheduleBlockId: Long? = null,    // Associated schedule block
    val taskId: Long? = null,             // Associated task
    val date: Long,                       // Date of verification
    val verificationType: VerificationType,
    val photoUri: String? = null,         // URI of photo proof
    val latitude: Double? = null,         // Location latitude
    val longitude: Double? = null,        // Location longitude
    val locationName: String? = null,     // Human-readable location name
    val verifiedAt: Long,                 // Timestamp of verification
    val notes: String? = null,            // Optional notes
    val isVerified: Boolean = false       // Whether verification is accepted
)

/**
 * Weather data for outdoor activity planning.
 */
@Serializable
@Entity(tableName = "weather_cache")
data class WeatherCache(
    @PrimaryKey val date: Long,           // Date for this weather data
    val temperatureHigh: Double,          // High temp in Fahrenheit
    val temperatureLow: Double,           // Low temp in Fahrenheit
    val condition: WeatherCondition,      // Main weather condition
    val precipitationChance: Int,         // 0-100%
    val windSpeed: Double,                // Wind speed in mph
    val humidity: Int,                    // 0-100%
    val sunrise: String,                  // Time of sunrise
    val sunset: String,                   // Time of sunset
    val hourlyForecast: String? = null,   // JSON array of hourly data
    val lastUpdated: Long                 // When this data was fetched
)

enum class WeatherCondition {
    SUNNY,
    PARTLY_CLOUDY,
    CLOUDY,
    RAIN,
    THUNDERSTORM,
    SNOW,
    FOG,
    WINDY,
    UNKNOWN
}
