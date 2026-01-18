package com.tyson.milio

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import android.util.Log
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.tyson.milio.core.Constants
import com.tyson.milio.notifications.MedicationReminderWorker
import com.tyson.milio.services.LifeAutopilotService
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

private const val TAG = "MilioApplication"

@HiltAndroidApp
class MilioApplication : Application(), Configuration.Provider {

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    @Inject
    lateinit var lifeAutopilot: LifeAutopilotService

    override fun onCreate() {
        super.onCreate()
        createNotificationChannels()
        scheduleMedicationReminder()
        initializeLifeAutopilot()
        Log.i(TAG, "Milio initialized")
    }

    private fun initializeLifeAutopilot() {
        lifeAutopilot.initializeAllSystems()
        Log.i(TAG, "Life Autopilot initialized - all automation systems active")
    }

    private fun scheduleMedicationReminder() {
        // Parse reminder time from Constants (e.g., "08:30")
        val timeParts = Constants.Medication.DEFAULT_REMINDER_TIME.split(":")
        val hour = timeParts.getOrNull(0)?.toIntOrNull() ?: 8
        val minute = timeParts.getOrNull(1)?.toIntOrNull() ?: 30

        MedicationReminderWorker.scheduleDailyReminder(this, hour, minute)
        Log.d(TAG, "Scheduled medication reminder for $hour:$minute")
    }

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val notificationManager = getSystemService(NotificationManager::class.java)

            // Medication reminder channel
            val medicationChannel = NotificationChannel(
                CHANNEL_MEDICATION,
                "Medication Reminders",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Daily medication reminders"
                enableVibration(true)
            }

            // Schedule reminder channel
            val scheduleChannel = NotificationChannel(
                CHANNEL_SCHEDULE,
                "Schedule Reminders",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Schedule block notifications"
            }

            // Streak alerts channel
            val streakChannel = NotificationChannel(
                CHANNEL_STREAKS,
                "Streak Alerts",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Keep your streaks going!"
            }

            notificationManager.createNotificationChannels(
                listOf(medicationChannel, scheduleChannel, streakChannel)
            )
        }
    }

    companion object {
        const val CHANNEL_MEDICATION = "medication_reminders"
        const val CHANNEL_SCHEDULE = "schedule_reminders"
        const val CHANNEL_STREAKS = "streak_alerts"
    }
}
