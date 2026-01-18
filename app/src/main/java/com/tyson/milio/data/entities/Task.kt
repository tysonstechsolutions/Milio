package com.tyson.milio.data.entities

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
enum class TaskCategory {
    HEALTH, FOOD, MONEY, FITNESS, HOME, PERSONAL, BUSINESS, GOLF
}

@Serializable
enum class TaskStatus {
    PENDING, IN_PROGRESS, COMPLETED, SKIPPED
}

@Serializable
@Entity(tableName = "tasks")
data class Task(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String? = null,
    val category: TaskCategory,
    val scheduledDate: Long,           // Date in millis
    val scheduledTime: Long? = null,   // Time in millis (null = anytime)
    val estimatedMinutes: Int,
    val isRecurring: Boolean = false,
    val recurringPattern: String? = null, // "DAILY", "WEEKLY:MON,WED,FRI", "MONTHLY:15"
    val parentTaskId: Long? = null,    // For micro-steps
    val sortOrder: Int = 0,
    val requiresPhoto: Boolean = false,
    val photoUri: String? = null,
    val status: TaskStatus = TaskStatus.PENDING,
    val completedAt: Long? = null,
    val streakCount: Int = 0,
    val lastStreakDate: Long? = null
)
