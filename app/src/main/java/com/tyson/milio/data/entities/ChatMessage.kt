package com.tyson.milio.data.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Entity representing a chat message in conversation with Milio.
 */
@Entity(tableName = "chat_messages")
data class ChatMessage(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val role: String,  // "user" or "assistant"
    val content: String,
    val timestamp: Long = System.currentTimeMillis(),
    val conversationId: String = "default"  // For future multi-conversation support
)

/**
 * Entity for storing the API key securely.
 */
@Entity(tableName = "app_settings")
data class AppSetting(
    @PrimaryKey
    val key: String,
    val value: String
) {
    companion object {
        const val KEY_API_KEY = "claude_api_key"
        const val KEY_USE_FAST_MODEL = "use_fast_model"
    }
}
