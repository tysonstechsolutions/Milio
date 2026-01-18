package com.tyson.milio.data.dao

import androidx.room.*
import com.tyson.milio.data.entities.AppSetting
import com.tyson.milio.data.entities.ChatMessage
import kotlinx.coroutines.flow.Flow

/**
 * DAO for chat messages and app settings.
 */
@Dao
interface ChatDao {

    // Chat Messages
    @Query("SELECT * FROM chat_messages WHERE conversationId = :conversationId ORDER BY timestamp ASC")
    fun getMessages(conversationId: String = "default"): Flow<List<ChatMessage>>

    @Query("SELECT * FROM chat_messages WHERE conversationId = :conversationId ORDER BY timestamp DESC LIMIT :limit")
    suspend fun getRecentMessages(conversationId: String = "default", limit: Int = 20): List<ChatMessage>

    @Insert
    suspend fun insertMessage(message: ChatMessage): Long

    @Query("DELETE FROM chat_messages WHERE conversationId = :conversationId")
    suspend fun clearConversation(conversationId: String = "default")

    @Query("DELETE FROM chat_messages")
    suspend fun clearAllMessages()

    // App Settings
    @Query("SELECT * FROM app_settings WHERE `key` = :key")
    suspend fun getSetting(key: String): AppSetting?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveSetting(setting: AppSetting)

    @Query("DELETE FROM app_settings WHERE `key` = :key")
    suspend fun deleteSetting(key: String)

    // Convenience methods
    @Transaction
    suspend fun getApiKey(): String? {
        return getSetting(AppSetting.KEY_API_KEY)?.value
    }

    @Transaction
    suspend fun saveApiKey(apiKey: String) {
        saveSetting(AppSetting(AppSetting.KEY_API_KEY, apiKey))
    }
}
