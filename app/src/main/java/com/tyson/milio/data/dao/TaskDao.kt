package com.tyson.milio.data.dao

import androidx.room.*
import com.tyson.milio.data.entities.Task
import com.tyson.milio.data.entities.TaskStatus
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {
    @Query("SELECT * FROM tasks ORDER BY scheduledDate, scheduledTime, sortOrder")
    fun getAllTasks(): Flow<List<Task>>

    @Query("SELECT * FROM tasks WHERE scheduledDate = :date ORDER BY scheduledTime, sortOrder")
    fun getTasksForDate(date: Long): Flow<List<Task>>

    @Query("SELECT * FROM tasks WHERE scheduledDate = :date AND status = :status ORDER BY scheduledTime, sortOrder")
    fun getTasksForDateByStatus(date: Long, status: TaskStatus): Flow<List<Task>>

    @Query("SELECT * FROM tasks WHERE id = :id")
    suspend fun getTaskById(id: Long): Task?

    @Query("SELECT * FROM tasks WHERE parentTaskId = :parentId ORDER BY sortOrder")
    fun getSubTasks(parentId: Long): Flow<List<Task>>

    @Query("SELECT COUNT(*) FROM tasks WHERE scheduledDate = :date AND status = :status")
    fun getTaskCountByStatus(date: Long, status: TaskStatus): Flow<Int>

    @Query("SELECT * FROM tasks WHERE status = :status ORDER BY scheduledDate, scheduledTime")
    fun getTasksByStatus(status: TaskStatus): Flow<List<Task>>

    @Query("SELECT * FROM tasks WHERE status IN (:statuses) ORDER BY scheduledDate, scheduledTime")
    fun getPendingTasks(statuses: List<TaskStatus> = listOf(TaskStatus.PENDING, TaskStatus.IN_PROGRESS)): Flow<List<Task>>

    @Query("SELECT * FROM tasks WHERE scheduledDate < :today AND status IN (:statuses) ORDER BY scheduledDate")
    fun getOverdueTasks(today: Long, statuses: List<TaskStatus> = listOf(TaskStatus.PENDING, TaskStatus.IN_PROGRESS)): Flow<List<Task>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(task: Task): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(tasks: List<Task>)

    @Update
    suspend fun update(task: Task)

    @Query("UPDATE tasks SET status = :status, completedAt = :completedAt WHERE id = :id")
    suspend fun updateStatus(id: Long, status: TaskStatus, completedAt: Long?)

    @Delete
    suspend fun delete(task: Task)

    @Query("DELETE FROM tasks WHERE id = :id")
    suspend fun deleteById(id: Long)
}
