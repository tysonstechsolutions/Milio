package com.tyson.milio.data.dao

import androidx.room.*
import com.tyson.milio.data.entities.*
import kotlinx.coroutines.flow.Flow

@Dao
interface BodyDoublingDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(session: BodyDoublingSession): Long

    @Update
    suspend fun update(session: BodyDoublingSession)

    @Query("SELECT * FROM body_doubling_sessions WHERE isActive = 1 ORDER BY startTime DESC LIMIT 1")
    suspend fun getActiveSession(): BodyDoublingSession?

    @Query("SELECT * FROM body_doubling_sessions ORDER BY startTime DESC")
    fun getAllSessions(): Flow<List<BodyDoublingSession>>

    @Query("UPDATE body_doubling_sessions SET isActive = 0, endTime = :endTime WHERE id = :id")
    suspend fun endSession(id: Long, endTime: Long)

    @Query("UPDATE body_doubling_sessions SET checkInsCompleted = checkInsCompleted + 1 WHERE id = :id")
    suspend fun incrementCheckIn(id: Long)

    @Query("SELECT COUNT(*) FROM body_doubling_sessions")
    suspend fun getTotalSessions(): Int

    @Query("SELECT SUM(checkInsCompleted) FROM body_doubling_sessions")
    suspend fun getTotalCheckIns(): Int?
}

@Dao
interface PanicButtonDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(log: PanicButtonLog): Long

    @Update
    suspend fun update(log: PanicButtonLog)

    @Query("SELECT * FROM panic_button_logs ORDER BY timestamp DESC")
    fun getAllLogs(): Flow<List<PanicButtonLog>>

    @Query("SELECT * FROM panic_button_logs WHERE wasCompleted = 0 ORDER BY timestamp DESC LIMIT 1")
    suspend fun getActivePanicSession(): PanicButtonLog?

    @Query("UPDATE panic_button_logs SET wasCompleted = 1, completedAt = :completedAt WHERE id = :id")
    suspend fun markCompleted(id: Long, completedAt: Long)

    @Query("UPDATE panic_button_logs SET followUpSteps = followUpSteps + 1 WHERE id = :id")
    suspend fun incrementFollowUpSteps(id: Long)

    @Query("SELECT COUNT(*) FROM panic_button_logs WHERE wasCompleted = 1")
    suspend fun getCompletedPanicSessions(): Int

    @Query("SELECT COUNT(*) FROM panic_button_logs")
    suspend fun getTotalPanicSessions(): Int
}

@Dao
interface TimeWarningDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(log: TimeWarningLog): Long

    @Update
    suspend fun update(log: TimeWarningLog)

    @Query("SELECT * FROM time_warning_logs ORDER BY timestamp DESC")
    fun getAllLogs(): Flow<List<TimeWarningLog>>

    @Query("SELECT * FROM time_warning_logs WHERE timestamp >= :startDate ORDER BY timestamp DESC")
    fun getLogsAfterDate(startDate: Long): Flow<List<TimeWarningLog>>

    @Query("UPDATE time_warning_logs SET acknowledged = 1, acknowledgedAt = :acknowledgedAt WHERE id = :id")
    suspend fun acknowledge(id: Long, acknowledgedAt: Long)

    @Query("UPDATE time_warning_logs SET wasOnTime = :wasOnTime WHERE id = :id")
    suspend fun updateOnTimeStatus(id: Long, wasOnTime: Boolean)

    @Query("SELECT COUNT(*) FROM time_warning_logs WHERE wasOnTime = 1")
    suspend fun getOnTimeCount(): Int

    @Query("SELECT COUNT(*) FROM time_warning_logs WHERE wasOnTime IS NOT NULL")
    suspend fun getTotalTrackedTransitions(): Int
}

@Dao
interface HyperfocusAlertDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(alert: HyperfocusAlert): Long

    @Update
    suspend fun update(alert: HyperfocusAlert)

    @Query("SELECT * FROM hyperfocus_alerts ORDER BY timestamp DESC")
    fun getAllAlerts(): Flow<List<HyperfocusAlert>>

    @Query("UPDATE hyperfocus_alerts SET wasAcknowledged = 1 WHERE id = :id")
    suspend fun acknowledge(id: Long)

    @Query("UPDATE hyperfocus_alerts SET didTakeBreak = 1 WHERE id = :id")
    suspend fun markBreakTaken(id: Long)

    @Query("SELECT COUNT(*) FROM hyperfocus_alerts WHERE didTakeBreak = 1")
    suspend fun getBreaksTakenCount(): Int

    @Query("SELECT AVG(durationMinutes) FROM hyperfocus_alerts")
    suspend fun getAverageHyperfocusDuration(): Double?
}
