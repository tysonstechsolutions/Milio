package com.tyson.milio.data.dao

import androidx.room.*
import com.tyson.milio.data.entities.IdeaCategory
import com.tyson.milio.data.entities.MilioIdea
import kotlinx.coroutines.flow.Flow

@Dao
interface MilioIdeaDao {
    @Query("SELECT * FROM milio_ideas WHERE isImplemented = 0 ORDER BY priority DESC, createdAt DESC")
    fun getPendingIdeas(): Flow<List<MilioIdea>>

    @Query("SELECT * FROM milio_ideas ORDER BY createdAt DESC")
    fun getAllIdeas(): Flow<List<MilioIdea>>

    @Query("SELECT * FROM milio_ideas WHERE category = :category ORDER BY createdAt DESC")
    fun getIdeasByCategory(category: IdeaCategory): Flow<List<MilioIdea>>

    @Query("SELECT * FROM milio_ideas WHERE id = :id")
    suspend fun getIdeaById(id: Long): MilioIdea?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(idea: MilioIdea): Long

    @Update
    suspend fun update(idea: MilioIdea)

    @Delete
    suspend fun delete(idea: MilioIdea)

    @Query("UPDATE milio_ideas SET isImplemented = 1, implementedAt = :timestamp WHERE id = :id")
    suspend fun markAsImplemented(id: Long, timestamp: Long = System.currentTimeMillis())

    @Query("SELECT COUNT(*) FROM milio_ideas WHERE isImplemented = 0")
    fun getPendingCount(): Flow<Int>

    // Export format for sharing with Claude
    @Query("SELECT * FROM milio_ideas WHERE isImplemented = 0 ORDER BY priority DESC, createdAt DESC")
    suspend fun getIdeasForExport(): List<MilioIdea>
}
