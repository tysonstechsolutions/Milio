package com.tyson.milio.data.repository

import android.util.Log
import com.tyson.milio.core.Constants
import com.tyson.milio.data.MilioDatabase
import com.tyson.milio.data.entities.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.util.Calendar

private const val TAG = "MilioRepository"

/**
 * Repository class that abstracts access to data sources.
 * Provides a clean API for data access to the rest of the application.
 */
class MilioRepository(private val database: MilioDatabase) {

    // Task operations
    fun getTasksForDate(date: Long): Flow<List<Task>> =
        database.taskDao().getTasksForDate(date)
            .catch { e ->
                Log.e(TAG, "Error getting tasks for date: $date", e)
                emit(emptyList())
            }

    fun getTasksForDateByStatus(date: Long, status: TaskStatus): Flow<List<Task>> =
        database.taskDao().getTasksForDateByStatus(date, status)
            .catch { e ->
                Log.e(TAG, "Error getting tasks by status", e)
                emit(emptyList())
            }

    suspend fun getTaskById(id: Long): Task? = runCatching {
        database.taskDao().getTaskById(id)
    }.getOrElse { e ->
        Log.e(TAG, "Error getting task by id: $id", e)
        null
    }

    suspend fun insertTask(task: Task): Long = runCatching {
        database.taskDao().insert(task)
    }.getOrElse { e ->
        Log.e(TAG, "Error inserting task", e)
        -1L
    }

    suspend fun updateTask(task: Task) = runCatching {
        database.taskDao().update(task)
    }.onFailure { e ->
        Log.e(TAG, "Error updating task", e)
    }

    suspend fun updateTaskStatus(id: Long, status: TaskStatus, completedAt: Long? = null) = runCatching {
        database.taskDao().updateStatus(id, status, completedAt)
    }.onFailure { e ->
        Log.e(TAG, "Error updating task status", e)
    }

    suspend fun deleteTask(id: Long) = runCatching {
        database.taskDao().deleteById(id)
    }.onFailure { e ->
        Log.e(TAG, "Error deleting task: $id", e)
    }

    // Schedule Block operations
    fun getScheduleBlocksForDay(dayOfWeek: Int): Flow<List<ScheduleBlock>> =
        database.scheduleBlockDao().getBlocksForDay(dayOfWeek)
            .catch { e ->
                Log.e(TAG, "Error getting schedule blocks for day: $dayOfWeek", e)
                emit(emptyList())
            }

    fun getAllScheduleBlocks(): Flow<List<ScheduleBlock>> =
        database.scheduleBlockDao().getAllBlocks()
            .catch { e ->
                Log.e(TAG, "Error getting all schedule blocks", e)
                emit(emptyList())
            }

    suspend fun insertScheduleBlock(block: ScheduleBlock): Long = runCatching {
        database.scheduleBlockDao().insert(block)
    }.getOrElse { e ->
        Log.e(TAG, "Error inserting schedule block", e)
        -1L
    }

    suspend fun updateScheduleBlock(block: ScheduleBlock) = runCatching {
        database.scheduleBlockDao().update(block)
    }.onFailure { e ->
        Log.e(TAG, "Error updating schedule block", e)
    }

    // Medication operations
    fun getTodaysMedicationLog(): Flow<MedicationLog?> {
        val (startOfDay, endOfDay) = getTodayDateRange()
        return database.medicationDao().getTodaysMedicationLog(startOfDay, endOfDay)
            .catch { e ->
                Log.e(TAG, "Error getting today's medication log", e)
                emit(null)
            }
    }

    fun getMedicationSchedule(): Flow<MedicationSchedule?> =
        database.medicationDao().getSchedule()
            .catch { e ->
                Log.e(TAG, "Error getting medication schedule", e)
                emit(null)
            }

    suspend fun logMedicationTaken(logId: Long) = runCatching {
        database.medicationDao().updateLogStatus(logId, MedicationStatus.TAKEN, System.currentTimeMillis())
        database.medicationDao().decrementPillCount()
        database.streakDao().incrementStreak(Constants.Habits.MEDICATION, System.currentTimeMillis())
    }.onFailure { e ->
        Log.e(TAG, "Error logging medication taken", e)
    }

    suspend fun logMedicationSkipped(logId: Long) = runCatching {
        database.medicationDao().updateLogStatus(logId, MedicationStatus.SKIPPED, System.currentTimeMillis())
        database.streakDao().resetStreak(Constants.Habits.MEDICATION)
    }.onFailure { e ->
        Log.e(TAG, "Error logging medication skipped", e)
    }

    suspend fun getTodaysMedicationStatus(): MedicationLog? {
        val (startOfDay, endOfDay) = getTodayDateRange()
        return try {
            database.medicationDao().getTodaysMedicationLogSync(startOfDay, endOfDay)
        } catch (e: Exception) {
            Log.e(TAG, "Error getting today's medication status", e)
            null
        }
    }

    // Pending Tasks (for dynamic scheduler)
    fun getPendingTasks(): Flow<List<Task>> =
        database.taskDao().getPendingTasks()
            .catch { e ->
                Log.e(TAG, "Error getting pending tasks", e)
                emit(emptyList())
            }

    fun getOverdueTasks(): Flow<List<Task>> =
        database.taskDao().getOverdueTasks(getTodayDateMillis())
            .catch { e ->
                Log.e(TAG, "Error getting overdue tasks", e)
                emit(emptyList())
            }

    // Work Shift operations
    fun getShiftsForDate(date: Long): Flow<List<WorkShift>> =
        database.workShiftDao().getShiftsForDate(date)
            .catch { e ->
                Log.e(TAG, "Error getting shifts for date", e)
                emit(emptyList())
            }

    fun getTotalHoursForDate(date: Long): Flow<Double?> =
        database.workShiftDao().getTotalHoursForDate(date)
            .catch { e ->
                Log.e(TAG, "Error getting total hours for date", e)
                emit(null)
            }

    fun getTotalEarningsForDate(date: Long): Flow<Double?> =
        database.workShiftDao().getTotalEarningsForDate(date)
            .catch { e ->
                Log.e(TAG, "Error getting total earnings for date", e)
                emit(null)
            }

    fun getActiveShift(): Flow<WorkShift?> =
        database.workShiftDao().getActiveShiftFlow()
            .catch { e ->
                Log.e(TAG, "Error getting active shift", e)
                emit(null)
            }

    suspend fun startWorkShift(): Long = runCatching {
        val now = System.currentTimeMillis()
        val date = getTodayDateMillis()

        database.workShiftDao().insert(
            WorkShift(date = date, startTime = now)
        )
    }.getOrElse { e ->
        Log.e(TAG, "Error starting work shift", e)
        -1L
    }

    suspend fun endWorkShift(shiftId: Long, hours: Double) = runCatching {
        val earnings = hours * Constants.Work.HOURLY_RATE
        database.workShiftDao().endShift(shiftId, System.currentTimeMillis(), hours, earnings)
    }.onFailure { e ->
        Log.e(TAG, "Error ending work shift", e)
    }

    /**
     * Calculate earnings for given hours at the configured hourly rate.
     */
    fun calculateEarnings(hours: Double): Double = hours * Constants.Work.HOURLY_RATE

    // Streak operations
    fun getAllStreaks(): Flow<List<Streak>> =
        database.streakDao().getAllStreaks()
            .catch { e ->
                Log.e(TAG, "Error getting all streaks", e)
                emit(emptyList())
            }

    fun getStreak(habitName: String): Flow<Streak?> =
        database.streakDao().getStreakFlow(habitName)
            .catch { e ->
                Log.e(TAG, "Error getting streak for: $habitName", e)
                emit(null)
            }

    suspend fun incrementStreak(habitName: String) = runCatching {
        database.streakDao().incrementStreak(habitName, System.currentTimeMillis())
    }.onFailure { e ->
        Log.e(TAG, "Error incrementing streak: $habitName", e)
    }

    // Quick Win operations
    suspend fun getRandomQuickWin(): QuickWin? = runCatching {
        database.quickWinDao().getRandomQuickWin()
    }.getOrElse { e ->
        Log.e(TAG, "Error getting random quick win", e)
        null
    }

    suspend fun getRandomQuickWinByCategory(category: TaskCategory): QuickWin? = runCatching {
        database.quickWinDao().getRandomQuickWinByCategory(category)
    }.getOrElse { e ->
        Log.e(TAG, "Error getting random quick win by category", e)
        null
    }

    fun getAllQuickWins(): Flow<List<QuickWin>> =
        database.quickWinDao().getAllQuickWins()
            .catch { e ->
                Log.e(TAG, "Error getting all quick wins", e)
                emit(emptyList())
            }

    suspend fun markQuickWinUsed(id: Long) = runCatching {
        database.quickWinDao().markUsed(id, System.currentTimeMillis())
    }.onFailure { e ->
        Log.e(TAG, "Error marking quick win as used", e)
    }

    // Energy Log operations
    suspend fun logEnergy(
        energyLevel: Int,
        mood: Int? = null,
        medicationTaken: Boolean? = null,
        hoursSlept: Double? = null,
        notes: String? = null
    ): Long {
        // Validate energy level
        val validatedEnergy = energyLevel.coerceIn(
            Constants.EnergyTracking.MIN_LEVEL,
            Constants.EnergyTracking.MAX_LEVEL
        )
        val validatedMood = mood?.coerceIn(
            Constants.EnergyTracking.MIN_LEVEL,
            Constants.EnergyTracking.MAX_LEVEL
        )

        return runCatching {
            database.energyLogDao().insert(
                EnergyLog(
                    timestamp = System.currentTimeMillis(),
                    energyLevel = validatedEnergy,
                    mood = validatedMood,
                    medicationTaken = medicationTaken,
                    hoursSlept = hoursSlept,
                    notes = notes
                )
            )
        }.getOrElse { e ->
            Log.e(TAG, "Error logging energy", e)
            -1L
        }
    }

    fun getRecentEnergyLogs(): Flow<List<EnergyLog>> =
        database.energyLogDao().getRecentLogs()
            .catch { e ->
                Log.e(TAG, "Error getting recent energy logs", e)
                emit(emptyList())
            }

    // Cleaning Task operations
    fun getCleaningTasksForDay(dayOfWeek: Int): Flow<List<CleaningTask>> =
        database.cleaningTaskDao().getTasksForDay(dayOfWeek)
            .catch { e ->
                Log.e(TAG, "Error getting cleaning tasks for day", e)
                emit(emptyList())
            }

    suspend fun markCleaningTaskCompleted(id: Long) = runCatching {
        database.cleaningTaskDao().markCompleted(id, System.currentTimeMillis())
    }.onFailure { e ->
        Log.e(TAG, "Error marking cleaning task completed", e)
    }

    // Utility functions
    fun getTodayDateMillis(): Long {
        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return calendar.timeInMillis
    }

    private fun getTodayDateRange(): Pair<Long, Long> {
        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val startOfDay = calendar.timeInMillis
        calendar.add(Calendar.DAY_OF_YEAR, 1)
        val endOfDay = calendar.timeInMillis
        return Pair(startOfDay, endOfDay)
    }

    fun getCurrentDayOfWeek(): Int {
        return Calendar.getInstance().get(Calendar.DAY_OF_WEEK) - 1 // Convert to 0-6 (Sun-Sat)
    }

    /**
     * Check if today is a gym day.
     */
    fun isGymDay(): Boolean = getCurrentDayOfWeek() in Constants.GymDays.GYM_DAYS

    // ==================== Ideas Operations ====================

    fun getAllIdeas(): Flow<List<MilioIdea>> =
        database.milioIdeaDao().getAllIdeas()
            .catch { e ->
                Log.e(TAG, "Error getting ideas", e)
                emit(emptyList())
            }

    fun getPendingIdeas(): Flow<List<MilioIdea>> =
        database.milioIdeaDao().getPendingIdeas()
            .catch { e ->
                Log.e(TAG, "Error getting pending ideas", e)
                emit(emptyList())
            }

    suspend fun insertIdea(idea: MilioIdea): Long = runCatching {
        database.milioIdeaDao().insert(idea)
    }.getOrElse { e ->
        Log.e(TAG, "Error inserting idea", e)
        -1L
    }

    suspend fun markIdeaAsImplemented(id: Long) = runCatching {
        database.milioIdeaDao().markAsImplemented(id)
    }.onFailure { e ->
        Log.e(TAG, "Error marking idea as implemented", e)
    }

    suspend fun deleteIdea(idea: MilioIdea) = runCatching {
        database.milioIdeaDao().delete(idea)
    }.onFailure { e ->
        Log.e(TAG, "Error deleting idea", e)
    }

    // ==================== Reading Operations ====================

    fun getCurrentlyReading(): Flow<List<Book>> =
        database.readingDao().getCurrentlyReading()
            .catch { e ->
                Log.e(TAG, "Error getting currently reading", e)
                emit(emptyList())
            }

    fun getAllBooks(): Flow<List<Book>> =
        database.readingDao().getAllBooks()
            .catch { e ->
                Log.e(TAG, "Error getting all books", e)
                emit(emptyList())
            }

    suspend fun getBookById(id: Long): Book? = runCatching {
        database.readingDao().getBookById(id)
    }.getOrElse { e ->
        Log.e(TAG, "Error getting book by id", e)
        null
    }

    suspend fun insertBook(book: Book): Long = runCatching {
        database.readingDao().insertBook(book)
    }.getOrElse { e ->
        Log.e(TAG, "Error inserting book", e)
        -1L
    }

    suspend fun updateBook(book: Book) = runCatching {
        database.readingDao().updateBook(book)
    }.onFailure { e ->
        Log.e(TAG, "Error updating book", e)
    }

    suspend fun insertReadingLog(log: ReadingLog): Long = runCatching {
        database.readingDao().insertLog(log)
    }.getOrElse { e ->
        Log.e(TAG, "Error inserting reading log", e)
        -1L
    }

    suspend fun getTotalPagesForDate(date: Long): Int? = runCatching {
        database.readingDao().getTotalPagesForDate(date)
    }.getOrElse { e ->
        Log.e(TAG, "Error getting total pages for date", e)
        null
    }

    fun getReadingGoal(): Flow<ReadingGoal?> =
        database.readingDao().getReadingGoal()
            .catch { e ->
                Log.e(TAG, "Error getting reading goal", e)
                emit(null)
            }

    suspend fun insertReadingGoal(goal: ReadingGoal) = runCatching {
        database.readingDao().insertGoal(goal)
    }.onFailure { e ->
        Log.e(TAG, "Error inserting reading goal", e)
    }

    suspend fun updateReadingStreak(date: Long) = runCatching {
        val goal = database.readingDao().getReadingGoal()
        // Simple streak update - in a real app you'd check for consecutive days
        database.readingDao().updateStreak(1, date)
    }.onFailure { e ->
        Log.e(TAG, "Error updating reading streak", e)
    }

    suspend fun incrementBooksFinished() = runCatching {
        database.readingDao().incrementBooksFinished()
    }.onFailure { e ->
        Log.e(TAG, "Error incrementing books finished", e)
    }
}
