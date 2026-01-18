package com.tyson.milio.data.entities

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
@Entity(tableName = "cleaning_tasks")
data class CleaningTask(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dayOfWeek: Int,  // 0-6
    val areaName: String,
    val taskDescription: String,
    val estimatedMinutes: Int,
    val sortOrder: Int,
    val parentAreaId: Long? = null,  // For micro-steps
    val lastCompleted: Long? = null
)
