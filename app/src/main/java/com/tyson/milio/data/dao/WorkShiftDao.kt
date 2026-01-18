package com.tyson.milio.data.dao

import androidx.room.*
import com.tyson.milio.data.entities.WorkShift
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkShiftDao {
    @Query("SELECT * FROM work_shifts ORDER BY date DESC, startTime DESC")
    fun getAllShifts(): Flow<List<WorkShift>>

    @Query("SELECT * FROM work_shifts WHERE date = :date ORDER BY startTime DESC")
    fun getShiftsForDate(date: Long): Flow<List<WorkShift>>

    @Query("SELECT * FROM work_shifts WHERE date >= :startDate AND date <= :endDate ORDER BY date, startTime")
    fun getShiftsInRange(startDate: Long, endDate: Long): Flow<List<WorkShift>>

    @Query("SELECT SUM(hoursWorked) FROM work_shifts WHERE date = :date")
    fun getTotalHoursForDate(date: Long): Flow<Double?>

    @Query("SELECT SUM(estimatedEarnings) FROM work_shifts WHERE date = :date")
    fun getTotalEarningsForDate(date: Long): Flow<Double?>

    @Query("SELECT SUM(hoursWorked) FROM work_shifts WHERE date >= :startDate AND date <= :endDate")
    fun getTotalHoursInRange(startDate: Long, endDate: Long): Flow<Double?>

    @Query("SELECT SUM(hoursWorked) FROM work_shifts WHERE date >= :startDate AND date <= :endDate")
    suspend fun getTotalHoursForPeriod(startDate: Long, endDate: Long): Double?

    @Query("SELECT SUM(COALESCE(actualEarnings, estimatedEarnings)) FROM work_shifts WHERE date >= :startDate AND date <= :endDate")
    suspend fun getTotalEarningsForPeriod(startDate: Long, endDate: Long): Double?

    @Query("SELECT SUM(estimatedEarnings) FROM work_shifts WHERE date >= :startDate AND date <= :endDate")
    fun getTotalEarningsInRange(startDate: Long, endDate: Long): Flow<Double?>

    @Query("SELECT * FROM work_shifts WHERE endTime IS NULL LIMIT 1")
    fun getActiveShiftFlow(): Flow<WorkShift?>

    @Query("SELECT * FROM work_shifts WHERE endTime IS NULL LIMIT 1")
    suspend fun getActiveShift(): WorkShift?

    @Query("SELECT * FROM work_shifts WHERE id = :id")
    suspend fun getShiftById(id: Long): WorkShift?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(shift: WorkShift): Long

    @Update
    suspend fun update(shift: WorkShift)

    @Query("UPDATE work_shifts SET endTime = :endTime, hoursWorked = :hours, estimatedEarnings = :earnings WHERE id = :id")
    suspend fun endShift(id: Long, endTime: Long, hours: Double, earnings: Double)

    @Query("UPDATE work_shifts SET actualEarnings = :earnings WHERE id = :id")
    suspend fun updateActualEarnings(id: Long, earnings: Double)

    @Delete
    suspend fun delete(shift: WorkShift)
}
