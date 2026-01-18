package com.tyson.milio.data.dao

import androidx.room.*
import com.tyson.milio.data.entities.WeatherCache
import kotlinx.coroutines.flow.Flow

@Dao
interface WeatherCacheDao {
    @Query("SELECT * FROM weather_cache WHERE date = :date LIMIT 1")
    suspend fun getWeatherForDate(date: Long): WeatherCache?

    @Query("SELECT * FROM weather_cache WHERE date = :date LIMIT 1")
    fun getWeatherForDateFlow(date: Long): Flow<WeatherCache?>

    @Query("SELECT * FROM weather_cache WHERE date BETWEEN :startDate AND :endDate ORDER BY date")
    fun getWeatherForDateRange(startDate: Long, endDate: Long): Flow<List<WeatherCache>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(weather: WeatherCache): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(weatherList: List<WeatherCache>)

    @Query("DELETE FROM weather_cache WHERE lastUpdated < :cutoffTime")
    suspend fun deleteStaleCache(cutoffTime: Long)

    @Query("DELETE FROM weather_cache")
    suspend fun clearAll()
}
