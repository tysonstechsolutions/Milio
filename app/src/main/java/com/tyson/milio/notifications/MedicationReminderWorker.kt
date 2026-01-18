package com.tyson.milio.notifications

import android.content.Context
import android.util.Log
import androidx.hilt.work.HiltWorker
import androidx.work.*
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.util.*
import java.util.concurrent.TimeUnit

private const val TAG = "MedicationReminderWorker"

@HiltWorker
class MedicationReminderWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted workerParams: WorkerParameters,
    private val notificationHelper: NotificationHelper
) : CoroutineWorker(context, workerParams) {

    override suspend fun doWork(): Result {
        Log.d(TAG, "Medication reminder worker running")

        try {
            notificationHelper.showMedicationReminder()
            return Result.success()
        } catch (e: Exception) {
            Log.e(TAG, "Error showing medication reminder", e)
            return Result.failure()
        }
    }

    companion object {
        const val WORK_NAME = "medication_reminder"
        const val TAG = "MedicationReminderWorker"

        /**
         * Calculate initial delay in milliseconds until the given time (e.g. "08:30").
         */
        fun calculateInitialDelay(timeString: String): Long {
            val parts = timeString.split(":")
            val hour = parts.getOrNull(0)?.toIntOrNull() ?: 8
            val minute = parts.getOrNull(1)?.toIntOrNull() ?: 30

            val now = Calendar.getInstance()
            val targetTime = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, hour)
                set(Calendar.MINUTE, minute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)

                if (before(now)) {
                    add(Calendar.DAY_OF_YEAR, 1)
                }
            }

            return targetTime.timeInMillis - now.timeInMillis
        }

        fun scheduleDailyReminder(context: Context, hour: Int, minute: Int) {
            val now = Calendar.getInstance()
            val targetTime = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, hour)
                set(Calendar.MINUTE, minute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)

                // If time has passed today, schedule for tomorrow
                if (before(now)) {
                    add(Calendar.DAY_OF_YEAR, 1)
                }
            }

            val initialDelay = targetTime.timeInMillis - now.timeInMillis

            val constraints = Constraints.Builder()
                .setRequiresBatteryNotLow(false)
                .build()

            val dailyWorkRequest = PeriodicWorkRequestBuilder<MedicationReminderWorker>(
                1, TimeUnit.DAYS
            )
                .setConstraints(constraints)
                .setInitialDelay(initialDelay, TimeUnit.MILLISECONDS)
                .addTag(WORK_NAME)
                .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                dailyWorkRequest
            )

            Log.d(TAG, "Scheduled daily medication reminder for $hour:$minute (delay: ${initialDelay / 1000 / 60} minutes)")
        }

        fun cancelReminder(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
            Log.d(TAG, "Cancelled medication reminder")
        }
    }
}
