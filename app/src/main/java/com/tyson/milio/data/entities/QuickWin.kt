package com.tyson.milio.data.entities

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
@Entity(tableName = "quick_wins")
data class QuickWin(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val estimatedSeconds: Int,  // Usually under 120
    val category: TaskCategory,
    val isAvailable: Boolean = true,
    val lastUsed: Long? = null
)
