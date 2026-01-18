package com.tyson.milio.data.entities

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
@Entity(tableName = "schedule_blocks")
data class ScheduleBlock(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dayOfWeek: Int,          // 0-6 (Sunday-Saturday), -1 = every day
    val startTime: String,       // "08:00"
    val endTime: String,         // "08:30"
    val title: String,
    val category: TaskCategory,
    val isGymDay: Boolean = false,
    val notes: String? = null,
    val linkedTaskIds: String? = null,   // Comma-separated task IDs
    // Travel/Buffer time
    val travelTimeBefore: Int = 0,       // Minutes of travel time before this block
    val travelTimeAfter: Int = 0,        // Minutes of travel time after this block
    val locationName: String? = null,    // Where this activity takes place
    val requiresTravel: Boolean = false  // Does this require leaving home?
)
