package com.tyson.milio.data.backup

import android.content.Context
import android.net.Uri
import android.util.Log
import com.tyson.milio.data.MilioDatabase
import com.tyson.milio.data.entities.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.BufferedReader
import java.io.InputStreamReader
import java.text.SimpleDateFormat
import java.util.*
import javax.inject.Inject
import javax.inject.Singleton

private const val TAG = "BackupManager"

/**
 * Manages data backup and restore functionality.
 * Exports all user data to JSON format and imports from backup files.
 */
@Singleton
class BackupManager @Inject constructor(
    private val context: Context,
    private val database: MilioDatabase
) {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    /**
     * Exports all data to a JSON string.
     */
    suspend fun exportToJson(): String = withContext(Dispatchers.IO) {
        val backup = MilioBackup(
            version = BACKUP_VERSION,
            exportDate = System.currentTimeMillis(),
            tasks = database.taskDao().getAllTasks().first(),
            scheduleBlocks = database.scheduleBlockDao().getAllBlocks().first(),
            workShifts = database.workShiftDao().getAllShifts().first(),
            streaks = database.streakDao().getAllStreaks().first(),
            quickWins = database.quickWinDao().getAllQuickWins().first(),
            cleaningTasks = database.cleaningTaskDao().getAllTasks().first(),
            energyLogs = database.energyLogDao().getAllLogs().first(),
            medicationLogs = database.medicationDao().getRecentLogs().first()
        )
        json.encodeToString(backup)
    }

    /**
     * Exports data to a file via ContentResolver (for SAF).
     */
    suspend fun exportToFile(uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        try {
            val jsonData = exportToJson()
            context.contentResolver.openOutputStream(uri)?.use { outputStream ->
                outputStream.write(jsonData.toByteArray())
            }

            val dateFormat = SimpleDateFormat("yyyy-MM-dd_HH-mm", Locale.US)
            val fileName = "milio_backup_${dateFormat.format(Date())}.json"

            Log.d(TAG, "Backup exported successfully: $fileName")
            Result.success(fileName)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to export backup", e)
            Result.failure(e)
        }
    }

    /**
     * Imports data from a JSON string.
     */
    suspend fun importFromJson(jsonString: String): Result<ImportStats> = withContext(Dispatchers.IO) {
        try {
            val backup = json.decodeFromString<MilioBackup>(jsonString)

            // Validate version
            if (backup.version > BACKUP_VERSION) {
                return@withContext Result.failure(
                    IllegalStateException("Backup version ${backup.version} is newer than app version $BACKUP_VERSION")
                )
            }

            var tasksImported = 0
            var blocksImported = 0
            var shiftsImported = 0
            var streaksImported = 0
            var quickWinsImported = 0
            var cleaningTasksImported = 0
            var energyLogsImported = 0
            var medicationsImported = 0

            // Import tasks
            backup.tasks.forEach { task ->
                try {
                    database.taskDao().insert(task.copy(id = 0))
                    tasksImported++
                } catch (e: Exception) {
                    Log.w(TAG, "Skipping duplicate task: ${task.title}")
                }
            }

            // Import schedule blocks
            backup.scheduleBlocks.forEach { block ->
                try {
                    database.scheduleBlockDao().insert(block.copy(id = 0))
                    blocksImported++
                } catch (e: Exception) {
                    Log.w(TAG, "Skipping duplicate block: ${block.title}")
                }
            }

            // Import work shifts
            backup.workShifts.forEach { shift ->
                try {
                    database.workShiftDao().insert(shift.copy(id = 0))
                    shiftsImported++
                } catch (e: Exception) {
                    Log.w(TAG, "Skipping duplicate shift")
                }
            }

            // Import streaks (replace existing)
            backup.streaks.forEach { streak ->
                try {
                    database.streakDao().insertOrUpdate(streak)
                    streaksImported++
                } catch (e: Exception) {
                    Log.w(TAG, "Failed to import streak: ${streak.habitName}")
                }
            }

            // Import quick wins
            backup.quickWins.forEach { quickWin ->
                try {
                    database.quickWinDao().insert(quickWin.copy(id = 0))
                    quickWinsImported++
                } catch (e: Exception) {
                    Log.w(TAG, "Skipping duplicate quick win: ${quickWin.title}")
                }
            }

            // Import cleaning tasks
            backup.cleaningTasks.forEach { task ->
                try {
                    database.cleaningTaskDao().insert(task.copy(id = 0))
                    cleaningTasksImported++
                } catch (e: Exception) {
                    Log.w(TAG, "Skipping duplicate cleaning task: ${task.taskDescription}")
                }
            }

            // Import energy logs
            backup.energyLogs.forEach { log ->
                try {
                    database.energyLogDao().insert(log.copy(id = 0))
                    energyLogsImported++
                } catch (e: Exception) {
                    Log.w(TAG, "Skipping duplicate energy log")
                }
            }

            // Import medication logs
            backup.medicationLogs.forEach { log ->
                try {
                    database.medicationDao().insertLog(log.copy(id = 0))
                    medicationsImported++
                } catch (e: Exception) {
                    Log.w(TAG, "Skipping duplicate medication log")
                }
            }

            val stats = ImportStats(
                tasksImported = tasksImported,
                blocksImported = blocksImported,
                shiftsImported = shiftsImported,
                streaksImported = streaksImported,
                quickWinsImported = quickWinsImported,
                cleaningTasksImported = cleaningTasksImported,
                energyLogsImported = energyLogsImported,
                medicationsImported = medicationsImported
            )

            Log.d(TAG, "Backup imported: $stats")
            Result.success(stats)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to import backup", e)
            Result.failure(e)
        }
    }

    /**
     * Imports data from a file via ContentResolver (for SAF).
     */
    suspend fun importFromFile(uri: Uri): Result<ImportStats> = withContext(Dispatchers.IO) {
        try {
            val jsonString = context.contentResolver.openInputStream(uri)?.use { inputStream ->
                BufferedReader(InputStreamReader(inputStream)).use { reader ->
                    reader.readText()
                }
            } ?: return@withContext Result.failure(IllegalStateException("Could not read file"))

            importFromJson(jsonString)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to read backup file", e)
            Result.failure(e)
        }
    }

    /**
     * Clears all data (use before restore for clean import).
     */
    suspend fun clearAllData() = withContext(Dispatchers.IO) {
        database.clearAllTables()
        Log.d(TAG, "All data cleared")
    }

    companion object {
        const val BACKUP_VERSION = 1
        const val BACKUP_MIME_TYPE = "application/json"
    }
}

/**
 * Complete backup data structure.
 */
@Serializable
data class MilioBackup(
    val version: Int,
    val exportDate: Long,
    val tasks: List<Task>,
    val scheduleBlocks: List<ScheduleBlock>,
    val workShifts: List<WorkShift>,
    val streaks: List<Streak>,
    val quickWins: List<QuickWin>,
    val cleaningTasks: List<CleaningTask>,
    val energyLogs: List<EnergyLog>,
    val medicationLogs: List<MedicationLog>
)

/**
 * Statistics about imported data.
 */
data class ImportStats(
    val tasksImported: Int,
    val blocksImported: Int,
    val shiftsImported: Int,
    val streaksImported: Int,
    val quickWinsImported: Int,
    val cleaningTasksImported: Int,
    val energyLogsImported: Int,
    val medicationsImported: Int
) {
    val totalImported: Int
        get() = tasksImported + blocksImported + shiftsImported + streaksImported +
                quickWinsImported + cleaningTasksImported + energyLogsImported + medicationsImported
}
