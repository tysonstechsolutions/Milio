package com.tyson.milio.data.entities

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

// Body Doubling Session - for virtual accountability
@Serializable
@Entity(tableName = "body_doubling_sessions")
data class BodyDoublingSession(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val startTime: Long,
    val endTime: Long? = null,
    val taskDescription: String,
    val checkInInterval: Int = 5,  // minutes
    val checkInsCompleted: Int = 0,
    val isActive: Boolean = true,
    val notes: String? = null
)

// Panic Button Log - tracks when user hits "I can't start"
@Serializable
@Entity(tableName = "panic_button_logs")
data class PanicButtonLog(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestamp: Long,
    val triggeredBy: String? = null,  // What task they were trying to do
    val microStepGiven: String,  // The tiny step Milio suggested
    val wasCompleted: Boolean = false,
    val completedAt: Long? = null,
    val followUpSteps: Int = 0,  // How many steps were needed to get moving
    val notes: String? = null
)

// Time Blindness Warning Log
@Serializable
@Entity(tableName = "time_warning_logs")
data class TimeWarningLog(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestamp: Long,
    val upcomingEvent: String,
    val minutesUntil: Int,  // 15, 5, or 1
    val acknowledged: Boolean = false,
    val acknowledgedAt: Long? = null,
    val wasOnTime: Boolean? = null  // Did they make the transition?
)

// Hyperfocus Alert Log - when user is on phone/gaming too long
@Serializable
@Entity(tableName = "hyperfocus_alerts")
data class HyperfocusAlert(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestamp: Long,
    val activityType: String,  // "gaming", "social_media", "browsing"
    val durationMinutes: Int,
    val wasAcknowledged: Boolean = false,
    val didTakeBreak: Boolean = false
)

// Micro-step templates for common overwhelming tasks
object MicroStepTemplates {

    val CLEANING_MICRO_STEPS = mapOf(
        "kitchen" to listOf(
            "Walk to the kitchen",
            "Pick up ONE item from the counter",
            "Put that one item away",
            "Pick up ONE more item",
            "Put it away or in the sink",
            "Boom. You did 2 things. Keep going or stop - your call."
        ),
        "dishes" to listOf(
            "Walk to the sink",
            "Pick up ONE dish",
            "Rinse it",
            "Put it in the dishwasher or dry rack",
            "ONE dish done. That counts. Do one more?"
        ),
        "bedroom" to listOf(
            "Walk to your room",
            "Pick up ONE piece of clothing",
            "Is it clean? Put it away. Dirty? Hamper.",
            "Do that ONE more time",
            "Two things moved. You're doing it."
        ),
        "laundry" to listOf(
            "Walk to the laundry area",
            "Open the washer/dryer",
            "Grab 3 items. Just 3.",
            "Move them where they need to go",
            "That's a start. More? Or done for now?"
        )
    )

    val GETTING_STARTED_MICRO_STEPS = listOf(
        "Don't think about the whole task.",
        "Put your feet on the floor.",
        "Stand up. That's it.",
        "Walk toward where the task happens.",
        "Touch ONE thing related to the task.",
        "You're already doing it. Keep going."
    )

    val SPARK_SHIFT_START = listOf(
        "Open the Spark app",
        "Check your zone for orders",
        "Get your keys",
        "Fill your water bottle",
        "Walk to the car",
        "You're officially starting. Let's go make money."
    )

    val MEDICATION_REMINDER = listOf(
        "Walk to where your meds are",
        "Pick up the pill container",
        "Get a glass of water",
        "Take the pill",
        "Log it in Milio - 'took my meds'"
    )

    fun getRandomMicroStep(category: String? = null): String {
        val steps = when (category?.lowercase()) {
            "cleaning", "clean", "kitchen", "dishes", "bedroom" ->
                CLEANING_MICRO_STEPS.values.flatten().random()
            "spark", "driving", "work" -> SPARK_SHIFT_START.random()
            "medication", "meds" -> MEDICATION_REMINDER.random()
            else -> GETTING_STARTED_MICRO_STEPS.random()
        }
        return steps
    }
}
