package com.tyson.milio.notifications

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.tyson.milio.MainActivity
import com.tyson.milio.MilioApplication
import com.tyson.milio.R
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NotificationHelper @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val notificationManager = NotificationManagerCompat.from(context)

    fun showMedicationReminder() {
        if (!hasNotificationPermission()) return

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            context, 0, intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val notification = NotificationCompat.Builder(context, MilioApplication.CHANNEL_MEDICATION)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Medication Reminder")
            .setContentText("Time to take your daily medication!")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .addAction(
                R.drawable.ic_launcher_foreground,
                "Mark Taken",
                createActionPendingIntent(ACTION_MEDICATION_TAKEN)
            )
            .addAction(
                R.drawable.ic_launcher_foreground,
                "Snooze 10min",
                createActionPendingIntent(ACTION_MEDICATION_SNOOZE)
            )
            .build()

        notificationManager.notify(NOTIFICATION_ID_MEDICATION, notification)
    }

    fun showScheduleReminder(blockTitle: String, startTime: String) {
        if (!hasNotificationPermission()) return

        val intent = Intent(context, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            context, 0, intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val notification = NotificationCompat.Builder(context, MilioApplication.CHANNEL_SCHEDULE)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Upcoming: $blockTitle")
            .setContentText("Starting at $startTime")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        notificationManager.notify(NOTIFICATION_ID_SCHEDULE, notification)
    }

    fun showStreakAlert(habitName: String, currentStreak: Int) {
        if (!hasNotificationPermission()) return

        val intent = Intent(context, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            context, 0, intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val notification = NotificationCompat.Builder(context, MilioApplication.CHANNEL_STREAKS)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Keep Your Streak! 🔥")
            .setContentText("Your $habitName streak is at $currentStreak days. Don't break it!")
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        notificationManager.notify(NOTIFICATION_ID_STREAK, notification)
    }

    fun cancelMedicationReminder() {
        notificationManager.cancel(NOTIFICATION_ID_MEDICATION)
    }

    private fun hasNotificationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    private fun createActionPendingIntent(action: String): PendingIntent {
        val intent = Intent(context, NotificationActionReceiver::class.java).apply {
            this.action = action
        }
        return PendingIntent.getBroadcast(
            context,
            action.hashCode(),
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
    }

    companion object {
        const val NOTIFICATION_ID_MEDICATION = 1001
        const val NOTIFICATION_ID_SCHEDULE = 1002
        const val NOTIFICATION_ID_STREAK = 1003

        const val ACTION_MEDICATION_TAKEN = "com.tyson.milio.MEDICATION_TAKEN"
        const val ACTION_MEDICATION_SNOOZE = "com.tyson.milio.MEDICATION_SNOOZE"
    }
}
