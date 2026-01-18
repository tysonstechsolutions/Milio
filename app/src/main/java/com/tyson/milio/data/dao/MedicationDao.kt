package com.tyson.milio.data.dao

import androidx.room.*
import com.tyson.milio.data.entities.MedicationLog
import com.tyson.milio.data.entities.MedicationSchedule
import com.tyson.milio.data.entities.MedicationStatus
import kotlinx.coroutines.flow.Flow

@Dao
interface MedicationDao {
    // Medication Log
    @Query("SELECT * FROM medication_logs WHERE scheduledTime >= :startOfDay AND scheduledTime < :endOfDay LIMIT 1")
    fun getTodaysMedicationLog(startOfDay: Long, endOfDay: Long): Flow<MedicationLog?>

    @Query("SELECT * FROM medication_logs WHERE scheduledTime >= :startOfDay AND scheduledTime < :endOfDay LIMIT 1")
    suspend fun getTodaysMedicationLogSync(startOfDay: Long, endOfDay: Long): MedicationLog?

    @Query("SELECT * FROM medication_logs ORDER BY scheduledTime DESC LIMIT 30")
    fun getRecentLogs(): Flow<List<MedicationLog>>

    @Query("SELECT COUNT(*) FROM medication_logs WHERE status = :status")
    fun getCountByStatus(status: MedicationStatus): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: MedicationLog): Long

    @Update
    suspend fun updateLog(log: MedicationLog)

    @Query("UPDATE medication_logs SET status = :status, actionTime = :actionTime WHERE id = :id")
    suspend fun updateLogStatus(id: Long, status: MedicationStatus, actionTime: Long)

    // Medication Schedule
    @Query("SELECT * FROM medication_schedule WHERE id = 1")
    fun getSchedule(): Flow<MedicationSchedule?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSchedule(schedule: MedicationSchedule)

    @Update
    suspend fun updateSchedule(schedule: MedicationSchedule)

    @Query("UPDATE medication_schedule SET currentPillCount = currentPillCount - 1 WHERE id = 1")
    suspend fun decrementPillCount()
}
