package com.tyson.milio.data.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Morning/Evening routine step
 */
@Entity(tableName = "routine_steps")
data class RoutineStep(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val description: String = "",
    val routineType: RoutineType,
    val orderIndex: Int,
    val estimatedMinutes: Int = 5,
    val isRequired: Boolean = true,
    val isActive: Boolean = true
)

enum class RoutineType {
    MORNING,
    BEDTIME,
    WORK_START,
    WORK_END
}

/**
 * Medication tracking
 */
@Entity(tableName = "medications")
data class Medication(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val dosage: String = "",
    val timesPerDay: Int = 1,
    val scheduledTimes: String = "08:00", // comma-separated times
    val isActive: Boolean = true,
    val nagIntervalMinutes: Int = 15, // how often to nag if not taken
    val maxNags: Int = 4 // stop after this many nags
)

// Note: MedicationLog entity exists in MedicationLog.kt - use that instead
// Note: SparkShift entity exists in SparkShift.kt - use that instead

/**
 * Cleaning micro-tasks (frequency-based, different from day-based CleaningTask)
 */
@Entity(tableName = "cleaning_micro_tasks")
data class CleaningMicroTask(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val room: String,
    val estimatedMinutes: Int = 5,
    val frequency: CleaningFrequency = CleaningFrequency.DAILY,
    val lastCompleted: Long? = null,
    val isActive: Boolean = true,
    val orderIndex: Int = 0
)

enum class CleaningFrequency {
    DAILY,
    EVERY_OTHER_DAY,
    WEEKLY,
    BIWEEKLY,
    MONTHLY
}

/**
 * Business follow-ups for Tyson's Tech Solutions
 */
@Entity(tableName = "business_followups")
data class BusinessFollowUp(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val contactName: String,
    val businessName: String = "",
    val contactMethod: ContactMethod = ContactMethod.PHONE,
    val phone: String = "",
    val email: String = "",
    val lastContactDate: Long? = null,
    val nextFollowUpDate: Long,
    val notes: String = "",
    val priority: FollowUpPriority = FollowUpPriority.NORMAL,
    val status: FollowUpStatus = FollowUpStatus.PENDING,
    val timesContacted: Int = 0
)

enum class ContactMethod {
    PHONE, EMAIL, TEXT, IN_PERSON
}

enum class FollowUpPriority {
    LOW, NORMAL, HIGH, URGENT
}

enum class FollowUpStatus {
    PENDING, CONTACTED, SCHEDULED, WON, LOST, ON_HOLD
}

/**
 * Relationship check-ins (family, friends)
 */
@Entity(tableName = "relationship_checkins")
data class RelationshipCheckIn(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val personName: String,
    val relationship: String, // Mom, Dad, Friend, etc.
    val phone: String = "",
    val preferredContactMethod: ContactMethod = ContactMethod.PHONE,
    val frequencyDays: Int = 7, // how often to check in
    val lastContactDate: Long? = null,
    val nextCheckInDate: Long,
    val isImportant: Boolean = false,
    val notes: String = ""
)

/**
 * Car and home maintenance reminders
 */
@Entity(tableName = "maintenance_reminders")
data class MaintenanceReminder(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val description: String = "",
    val category: MaintenanceCategory,
    val frequencyType: MaintenanceFrequencyType,
    val frequencyValue: Int, // days or miles depending on type
    val lastCompleted: Long? = null,
    val lastMileage: Double? = null,
    val nextDueDate: Long? = null,
    val nextDueMileage: Double? = null,
    val estimatedCost: Double? = null,
    val isActive: Boolean = true,
    val priority: MaintenancePriority = MaintenancePriority.NORMAL
)

enum class MaintenanceCategory {
    CAR_OIL, CAR_TIRES, CAR_BRAKES, CAR_OTHER,
    HOME_HVAC, HOME_PLUMBING, HOME_ELECTRICAL, HOME_YARD, HOME_OTHER
}

enum class MaintenanceFrequencyType {
    DAYS,
    MILES,
    BOTH // whichever comes first
}

enum class MaintenancePriority {
    LOW, NORMAL, HIGH, URGENT
}

/**
 * Hydration tracking
 */
@Entity(tableName = "hydration_logs")
data class HydrationLog(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: Long = System.currentTimeMillis(),
    val ouncesConsumed: Int,
    val drinkType: String = "Water"
)

// Note: MealLog and MealType entities exist in FitnessEntities.kt - use those instead

/**
 * Daily routine completion tracking
 */
@Entity(tableName = "routine_completions")
data class RoutineCompletion(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val routineStepId: Long,
    val completedAt: Long = System.currentTimeMillis(),
    val date: Long // date only (midnight)
)

/**
 * General life stats for gamification
 */
@Entity(tableName = "life_stats")
data class LifeStats(
    @PrimaryKey val id: Long = 1, // singleton
    val currentStreak: Int = 0,
    val longestStreak: Int = 0,
    val totalTasksCompleted: Int = 0,
    val totalMedicationsTaken: Int = 0,
    val totalCleaningMinutes: Int = 0,
    val totalSparkEarnings: Double = 0.0,
    val lastActiveDate: Long = System.currentTimeMillis()
)
