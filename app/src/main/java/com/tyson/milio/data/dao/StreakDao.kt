package com.tyson.milio.data.dao

import androidx.room.*
import com.tyson.milio.data.entities.Streak
import kotlinx.coroutines.flow.Flow

@Dao
interface StreakDao {
    @Query("SELECT * FROM streaks ORDER BY currentStreak DESC")
    fun getAllStreaks(): Flow<List<Streak>>

    @Query("SELECT * FROM streaks WHERE habitName = :habitName")
    suspend fun getStreak(habitName: String): Streak?

    @Query("SELECT * FROM streaks WHERE habitName = :habitName")
    fun getStreakFlow(habitName: String): Flow<Streak?>

    @Query("SELECT COUNT(*) FROM streaks")
    suspend fun getCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(streak: Streak)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdate(streak: Streak)

    @Update
    suspend fun update(streak: Streak)

    @Query("UPDATE streaks SET currentStreak = currentStreak + 1, lastCompletedDate = :date, totalCompletions = totalCompletions + 1, longestStreak = MAX(longestStreak, currentStreak + 1) WHERE habitName = :habitName")
    suspend fun incrementStreak(habitName: String, date: Long)

    @Query("UPDATE streaks SET currentStreak = 0 WHERE habitName = :habitName")
    suspend fun resetStreak(habitName: String)

    /**
     * Smart streak update - increments if today, resets if missed a day
     */
    @Transaction
    suspend fun updateStreak(habitName: String, date: Long) {
        val streak = getStreak(habitName) ?: return
        val lastDate = streak.lastCompletedDate ?: 0L
        val oneDayMs = 24 * 60 * 60 * 1000L

        when {
            // Same day - already logged
            lastDate / oneDayMs == date / oneDayMs -> return
            // Consecutive day - increment
            (date - lastDate) < 2 * oneDayMs -> incrementStreak(habitName, date)
            // Missed a day - reset and start over
            else -> {
                resetStreak(habitName)
                incrementStreak(habitName, date)
            }
        }
    }
}
