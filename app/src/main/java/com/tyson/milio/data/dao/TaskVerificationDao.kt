package com.tyson.milio.data.dao

import androidx.room.*
import com.tyson.milio.data.entities.TaskVerification
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskVerificationDao {
    @Query("SELECT * FROM task_verifications WHERE date = :date ORDER BY verifiedAt DESC")
    fun getVerificationsForDate(date: Long): Flow<List<TaskVerification>>

    @Query("SELECT * FROM task_verifications WHERE scheduleBlockId = :blockId ORDER BY verifiedAt DESC LIMIT 1")
    fun getVerificationForBlock(blockId: Long): Flow<TaskVerification?>

    @Query("SELECT * FROM task_verifications WHERE taskId = :taskId ORDER BY verifiedAt DESC LIMIT 1")
    fun getVerificationForTask(taskId: Long): Flow<TaskVerification?>

    @Query("SELECT * FROM task_verifications WHERE date BETWEEN :startDate AND :endDate ORDER BY verifiedAt DESC")
    fun getVerificationsForDateRange(startDate: Long, endDate: Long): Flow<List<TaskVerification>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(verification: TaskVerification): Long

    @Update
    suspend fun update(verification: TaskVerification)

    @Delete
    suspend fun delete(verification: TaskVerification)

    @Query("DELETE FROM task_verifications WHERE date < :cutoffDate")
    suspend fun deleteOldVerifications(cutoffDate: Long)
}
