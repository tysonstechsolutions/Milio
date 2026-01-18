package com.tyson.milio.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import dagger.hilt.android.AndroidEntryPoint
import java.util.concurrent.TimeUnit
import javax.inject.Inject

private const val TAG = "NotificationReceiver"

@AndroidEntryPoint
class NotificationActionReceiver : BroadcastReceiver() {

    @Inject
    lateinit var notificationHelper: NotificationHelper

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            NotificationHelper.ACTION_MEDICATION_TAKEN -> {
                Log.d(TAG, "Medication marked as taken from notification")
                notificationHelper.cancelMedicationReminder()
                // TODO: Update medication log in database
            }

            NotificationHelper.ACTION_MEDICATION_SNOOZE -> {
                Log.d(TAG, "Medication reminder snoozed for 10 minutes")
                notificationHelper.cancelMedicationReminder()

                // Schedule a new reminder in 10 minutes
                val snoozeWork = OneTimeWorkRequestBuilder<MedicationReminderWorker>()
                    .setInitialDelay(10, TimeUnit.MINUTES)
                    .build()
                WorkManager.getInstance(context).enqueue(snoozeWork)
            }
        }
    }
}
