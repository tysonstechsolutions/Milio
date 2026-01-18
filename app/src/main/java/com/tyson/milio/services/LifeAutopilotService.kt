package com.tyson.milio.services

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.*
import com.tyson.milio.MainActivity
import com.tyson.milio.R
import com.tyson.milio.data.dao.BankingDao
import com.tyson.milio.data.dao.LifeAutopilotDao
import com.tyson.milio.data.entities.*
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import java.util.*
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

private const val TAG = "LifeAutopilot"

/**
 * Comprehensive Life Autopilot Service
 *
 * This is Tyson's personal life automation assistant.
 * It handles:
 * - Morning wake-up routines (step by step)
 * - Bedtime enforcement
 * - Medication reminders with persistent nagging
 * - Hydration reminders
 * - Meal reminders
 * - Cleaning micro-tasks (small, achievable steps)
 * - Work driving detection and logging
 * - Business follow-up reminders
 * - Relationship check-ins (call Mom, etc.)
 * - Car/home maintenance reminders
 * - Trash day alerts
 * - Gym day notifications
 */
@Singleton
class LifeAutopilotService @Inject constructor(
    @ApplicationContext private val context: Context,
    private val lifeDao: LifeAutopilotDao,
    private val bankingDao: BankingDao
) {
    companion object {
        // Notification channels
        const val CHANNEL_ROUTINE = "milio_routine"
        const val CHANNEL_MEDICATION = "milio_medication"
        const val CHANNEL_CLEANING = "milio_cleaning"
        const val CHANNEL_REMINDERS = "milio_reminders"
        const val CHANNEL_URGENT = "milio_urgent"

        // Notification IDs
        const val NOTIFY_MORNING = 1001
        const val NOTIFY_BEDTIME = 1002
        const val NOTIFY_MEDICATION = 1003
        const val NOTIFY_HYDRATION = 1004
        const val NOTIFY_MEAL = 1005
        const val NOTIFY_CLEANING = 1006
        const val NOTIFY_FOLLOWUP = 1007
        const val NOTIFY_CHECKIN = 1008
        const val NOTIFY_MAINTENANCE = 1009
        const val NOTIFY_WORK = 1010
        const val NOTIFY_GYM = 1011
        const val NOTIFY_TRASH = 1012

        // Work tags
        const val WORK_MORNING = "morning_routine"
        const val WORK_BEDTIME = "bedtime_routine"
        const val WORK_MEDICATION = "medication_check"
        const val WORK_HYDRATION = "hydration_reminder"
        const val WORK_MEAL = "meal_reminder"
        const val WORK_CLEANING = "cleaning_task"
        const val WORK_FOLLOWUP = "business_followup"
        const val WORK_CHECKIN = "relationship_checkin"
        const val WORK_MAINTENANCE = "maintenance_check"
        const val WORK_PROACTIVE = "proactive_check"
    }

    private val workManager = WorkManager.getInstance(context)

    /**
     * Initialize all autopilot systems
     */
    fun initializeAllSystems() {
        createNotificationChannels()
        scheduleMorningRoutine()
        scheduleBedtimeRoutine()
        scheduleMedicationChecks()
        scheduleHydrationReminders()
        scheduleMealReminders()
        scheduleCleaningTasks()
        scheduleBusinessFollowUps()
        scheduleRelationshipCheckIns()
        scheduleMaintenanceChecks()
        scheduleProactiveChecks()
        scheduleGymDays()
        scheduleTrashDay()
        Log.i(TAG, "All autopilot systems initialized")
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val notificationManager = context.getSystemService(NotificationManager::class.java)

            val channels = listOf(
                NotificationChannel(CHANNEL_ROUTINE, "Daily Routines", NotificationManager.IMPORTANCE_HIGH).apply {
                    description = "Morning and bedtime routine notifications"
                },
                NotificationChannel(CHANNEL_MEDICATION, "Medications", NotificationManager.IMPORTANCE_HIGH).apply {
                    description = "Medication reminders - important!"
                    enableVibration(true)
                },
                NotificationChannel(CHANNEL_CLEANING, "Cleaning Tasks", NotificationManager.IMPORTANCE_DEFAULT).apply {
                    description = "Small cleaning micro-tasks"
                },
                NotificationChannel(CHANNEL_REMINDERS, "General Reminders", NotificationManager.IMPORTANCE_DEFAULT).apply {
                    description = "Follow-ups, check-ins, maintenance"
                },
                NotificationChannel(CHANNEL_URGENT, "Urgent Alerts", NotificationManager.IMPORTANCE_HIGH).apply {
                    description = "Bills due, overdue tasks, urgent items"
                    enableVibration(true)
                }
            )

            channels.forEach { notificationManager.createNotificationChannel(it) }
        }
    }

    // ==================== MORNING ROUTINE ====================

    private fun scheduleMorningRoutine() {
        val morningTime = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 7)
            set(Calendar.MINUTE, 30)
            set(Calendar.SECOND, 0)
            if (before(Calendar.getInstance())) {
                add(Calendar.DAY_OF_MONTH, 1)
            }
        }

        val delay = morningTime.timeInMillis - System.currentTimeMillis()

        val request = PeriodicWorkRequestBuilder<MorningRoutineWorker>(1, TimeUnit.DAYS)
            .setInitialDelay(delay, TimeUnit.MILLISECONDS)
            .addTag(WORK_MORNING)
            .build()

        workManager.enqueueUniquePeriodicWork(
            WORK_MORNING,
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }

    suspend fun sendMorningRoutineStep(stepIndex: Int = 0) {
        val steps = lifeDao.getRoutineSteps(RoutineType.MORNING).first()
        if (stepIndex < steps.size) {
            val step = steps[stepIndex]
            sendNotification(
                channelId = CHANNEL_ROUTINE,
                notificationId = NOTIFY_MORNING + stepIndex,
                title = "Good morning! Step ${stepIndex + 1}/${steps.size}",
                message = "${step.name} (~${step.estimatedMinutes} min)\n${step.description}",
                priority = NotificationCompat.PRIORITY_HIGH
            )
        }
    }

    // ==================== BEDTIME ROUTINE ====================

    private fun scheduleBedtimeRoutine() {
        val bedtime = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 22) // 10 PM
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            if (before(Calendar.getInstance())) {
                add(Calendar.DAY_OF_MONTH, 1)
            }
        }

        val delay = bedtime.timeInMillis - System.currentTimeMillis()

        val request = PeriodicWorkRequestBuilder<BedtimeRoutineWorker>(1, TimeUnit.DAYS)
            .setInitialDelay(delay, TimeUnit.MILLISECONDS)
            .addTag(WORK_BEDTIME)
            .build()

        workManager.enqueueUniquePeriodicWork(
            WORK_BEDTIME,
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }

    suspend fun sendBedtimeReminder(nagLevel: Int = 0) {
        val messages = listOf(
            "Time to start winding down for bed!",
            "Hey Tyson, it's getting late. Start your bedtime routine.",
            "Seriously, you need to go to bed. Tomorrow you has goals!",
            "LAST WARNING: Go to bed NOW or tomorrow will suck."
        )

        val message = messages.getOrElse(nagLevel) { messages.last() }

        sendNotification(
            channelId = if (nagLevel >= 2) CHANNEL_URGENT else CHANNEL_ROUTINE,
            notificationId = NOTIFY_BEDTIME,
            title = if (nagLevel >= 2) "GO TO BED!" else "Bedtime",
            message = message,
            priority = if (nagLevel >= 2) NotificationCompat.PRIORITY_MAX else NotificationCompat.PRIORITY_HIGH
        )
    }

    // ==================== MEDICATION TRACKING ====================

    private fun scheduleMedicationChecks() {
        // Check every 15 minutes for medication reminders
        val request = PeriodicWorkRequestBuilder<MedicationCheckWorker>(15, TimeUnit.MINUTES)
            .addTag(WORK_MEDICATION)
            .build()

        workManager.enqueueUniquePeriodicWork(
            WORK_MEDICATION,
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }

    suspend fun checkMedications() {
        val startOfDay = getStartOfDay()
        val pendingLogs = lifeDao.getPendingMedicationLogs(startOfDay)

        for (log in pendingLogs) {
            sendNotification(
                channelId = CHANNEL_MEDICATION,
                notificationId = NOTIFY_MEDICATION + log.id.toInt(),
                title = "Medication Reminder",
                message = "Time to take your ${log.medicationName}",
                priority = NotificationCompat.PRIORITY_HIGH
            )
        }
    }

    suspend fun markMedicationTaken(logId: Long) {
        lifeDao.markMedicationTaken(logId)
        // Dismiss notification
        NotificationManagerCompat.from(context).cancel(NOTIFY_MEDICATION + logId.toInt())
    }

    // ==================== HYDRATION REMINDERS ====================

    private fun scheduleHydrationReminders() {
        // Remind every 2 hours during waking hours
        val request = PeriodicWorkRequestBuilder<HydrationReminderWorker>(2, TimeUnit.HOURS)
            .addTag(WORK_HYDRATION)
            .build()

        workManager.enqueueUniquePeriodicWork(
            WORK_HYDRATION,
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }

    suspend fun sendHydrationReminder() {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        if (hour < 8 || hour > 22) return // Don't remind at night

        val startOfDay = getStartOfDay()
        val endOfDay = startOfDay + 86400000L
        val consumed = lifeDao.getTodayHydration(startOfDay, endOfDay) ?: 0
        val goal = 64 // 64 oz goal

        if (consumed < goal) {
            val remaining = goal - consumed
            sendNotification(
                channelId = CHANNEL_REMINDERS,
                notificationId = NOTIFY_HYDRATION,
                title = "Drink Water!",
                message = "You've had ${consumed}oz today. Drink ${remaining}oz more to hit your goal!",
                priority = NotificationCompat.PRIORITY_DEFAULT
            )
        }
    }

    suspend fun logHydration(ounces: Int) {
        lifeDao.insertHydrationLog(HydrationLog(ouncesConsumed = ounces))
    }

    // ==================== MEAL REMINDERS ====================

    private fun scheduleMealReminders() {
        // Schedule meal checks at meal times
        val mealTimes = listOf(
            Pair(8, MealType.BREAKFAST),
            Pair(12, MealType.LUNCH),
            Pair(18, MealType.DINNER)
        )

        mealTimes.forEach { (hour, _) ->
            val mealTime = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, hour)
                set(Calendar.MINUTE, 0)
                if (before(Calendar.getInstance())) {
                    add(Calendar.DAY_OF_MONTH, 1)
                }
            }

            val delay = mealTime.timeInMillis - System.currentTimeMillis()

            val request = PeriodicWorkRequestBuilder<MealReminderWorker>(1, TimeUnit.DAYS)
                .setInitialDelay(delay, TimeUnit.MILLISECONDS)
                .setInputData(workDataOf("meal_hour" to hour))
                .addTag("${WORK_MEAL}_$hour")
                .build()

            workManager.enqueueUniquePeriodicWork(
                "${WORK_MEAL}_$hour",
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }

    suspend fun sendMealReminder(mealType: MealType) {
        val titles = mapOf(
            MealType.BREAKFAST to "Time for Breakfast!",
            MealType.LUNCH to "Lunch Time!",
            MealType.DINNER to "Dinner Time!",
            MealType.SNACK to "Snack Break"
        )

        sendNotification(
            channelId = CHANNEL_REMINDERS,
            notificationId = NOTIFY_MEAL,
            title = titles[mealType] ?: "Eat Something",
            message = "Don't skip meals! Your brain needs fuel.",
            priority = NotificationCompat.PRIORITY_DEFAULT
        )
    }

    // ==================== CLEANING MICRO-TASKS ====================

    private fun scheduleCleaningTasks() {
        // Suggest a cleaning task every 3 hours during the day
        val request = PeriodicWorkRequestBuilder<CleaningTaskWorker>(3, TimeUnit.HOURS)
            .addTag(WORK_CLEANING)
            .build()

        workManager.enqueueUniquePeriodicWork(
            WORK_CLEANING,
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }

    suspend fun suggestCleaningTask() {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        if (hour < 9 || hour > 21) return // Not during sleep time

        val now = System.currentTimeMillis()
        val oneDayAgo = now - 86400000L
        val twoDaysAgo = now - 2 * 86400000L
        val oneWeekAgo = now - 7 * 86400000L
        val twoWeeksAgo = now - 14 * 86400000L
        val oneMonthAgo = now - 30 * 86400000L

        val dueTasks = lifeDao.getDueCleaningTasks(
            oneDayAgo, twoDaysAgo, oneWeekAgo, twoWeeksAgo, oneMonthAgo, limit = 1
        )

        dueTasks.firstOrNull()?.let { task ->
            sendNotification(
                channelId = CHANNEL_CLEANING,
                notificationId = NOTIFY_CLEANING,
                title = "Quick Clean: ${task.room}",
                message = "${task.name} (~${task.estimatedMinutes} min)\nSmall steps add up!",
                priority = NotificationCompat.PRIORITY_DEFAULT
            )
        }
    }

    suspend fun completeCleaningTask(taskId: Long) {
        lifeDao.markCleaningMicroTaskCompleted(taskId)
        // Update life stats
        val stats = lifeDao.getLifeStats() ?: LifeStats()
        lifeDao.updateLifeStats(stats.copy(
            totalTasksCompleted = stats.totalTasksCompleted + 1
        ))
    }

    // ==================== BUSINESS FOLLOW-UPS ====================

    private fun scheduleBusinessFollowUps() {
        // Check daily at 9 AM
        val checkTime = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 9)
            set(Calendar.MINUTE, 0)
            if (before(Calendar.getInstance())) {
                add(Calendar.DAY_OF_MONTH, 1)
            }
        }

        val delay = checkTime.timeInMillis - System.currentTimeMillis()

        val request = PeriodicWorkRequestBuilder<BusinessFollowUpWorker>(1, TimeUnit.DAYS)
            .setInitialDelay(delay, TimeUnit.MILLISECONDS)
            .addTag(WORK_FOLLOWUP)
            .build()

        workManager.enqueueUniquePeriodicWork(
            WORK_FOLLOWUP,
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }

    suspend fun checkBusinessFollowUps() {
        val today = getStartOfDay()
        val dueFollowUps = lifeDao.getDueFollowUps(today)

        if (dueFollowUps.isNotEmpty()) {
            val highPriority = dueFollowUps.filter { it.priority == FollowUpPriority.HIGH || it.priority == FollowUpPriority.URGENT }
            val count = dueFollowUps.size

            sendNotification(
                channelId = if (highPriority.isNotEmpty()) CHANNEL_URGENT else CHANNEL_REMINDERS,
                notificationId = NOTIFY_FOLLOWUP,
                title = "Business Follow-Ups Due",
                message = "$count follow-ups need attention today for Tyson's Tech Solutions!",
                priority = if (highPriority.isNotEmpty()) NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_DEFAULT
            )
        }
    }

    // ==================== RELATIONSHIP CHECK-INS ====================

    private fun scheduleRelationshipCheckIns() {
        // Check daily at 6 PM (good time for calls)
        val checkTime = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 18)
            set(Calendar.MINUTE, 0)
            if (before(Calendar.getInstance())) {
                add(Calendar.DAY_OF_MONTH, 1)
            }
        }

        val delay = checkTime.timeInMillis - System.currentTimeMillis()

        val request = PeriodicWorkRequestBuilder<RelationshipCheckInWorker>(1, TimeUnit.DAYS)
            .setInitialDelay(delay, TimeUnit.MILLISECONDS)
            .addTag(WORK_CHECKIN)
            .build()

        workManager.enqueueUniquePeriodicWork(
            WORK_CHECKIN,
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }

    suspend fun checkRelationshipCheckIns() {
        val today = getStartOfDay()
        val dueCheckIns = lifeDao.getDueCheckIns(today)

        dueCheckIns.forEach { checkIn ->
            sendNotification(
                channelId = if (checkIn.isImportant) CHANNEL_URGENT else CHANNEL_REMINDERS,
                notificationId = NOTIFY_CHECKIN + checkIn.id.toInt(),
                title = "Call ${checkIn.personName}!",
                message = "It's been a while since you talked to your ${checkIn.relationship}. Give them a call!",
                priority = if (checkIn.isImportant) NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_DEFAULT
            )
        }
    }

    // ==================== MAINTENANCE REMINDERS ====================

    private fun scheduleMaintenanceChecks() {
        // Check weekly
        val request = PeriodicWorkRequestBuilder<MaintenanceCheckWorker>(7, TimeUnit.DAYS)
            .addTag(WORK_MAINTENANCE)
            .build()

        workManager.enqueueUniquePeriodicWork(
            WORK_MAINTENANCE,
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }

    suspend fun checkMaintenanceReminders() {
        val twoWeeksFromNow = System.currentTimeMillis() + 14 * 86400000L
        val dueReminders = lifeDao.getDueMaintenanceReminders(twoWeeksFromNow)

        dueReminders.forEach { reminder ->
            val urgency = when (reminder.priority) {
                MaintenancePriority.URGENT -> "URGENT: "
                MaintenancePriority.HIGH -> "Important: "
                else -> ""
            }

            sendNotification(
                channelId = if (reminder.priority == MaintenancePriority.URGENT) CHANNEL_URGENT else CHANNEL_REMINDERS,
                notificationId = NOTIFY_MAINTENANCE + reminder.id.toInt(),
                title = "${urgency}${reminder.name}",
                message = reminder.description.ifEmpty { "Maintenance due soon" },
                priority = when (reminder.priority) {
                    MaintenancePriority.URGENT -> NotificationCompat.PRIORITY_MAX
                    MaintenancePriority.HIGH -> NotificationCompat.PRIORITY_HIGH
                    else -> NotificationCompat.PRIORITY_DEFAULT
                }
            )
        }
    }

    // ==================== WORK DRIVING ====================

    suspend fun startWorkShift(): Long {
        val now = System.currentTimeMillis()
        val shift = WorkShift(
            date = now,
            startTime = now
        )
        val id = lifeDao.insertWorkShift(shift)

        sendNotification(
            channelId = CHANNEL_REMINDERS,
            notificationId = NOTIFY_WORK,
            title = "Work Shift Started",
            message = "Good luck out there! Drive safe and make that money!",
            priority = NotificationCompat.PRIORITY_DEFAULT
        )

        return id
    }

    suspend fun endWorkShift(shiftId: Long, earnings: Double?) {
        val shift = lifeDao.getActiveWorkShift()
        if (shift != null) {
            val endTime = System.currentTimeMillis()
            val hoursWorked = (endTime - shift.startTime) / (1000.0 * 60 * 60)

            lifeDao.updateWorkShift(shift.copy(
                endTime = endTime,
                hoursWorked = hoursWorked,
                actualEarnings = earnings
            ))

            val earningsText = earnings?.let { "$${String.format("%.2f", it)}" } ?: "Unknown"
            val hoursText = String.format("%.1f", hoursWorked)

            sendNotification(
                channelId = CHANNEL_REMINDERS,
                notificationId = NOTIFY_WORK,
                title = "Work Shift Complete!",
                message = "You earned $earningsText in $hoursText hours. Great job!",
                priority = NotificationCompat.PRIORITY_DEFAULT
            )
        }
    }

    // ==================== GYM DAYS ====================

    private fun scheduleGymDays() {
        // Tyson's gym days - customize as needed
        // Check daily at 4 PM if it's a gym day
        val checkTime = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 16)
            set(Calendar.MINUTE, 0)
            if (before(Calendar.getInstance())) {
                add(Calendar.DAY_OF_MONTH, 1)
            }
        }

        val delay = checkTime.timeInMillis - System.currentTimeMillis()

        val request = PeriodicWorkRequestBuilder<GymDayWorker>(1, TimeUnit.DAYS)
            .setInitialDelay(delay, TimeUnit.MILLISECONDS)
            .addTag("gym_day_check")
            .build()

        workManager.enqueueUniquePeriodicWork(
            "gym_day_check",
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }

    fun sendGymReminder() {
        // Check if today is a gym day (MWF or custom schedule)
        val dayOfWeek = Calendar.getInstance().get(Calendar.DAY_OF_WEEK)
        val gymDays = listOf(Calendar.MONDAY, Calendar.WEDNESDAY, Calendar.FRIDAY)

        if (dayOfWeek in gymDays) {
            sendNotification(
                channelId = CHANNEL_REMINDERS,
                notificationId = NOTIFY_GYM,
                title = "Gym Day!",
                message = "Time to hit the gym! You're paying $40/month - make it count!",
                priority = NotificationCompat.PRIORITY_HIGH
            )
        }
    }

    // ==================== TRASH DAY ====================

    private fun scheduleTrashDay() {
        // Most common is weekly - adjust day as needed
        // Alert at 8 PM night before
        val checkTime = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 20)
            set(Calendar.MINUTE, 0)
            if (before(Calendar.getInstance())) {
                add(Calendar.DAY_OF_MONTH, 1)
            }
        }

        val delay = checkTime.timeInMillis - System.currentTimeMillis()

        val request = PeriodicWorkRequestBuilder<TrashDayWorker>(1, TimeUnit.DAYS)
            .setInitialDelay(delay, TimeUnit.MILLISECONDS)
            .addTag("trash_day_check")
            .build()

        workManager.enqueueUniquePeriodicWork(
            "trash_day_check",
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }

    fun sendTrashDayReminder() {
        // Check if tomorrow is trash day (customize the day)
        val tomorrow = Calendar.getInstance().apply { add(Calendar.DAY_OF_MONTH, 1) }
        val trashDay = Calendar.THURSDAY // Common trash day - customize

        if (tomorrow.get(Calendar.DAY_OF_WEEK) == trashDay) {
            sendNotification(
                channelId = CHANNEL_URGENT,
                notificationId = NOTIFY_TRASH,
                title = "Take Out Trash Tonight!",
                message = "Tomorrow is trash day. Take out the bins before bed!",
                priority = NotificationCompat.PRIORITY_HIGH
            )
        }
    }

    // ==================== PROACTIVE CHECKS ====================

    private fun scheduleProactiveChecks() {
        // Every 30 minutes, check if there's something proactive to share
        val request = PeriodicWorkRequestBuilder<ProactiveCheckWorker>(30, TimeUnit.MINUTES)
            .addTag(WORK_PROACTIVE)
            .build()

        workManager.enqueueUniquePeriodicWork(
            WORK_PROACTIVE,
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }

    suspend fun runProactiveCheck(): String? {
        val now = System.currentTimeMillis()
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)

        // Don't be proactive at night
        if (hour < 7 || hour > 22) return null

        // Check various things and return a proactive message if needed
        val messages = mutableListOf<String>()

        // Check if any bills are due today
        val today = Calendar.getInstance().get(Calendar.DAY_OF_MONTH)
        bankingDao.getActiveBills().first().filter { it.dueDay == today }.forEach { bill ->
            messages.add("${bill.name} ($${String.format("%.2f", bill.amount)}) is due today!")
        }

        // Check overdue cleaning tasks
        val oneDayAgo = now - 86400000L
        val dueTasks = lifeDao.getDueCleaningTasks(
            oneDayAgo, oneDayAgo - 86400000L,
            oneDayAgo - 6 * 86400000L,
            oneDayAgo - 13 * 86400000L,
            oneDayAgo - 29 * 86400000L,
            limit = 3
        )
        if (dueTasks.size >= 3) {
            messages.add("You have ${dueTasks.size} cleaning tasks that need attention!")
        }

        // Check hydration
        val startOfDay = getStartOfDay()
        val hydration = lifeDao.getTodayHydration(startOfDay, startOfDay + 86400000L) ?: 0
        if (hour > 14 && hydration < 32) {
            messages.add("Drink some water! You've only had ${hydration}oz today.")
        }

        return messages.firstOrNull()
    }

    // ==================== HELPER FUNCTIONS ====================

    private fun sendNotification(
        channelId: String,
        notificationId: Int,
        title: String,
        message: String,
        priority: Int = NotificationCompat.PRIORITY_DEFAULT
    ) {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            context, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(priority)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        } catch (e: SecurityException) {
            Log.e(TAG, "Notification permission not granted", e)
        }
    }

    private fun getStartOfDay(): Long {
        return Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    /**
     * Get a comprehensive status for the morning briefing
     */
    suspend fun getMorningBriefing(): String {
        val sb = StringBuilder()
        sb.appendLine("Good morning, Tyson!")
        sb.appendLine()

        // Financial status
        val accounts = bankingDao.getAllAccounts().first()
        val totalBalance = accounts.sumOf { it.availableBalance }
        sb.appendLine("💰 Balance: $${String.format("%.2f", totalBalance)}")

        // Bills due this week
        val today = Calendar.getInstance().get(Calendar.DAY_OF_MONTH)
        val bills = bankingDao.getActiveBills().first()
        val dueSoon = bills.filter { it.dueDay >= today && it.dueDay <= today + 7 }
        if (dueSoon.isNotEmpty()) {
            sb.appendLine()
            sb.appendLine("📄 Bills due this week:")
            dueSoon.forEach { bill ->
                sb.appendLine("  • ${bill.name}: $${String.format("%.2f", bill.amount)} (day ${bill.dueDay})")
            }
        }

        // Today's focus tasks
        val dayOfWeek = Calendar.getInstance().get(Calendar.DAY_OF_WEEK)
        val gymDays = listOf(Calendar.MONDAY, Calendar.WEDNESDAY, Calendar.FRIDAY)
        if (dayOfWeek in gymDays) {
            sb.appendLine()
            sb.appendLine("🏋️ Today is a GYM DAY!")
        }

        // Cleaning tasks due
        val now = System.currentTimeMillis()
        val dueTasks = lifeDao.getDueCleaningTasks(
            now - 86400000L, now - 2 * 86400000L,
            now - 7 * 86400000L, now - 14 * 86400000L,
            now - 30 * 86400000L, limit = 3
        )
        if (dueTasks.isNotEmpty()) {
            sb.appendLine()
            sb.appendLine("🧹 Quick cleaning tasks:")
            dueTasks.forEach { task ->
                sb.appendLine("  • ${task.name} (${task.room})")
            }
        }

        // Business follow-ups
        val followUps = lifeDao.getDueFollowUps(getStartOfDay())
        if (followUps.isNotEmpty()) {
            sb.appendLine()
            sb.appendLine("💼 Business follow-ups today: ${followUps.size}")
        }

        // Relationship check-ins
        val checkIns = lifeDao.getDueCheckIns(getStartOfDay())
        if (checkIns.isNotEmpty()) {
            sb.appendLine()
            sb.appendLine("📞 People to call:")
            checkIns.take(2).forEach { checkIn ->
                sb.appendLine("  • ${checkIn.personName} (${checkIn.relationship})")
            }
        }

        sb.appendLine()
        sb.appendLine("Let's make today count! 💪")

        return sb.toString()
    }
}
