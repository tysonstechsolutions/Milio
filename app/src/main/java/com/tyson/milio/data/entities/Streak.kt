package com.tyson.milio.data.entities

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
@Entity(tableName = "streaks")
data class Streak(
    @PrimaryKey val habitName: String,
    val currentStreak: Int = 0,
    val longestStreak: Int = 0,
    val lastCompletedDate: Long? = null,
    val totalCompletions: Int = 0
)
