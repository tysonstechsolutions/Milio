package com.tyson.milio.data.entities

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

/**
 * Captures feature ideas and improvements for Milio.
 * User can say "Hey Milio, add idea: ..." and it gets saved here
 * for later export to Claude for implementation.
 */
@Serializable
@Entity(tableName = "milio_ideas")
data class MilioIdea(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,                    // Short summary
    val description: String,              // Full description
    val category: IdeaCategory = IdeaCategory.FEATURE,
    val priority: IdeaPriority = IdeaPriority.MEDIUM,
    val createdAt: Long = System.currentTimeMillis(),
    val isImplemented: Boolean = false,
    val implementedAt: Long? = null,
    val sourceContext: String? = null,    // Where the idea came from (screen name, etc.)
    val voiceTranscript: String? = null   // Original voice input if captured by voice
)

enum class IdeaCategory {
    FEATURE,      // New feature request
    BUG,          // Something isn't working right
    UI,           // UI/UX improvement
    SCHEDULE,     // Schedule-related
    AUTOMATION,   // Automation idea
    INTEGRATION,  // Integration with other apps/services
    OTHER
}

enum class IdeaPriority {
    LOW,
    MEDIUM,
    HIGH,
    CRITICAL
}
