package com.tyson.milio.data.dao

import androidx.room.*
import com.tyson.milio.data.entities.CleaningTask
import kotlinx.coroutines.flow.Flow

@Dao
interface CleaningTaskDao {
    @Query("SELECT * FROM cleaning_tasks WHERE dayOfWeek = :dayOfWeek ORDER BY sortOrder")
    fun getTasksForDay(dayOfWeek: Int): Flow<List<CleaningTask>>

    @Query("SELECT * FROM cleaning_tasks ORDER BY dayOfWeek, sortOrder")
    fun getAllTasks(): Flow<List<CleaningTask>>

    @Query("SELECT DISTINCT areaName FROM cleaning_tasks WHERE dayOfWeek = :dayOfWeek")
    fun getAreasForDay(dayOfWeek: Int): Flow<List<String>>

    @Query("SELECT COUNT(*) FROM cleaning_tasks")
    suspend fun getCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(task: CleaningTask): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(tasks: List<CleaningTask>)

    @Update
    suspend fun update(task: CleaningTask)

    @Query("UPDATE cleaning_tasks SET lastCompleted = :timestamp WHERE id = :id")
    suspend fun markCompleted(id: Long, timestamp: Long)

    @Delete
    suspend fun delete(task: CleaningTask)

    @Query("DELETE FROM cleaning_tasks")
    suspend fun deleteAll()
}
