package com.tyson.milio.data.dao

import androidx.room.*
import com.tyson.milio.data.entities.*
import kotlinx.coroutines.flow.Flow

@Dao
interface LifeAutopilotDao {

    // ==================== ROUTINES ====================

    @Query("SELECT * FROM routine_steps WHERE routineType = :type AND isActive = 1 ORDER BY orderIndex")
    fun getRoutineSteps(type: RoutineType): Flow<List<RoutineStep>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRoutineStep(step: RoutineStep)

    @Query("SELECT * FROM routine_completions WHERE date = :date")
    suspend fun getCompletionsForDate(date: Long): List<RoutineCompletion>

    @Insert
    suspend fun insertRoutineCompletion(completion: RoutineCompletion)

    @Query("DELETE FROM routine_completions WHERE date < :beforeDate")
    suspend fun cleanOldCompletions(beforeDate: Long)

    // ==================== MEDICATIONS ====================

    @Query("SELECT * FROM medications WHERE isActive = 1")
    fun getActiveMedications(): Flow<List<Medication>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMedication(medication: Medication)

    @Update
    suspend fun updateMedication(medication: Medication)

    @Delete
    suspend fun deleteMedication(medication: Medication)

    @Query("SELECT * FROM medication_logs WHERE medicationName = :medicationName AND scheduledTime >= :startDate ORDER BY scheduledTime DESC")
    fun getMedicationLogs(medicationName: String, startDate: Long): Flow<List<MedicationLog>>

    @Query("SELECT * FROM medication_logs WHERE scheduledTime >= :date AND status = 'PENDING'")
    suspend fun getPendingMedicationLogs(date: Long): List<MedicationLog>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMedicationLog(log: MedicationLog)

    @Update
    suspend fun updateMedicationLog(log: MedicationLog)

    @Query("UPDATE medication_logs SET status = 'TAKEN', actionTime = :time WHERE id = :logId")
    suspend fun markMedicationTaken(logId: Long, time: Long = System.currentTimeMillis())

    @Query("UPDATE medication_logs SET status = 'MISSED' WHERE id = :logId")
    suspend fun markMedicationMissed(logId: Long)

    // ==================== WORK SHIFTS ====================

    @Query("SELECT * FROM work_shifts ORDER BY startTime DESC LIMIT :limit")
    fun getRecentWorkShifts(limit: Int = 30): Flow<List<WorkShift>>

    @Query("SELECT * FROM work_shifts WHERE endTime IS NULL LIMIT 1")
    suspend fun getActiveWorkShift(): WorkShift?

    @Insert
    suspend fun insertWorkShift(shift: WorkShift): Long

    @Update
    suspend fun updateWorkShift(shift: WorkShift)

    @Query("UPDATE work_shifts SET endTime = :endTime, actualEarnings = :earnings WHERE id = :shiftId")
    suspend fun endWorkShift(shiftId: Long, endTime: Long, earnings: Double?)

    @Query("SELECT SUM(actualEarnings) FROM work_shifts WHERE startTime >= :startDate")
    suspend fun getWorkEarningsSince(startDate: Long): Double?

    @Query("SELECT SUM(actualEarnings) FROM work_shifts WHERE startTime >= :startOfMonth AND startTime < :endOfMonth")
    suspend fun getWorkEarningsForMonth(startOfMonth: Long, endOfMonth: Long): Double?

    // ==================== CLEANING MICRO-TASKS ====================

    @Query("SELECT * FROM cleaning_micro_tasks WHERE isActive = 1 ORDER BY room, orderIndex")
    fun getAllCleaningMicroTasks(): Flow<List<CleaningMicroTask>>

    @Query("SELECT * FROM cleaning_micro_tasks WHERE isActive = 1 AND room = :room ORDER BY orderIndex")
    fun getCleaningMicroTasksForRoom(room: String): Flow<List<CleaningMicroTask>>

    @Query("SELECT DISTINCT room FROM cleaning_micro_tasks WHERE isActive = 1")
    fun getCleaningRooms(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCleaningMicroTask(task: CleaningMicroTask)

    @Update
    suspend fun updateCleaningMicroTask(task: CleaningMicroTask)

    @Query("UPDATE cleaning_micro_tasks SET lastCompleted = :time WHERE id = :taskId")
    suspend fun markCleaningMicroTaskCompleted(taskId: Long, time: Long = System.currentTimeMillis())

    @Query("""
        SELECT * FROM cleaning_micro_tasks
        WHERE isActive = 1
        AND (lastCompleted IS NULL OR
            (frequency = 'DAILY' AND lastCompleted < :oneDayAgo) OR
            (frequency = 'EVERY_OTHER_DAY' AND lastCompleted < :twoDaysAgo) OR
            (frequency = 'WEEKLY' AND lastCompleted < :oneWeekAgo) OR
            (frequency = 'BIWEEKLY' AND lastCompleted < :twoWeeksAgo) OR
            (frequency = 'MONTHLY' AND lastCompleted < :oneMonthAgo))
        ORDER BY room, orderIndex
        LIMIT :limit
    """)
    suspend fun getDueCleaningTasks(
        oneDayAgo: Long,
        twoDaysAgo: Long,
        oneWeekAgo: Long,
        twoWeeksAgo: Long,
        oneMonthAgo: Long,
        limit: Int = 5
    ): List<CleaningMicroTask>

    // ==================== BUSINESS FOLLOW-UPS ====================

    @Query("SELECT * FROM business_followups WHERE status NOT IN ('WON', 'LOST') ORDER BY priority DESC, nextFollowUpDate")
    fun getActiveFollowUps(): Flow<List<BusinessFollowUp>>

    @Query("SELECT * FROM business_followups WHERE nextFollowUpDate <= :today AND status = 'PENDING' ORDER BY priority DESC")
    suspend fun getDueFollowUps(today: Long): List<BusinessFollowUp>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFollowUp(followUp: BusinessFollowUp)

    @Update
    suspend fun updateFollowUp(followUp: BusinessFollowUp)

    @Query("UPDATE business_followups SET lastContactDate = :date, timesContacted = timesContacted + 1, nextFollowUpDate = :nextDate, status = 'CONTACTED' WHERE id = :id")
    suspend fun recordFollowUpContact(id: Long, date: Long, nextDate: Long)

    // ==================== RELATIONSHIP CHECK-INS ====================

    @Query("SELECT * FROM relationship_checkins ORDER BY isImportant DESC, nextCheckInDate")
    fun getAllCheckIns(): Flow<List<RelationshipCheckIn>>

    @Query("SELECT * FROM relationship_checkins WHERE nextCheckInDate <= :today ORDER BY isImportant DESC")
    suspend fun getDueCheckIns(today: Long): List<RelationshipCheckIn>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCheckIn(checkIn: RelationshipCheckIn)

    @Update
    suspend fun updateCheckIn(checkIn: RelationshipCheckIn)

    @Query("UPDATE relationship_checkins SET lastContactDate = :date, nextCheckInDate = :nextDate WHERE id = :id")
    suspend fun recordCheckInContact(id: Long, date: Long, nextDate: Long)

    // ==================== MAINTENANCE ====================

    @Query("SELECT * FROM maintenance_reminders WHERE isActive = 1 ORDER BY priority DESC, nextDueDate")
    fun getAllMaintenanceReminders(): Flow<List<MaintenanceReminder>>

    @Query("SELECT * FROM maintenance_reminders WHERE isActive = 1 AND (nextDueDate <= :soon OR nextDueMileage <= :currentMileage) ORDER BY priority DESC")
    suspend fun getDueMaintenanceReminders(soon: Long, currentMileage: Double = 999999.0): List<MaintenanceReminder>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMaintenanceReminder(reminder: MaintenanceReminder)

    @Update
    suspend fun updateMaintenanceReminder(reminder: MaintenanceReminder)

    @Query("UPDATE maintenance_reminders SET lastCompleted = :date, lastMileage = :mileage, nextDueDate = :nextDate, nextDueMileage = :nextMileage WHERE id = :id")
    suspend fun completeMaintenanceReminder(id: Long, date: Long, mileage: Double?, nextDate: Long?, nextMileage: Double?)

    // ==================== HYDRATION ====================

    @Query("SELECT SUM(ouncesConsumed) FROM hydration_logs WHERE date >= :startOfDay AND date < :endOfDay")
    suspend fun getTodayHydration(startOfDay: Long, endOfDay: Long): Int?

    @Insert
    suspend fun insertHydrationLog(log: HydrationLog)

    // ==================== MEALS ====================

    @Query("SELECT * FROM meal_logs WHERE date >= :startOfDay AND date < :endOfDay ORDER BY date")
    suspend fun getTodayMeals(startOfDay: Long, endOfDay: Long): List<MealLog>

    @Insert
    suspend fun insertMealLog(log: MealLog)

    // ==================== LIFE STATS ====================

    @Query("SELECT * FROM life_stats WHERE id = 1")
    suspend fun getLifeStats(): LifeStats?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun updateLifeStats(stats: LifeStats)

    @Query("UPDATE life_stats SET currentStreak = currentStreak + 1, totalTasksCompleted = totalTasksCompleted + 1, lastActiveDate = :date WHERE id = 1")
    suspend fun incrementStreak(date: Long = System.currentTimeMillis())

    @Query("UPDATE life_stats SET currentStreak = 0 WHERE id = 1")
    suspend fun resetStreak()

    @Query("UPDATE life_stats SET longestStreak = currentStreak WHERE id = 1 AND currentStreak > longestStreak")
    suspend fun updateLongestStreak()
}
