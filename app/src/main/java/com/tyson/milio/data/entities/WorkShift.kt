package com.tyson.milio.data.entities

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
@Entity(tableName = "work_shifts")
data class WorkShift(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: Long,
    val startTime: Long,
    val endTime: Long? = null,
    val hoursWorked: Double = 0.0,
    val estimatedEarnings: Double = 0.0,  // hours * $25
    val actualEarnings: Double? = null,
    val deliveryCount: Int = 0,
    val notes: String? = null
)
