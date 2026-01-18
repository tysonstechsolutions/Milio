package com.tyson.milio.data.dao

import androidx.room.*
import com.tyson.milio.data.entities.EnergyLog
import kotlinx.coroutines.flow.Flow

@Dao
interface EnergyLogDao {
    @Query("SELECT * FROM energy_logs ORDER BY timestamp DESC")
    fun getAllLogs(): Flow<List<EnergyLog>>

    @Query("SELECT * FROM energy_logs WHERE timestamp >= :startOfDay AND timestamp < :endOfDay ORDER BY timestamp DESC")
    fun getLogsForDay(startOfDay: Long, endOfDay: Long): Flow<List<EnergyLog>>

    @Query("SELECT * FROM energy_logs ORDER BY timestamp DESC LIMIT 30")
    fun getRecentLogs(): Flow<List<EnergyLog>>

    @Query("SELECT AVG(energyLevel) FROM energy_logs WHERE timestamp >= :startDate AND timestamp <= :endDate")
    fun getAverageEnergyInRange(startDate: Long, endDate: Long): Flow<Double?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(log: EnergyLog): Long

    @Update
    suspend fun update(log: EnergyLog)

    @Delete
    suspend fun delete(log: EnergyLog)
}
