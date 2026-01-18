package com.tyson.milio.data.dao

import androidx.room.*
import com.tyson.milio.data.entities.QuickWin
import com.tyson.milio.data.entities.TaskCategory
import kotlinx.coroutines.flow.Flow

@Dao
interface QuickWinDao {
    @Query("SELECT * FROM quick_wins WHERE isAvailable = 1 ORDER BY RANDOM() LIMIT 1")
    suspend fun getRandomQuickWin(): QuickWin?

    @Query("SELECT * FROM quick_wins WHERE isAvailable = 1 AND category = :category ORDER BY RANDOM() LIMIT 1")
    suspend fun getRandomQuickWinByCategory(category: TaskCategory): QuickWin?

    @Query("SELECT * FROM quick_wins ORDER BY category, title")
    fun getAllQuickWins(): Flow<List<QuickWin>>

    @Query("SELECT COUNT(*) FROM quick_wins")
    suspend fun getCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(quickWin: QuickWin): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(quickWins: List<QuickWin>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnore(quickWins: List<QuickWin>)

    @Update
    suspend fun update(quickWin: QuickWin)

    @Query("UPDATE quick_wins SET lastUsed = :timestamp WHERE id = :id")
    suspend fun markUsed(id: Long, timestamp: Long)

    @Query("UPDATE quick_wins SET isAvailable = 1")
    suspend fun resetAllAvailability()

    @Delete
    suspend fun delete(quickWin: QuickWin)
}
