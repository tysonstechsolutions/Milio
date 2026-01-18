package com.tyson.milio.data.dao

import androidx.room.*
import com.tyson.milio.data.entities.ScheduleBlock
import kotlinx.coroutines.flow.Flow

@Dao
interface ScheduleBlockDao {
    @Query("SELECT * FROM schedule_blocks WHERE dayOfWeek = :dayOfWeek OR dayOfWeek = -1 ORDER BY startTime")
    fun getBlocksForDay(dayOfWeek: Int): Flow<List<ScheduleBlock>>

    @Query("SELECT * FROM schedule_blocks ORDER BY dayOfWeek, startTime")
    fun getAllBlocks(): Flow<List<ScheduleBlock>>

    @Query("SELECT * FROM schedule_blocks WHERE id = :id")
    suspend fun getBlockById(id: Long): ScheduleBlock?

    @Query("SELECT * FROM schedule_blocks WHERE isGymDay = 1")
    fun getGymDayBlocks(): Flow<List<ScheduleBlock>>

    @Query("SELECT COUNT(*) FROM schedule_blocks")
    suspend fun getCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(block: ScheduleBlock): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(blocks: List<ScheduleBlock>)

    @Update
    suspend fun update(block: ScheduleBlock)

    @Delete
    suspend fun delete(block: ScheduleBlock)

    @Query("DELETE FROM schedule_blocks")
    suspend fun deleteAll()
}
