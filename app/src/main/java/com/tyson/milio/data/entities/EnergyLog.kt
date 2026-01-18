package com.tyson.milio.data.entities

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
@Entity(tableName = "energy_logs")
data class EnergyLog(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestamp: Long,
    val energyLevel: Int,  // 1-10
    val mood: Int? = null, // 1-10
    val medicationTaken: Boolean? = null,
    val hoursSlept: Double? = null,
    val notes: String? = null
)
