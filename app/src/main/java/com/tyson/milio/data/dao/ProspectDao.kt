package com.tyson.milio.data.dao

import androidx.room.*
import com.tyson.milio.data.entities.Prospect
import com.tyson.milio.data.entities.ProspectStatus
import kotlinx.coroutines.flow.Flow

@Dao
interface ProspectDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(prospect: Prospect): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(prospects: List<Prospect>)

    @Update
    suspend fun update(prospect: Prospect)

    @Delete
    suspend fun delete(prospect: Prospect)

    @Query("SELECT * FROM prospects ORDER BY status, lastContactDate DESC")
    fun getAllProspects(): Flow<List<Prospect>>

    @Query("SELECT * FROM prospects WHERE id = :id")
    suspend fun getProspectById(id: Long): Prospect?

    @Query("SELECT * FROM prospects WHERE status = :status ORDER BY lastContactDate DESC")
    fun getProspectsByStatus(status: ProspectStatus): Flow<List<Prospect>>

    @Query("SELECT * FROM prospects WHERE status = 'NEW' OR status = 'CONTACTED' OR status = 'INTERESTED' ORDER BY RANDOM() LIMIT 1")
    suspend fun getRandomActiveProspect(): Prospect?

    @Query("SELECT * FROM prospects WHERE status NOT IN ('WON', 'LOST', 'NOT_INTERESTED') ORDER BY lastContactDate ASC LIMIT :limit")
    suspend fun getProspectsNeedingFollowUp(limit: Int = 5): List<Prospect>

    @Query("SELECT * FROM prospects WHERE businessType = :businessType ORDER BY status, lastContactDate DESC")
    fun getProspectsByType(businessType: String): Flow<List<Prospect>>

    @Query("UPDATE prospects SET status = :status, lastContactDate = :date, callAttempts = callAttempts + 1 WHERE id = :id")
    suspend fun logCallAttempt(id: Long, status: ProspectStatus, date: Long)

    @Query("UPDATE prospects SET interestLevel = :level WHERE id = :id")
    suspend fun updateInterestLevel(id: Long, level: Int)

    @Query("SELECT COUNT(*) FROM prospects WHERE status NOT IN ('WON', 'LOST', 'NOT_INTERESTED')")
    suspend fun getActiveProspectCount(): Int

    @Query("SELECT COUNT(*) FROM prospects WHERE status = 'WON'")
    suspend fun getWonProspectCount(): Int

    @Query("SELECT DISTINCT businessType FROM prospects ORDER BY businessType")
    suspend fun getAllBusinessTypes(): List<String>
}
