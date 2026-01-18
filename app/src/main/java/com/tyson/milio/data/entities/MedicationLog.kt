package com.tyson.milio.data.entities

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
enum class MedicationStatus {
    PENDING, TAKEN, SKIPPED, MISSED
}

@Serializable
@Entity(tableName = "medication_logs")
data class MedicationLog(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val medicationName: String = "ADHD Medication",
    val scheduledTime: Long,
    val actionTime: Long? = null,
    val status: MedicationStatus = MedicationStatus.PENDING,
    val dosage: String = "Daily dose",
    val pillPlannerRefillDate: Long? = null,
    val prescriptionRefillDate: Long? = null
)

@Serializable
@Entity(tableName = "medication_schedule")
data class MedicationSchedule(
    @PrimaryKey val id: Long = 1,  // Single row
    val dailyReminderTime: String = "08:30",
    val pillPlannerRefillDay: Int = 0,  // Sunday
    val prescriptionDaysCycle: Int = 25,
    val lastPrescriptionFillDate: Long,
    val currentPillCount: Int = 25
)
