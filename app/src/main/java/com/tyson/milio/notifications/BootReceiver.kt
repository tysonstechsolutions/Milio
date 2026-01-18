package com.tyson.milio.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.work.*
import com.tyson.milio.data.repository.SettingsRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit
import javax.inject.Inject

private const val TAG = "BootReceiver"

/**
 * Receiver that reschedules notification workers after device reboot.
 * WorkManager persists its work across reboots, but we explicitly reschedule
 * to ensure medication reminders are set up correctly.
 */
@AndroidEntryPoint
class BootReceiver : BroadcastReceiver() {

    @Inject
    lateinit var settingsRepository: SettingsRepository

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) {
            return
        }

        Log.d(TAG, "Boot completed, rescheduling notifications")

        // Use goAsync() to get more time for coroutine work
        val pendingResult = goAsync()

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val settings = settingsRepository.settings.first()

                if (settings.medicationRemindersEnabled) {
                    scheduleMedicationReminder(context, settings.medicationReminderTime)
                }

                Log.d(TAG, "Notifications rescheduled successfully")
            } catch (e: Exception) {
                Log.e(TAG, "Error rescheduling notifications", e)
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun scheduleMedicationReminder(context: Context, reminderTime: String) {
        val workManager = WorkManager.getInstance(context)

        // Cancel existing work
        workManager.cancelUniqueWork(MedicationReminderWorker.WORK_NAME)

        // Calculate initial delay
        val initialDelay = MedicationReminderWorker.calculateInitialDelay(reminderTime)

        val workRequest = PeriodicWorkRequestBuilder<MedicationReminderWorker>(
            1, TimeUnit.DAYS
        )
            .setInitialDelay(initialDelay, TimeUnit.MILLISECONDS)
            .setConstraints(
                Constraints.Builder()
                    .setRequiresBatteryNotLow(false)
                    .build()
            )
            .addTag(MedicationReminderWorker.TAG)
            .build()

        workManager.enqueueUniquePeriodicWork(
            MedicationReminderWorker.WORK_NAME,
            ExistingPeriodicWorkPolicy.REPLACE,
            workRequest
        )

        Log.d(TAG, "Medication reminder scheduled for $reminderTime")
    }
}
