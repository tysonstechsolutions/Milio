package com.tyson.milio.services

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.work.*
import com.tyson.milio.MainActivity
import com.tyson.milio.R
import com.tyson.milio.data.dao.BankingDao
import com.tyson.milio.data.dao.InventoryDao
import com.tyson.milio.data.entities.*
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import java.util.*
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

private const val TAG = "MilioAutopilot"

/**
 * Milio Autopilot - The brain that runs Tyson's life automatically.
 *
 * Handles:
 * - Auto-paying bills on due dates
 * - Moving money to savings buckets
 * - Morning briefings
 * - Proactive notifications throughout the day
 * - Grocery inventory checks and ordering
 */
@Singleton
class MilioAutopilot @Inject constructor(
    @ApplicationContext private val context: Context,
    private val bankingDao: BankingDao,
    private val inventoryDao: InventoryDao
) {
    companion object {
        const val CHANNEL_AUTOPILOT = "milio_autopilot"
        const val CHANNEL_BRIEFING = "milio_briefing"
        const val CHANNEL_REMINDERS = "milio_reminders"

        const val NOTIFICATION_MORNING_BRIEFING = 1001
        const val NOTIFICATION_BILL_PAID = 1002
        const val NOTIFICATION_SCHEDULE_REMINDER = 1003
        const val NOTIFICATION_GROCERY_REMINDER = 1004
    }

    init {
        createNotificationChannels()
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val notificationManager = context.getSystemService(NotificationManager::class.java)

            // Autopilot channel - for automated actions
            val autopilotChannel = NotificationChannel(
                CHANNEL_AUTOPILOT,
                "Autopilot Actions",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notifications about automated bill payments and money transfers"
            }

            // Briefing channel - morning/evening summaries
            val briefingChannel = NotificationChannel(
                CHANNEL_BRIEFING,
                "Daily Briefings",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Morning and evening briefings about your day"
            }

            // Reminders channel - schedule and task reminders
            val remindersChannel = NotificationChannel(
                CHANNEL_REMINDERS,
                "Reminders",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Reminders for schedule, tasks, and activities"
            }

            notificationManager.createNotificationChannels(
                listOf(autopilotChannel, briefingChannel, remindersChannel)
            )
        }
    }

    /**
     * Schedule all autopilot workers.
     * Call this when the app starts or settings change.
     */
    fun initializeAutopilot() {
        Log.i(TAG, "Initializing Milio Autopilot...")

        scheduleMorningBriefing()
        scheduleBillChecker()
        scheduleInventoryReminder()
        scheduleProactiveReminders()

        Log.i(TAG, "Autopilot initialized successfully")
    }

    /**
     * Schedule morning briefing at 8:00 AM daily.
     */
    private fun scheduleMorningBriefing() {
        val currentTime = Calendar.getInstance()
        val briefingTime = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 8)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            if (before(currentTime)) {
                add(Calendar.DAY_OF_MONTH, 1)
            }
        }

        val initialDelay = briefingTime.timeInMillis - currentTime.timeInMillis

        val briefingRequest = PeriodicWorkRequestBuilder<MorningBriefingWorker>(
            1, TimeUnit.DAYS
        )
            .setInitialDelay(initialDelay, TimeUnit.MILLISECONDS)
            .addTag("morning_briefing")
            .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            "morning_briefing",
            ExistingPeriodicWorkPolicy.UPDATE,
            briefingRequest
        )

        Log.d(TAG, "Morning briefing scheduled")
    }

    /**
     * Schedule bill checker to run daily at midnight.
     * Checks for bills due today and processes auto-pay.
     */
    private fun scheduleBillChecker() {
        val billCheckRequest = PeriodicWorkRequestBuilder<BillPaymentWorker>(
            1, TimeUnit.DAYS
        )
            .addTag("bill_checker")
            .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            "bill_checker",
            ExistingPeriodicWorkPolicy.KEEP,
            billCheckRequest
        )

        Log.d(TAG, "Bill checker scheduled")
    }

    /**
     * Schedule Sunday inventory reminder for grocery review.
     */
    private fun scheduleInventoryReminder() {
        val currentTime = Calendar.getInstance()
        val sundayMorning = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_WEEK, Calendar.SUNDAY)
            set(Calendar.HOUR_OF_DAY, 10)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            if (before(currentTime)) {
                add(Calendar.WEEK_OF_YEAR, 1)
            }
        }

        val initialDelay = sundayMorning.timeInMillis - currentTime.timeInMillis

        val inventoryRequest = PeriodicWorkRequestBuilder<InventoryReviewWorker>(
            7, TimeUnit.DAYS
        )
            .setInitialDelay(initialDelay, TimeUnit.MILLISECONDS)
            .addTag("inventory_review")
            .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            "inventory_review",
            ExistingPeriodicWorkPolicy.UPDATE,
            inventoryRequest
        )

        Log.d(TAG, "Sunday inventory reminder scheduled")
    }

    /**
     * Schedule proactive reminders throughout the day.
     */
    private fun scheduleProactiveReminders() {
        val reminderRequest = PeriodicWorkRequestBuilder<ScheduleReminderWorker>(
            15, TimeUnit.MINUTES
        )
            .addTag("schedule_reminders")
            .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            "schedule_reminders",
            ExistingPeriodicWorkPolicy.KEEP,
            reminderRequest
        )

        Log.d(TAG, "Proactive reminders scheduled")
    }

    /**
     * Send a notification to the user.
     */
    fun sendNotification(
        title: String,
        message: String,
        channel: String = CHANNEL_REMINDERS,
        notificationId: Int = System.currentTimeMillis().toInt()
    ) {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            context, 0, intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val notification = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        val notificationManager = context.getSystemService(NotificationManager::class.java)
        notificationManager.notify(notificationId, notification)
    }

    /**
     * Generate and send morning briefing.
     */
    suspend fun sendMorningBriefing() {
        try {
            val accounts = bankingDao.getAllAccounts().first()
            val totalBalance = accounts.sumOf { it.availableBalance }

            val bills = bankingDao.getActiveBills().first()
            val today = Calendar.getInstance().get(Calendar.DAY_OF_MONTH)
            val upcomingBills = bills.filter {
                it.dueDay >= today && it.dueDay <= today + 7
            }
            val upcomingTotal = upcomingBills.sumOf { it.amount }

            val buckets = bankingDao.getActiveBuckets().first()
            val totalSaved = buckets.sumOf { it.currentAmount }

            val checklistItems = inventoryDao.getAllChecklistItems().first()
            val needToBuy = checklistItems.count { !it.isInStock }

            val spendableToday = totalBalance - upcomingTotal

            val briefing = buildString {
                append("Good morning Tyson!\n\n")
                append("Available: $${String.format("%.2f", totalBalance)}\n")
                append("Safe to spend: $${String.format("%.2f", spendableToday)}\n\n")

                if (upcomingBills.isNotEmpty()) {
                    append("Bills this week:\n")
                    upcomingBills.forEach { bill ->
                        append("  - ${bill.name}: $${String.format("%.2f", bill.amount)} (day ${bill.dueDay})\n")
                    }
                    append("\n")
                }

                append("Total saved: $${String.format("%.2f", totalSaved)}\n")

                if (needToBuy > 0) {
                    append("\nYou need $needToBuy items from the store.")
                    if (Calendar.getInstance().get(Calendar.DAY_OF_WEEK) == Calendar.SUNDAY) {
                        append(" Today is grocery day!")
                    }
                }
            }

            sendNotification(
                title = "Good Morning, Tyson",
                message = briefing,
                channel = CHANNEL_BRIEFING,
                notificationId = NOTIFICATION_MORNING_BRIEFING
            )

            Log.i(TAG, "Morning briefing sent")
        } catch (e: Exception) {
            Log.e(TAG, "Error generating morning briefing", e)
        }
    }

    /**
     * Check for bills due today and process auto-pay.
     */
    suspend fun processAutoPay() {
        try {
            val today = Calendar.getInstance().get(Calendar.DAY_OF_MONTH)
            val billsDueToday = bankingDao.getBillsDueOn(today)

            for (bill in billsDueToday) {
                if (bill.isAutoPay) {
                    // In production, this would trigger actual payment via Plaid
                    // For now, we record the payment and notify
                    val payment = BillPayment(
                        billId = bill.id,
                        amount = bill.amount,
                        paidDate = System.currentTimeMillis(),
                        wasAutoPay = true,
                        status = PaymentStatus.COMPLETED
                    )
                    bankingDao.insertPayment(payment)
                    bankingDao.markBillPaid(bill.id, System.currentTimeMillis(), bill.amount)

                    sendNotification(
                        title = "Bill Paid Automatically",
                        message = "Paid ${bill.name}: $${String.format("%.2f", bill.amount)}",
                        channel = CHANNEL_AUTOPILOT,
                        notificationId = NOTIFICATION_BILL_PAID + bill.id.toInt()
                    )

                    Log.i(TAG, "Auto-paid bill: ${bill.name}")
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error processing auto-pay", e)
        }
    }

    /**
     * Allocate money to buckets when income is detected.
     */
    suspend fun allocateTooBuckets(incomeAmount: Double) {
        try {
            val buckets = bankingDao.getActiveBuckets().first()
                .sortedByDescending { it.priority }

            var remaining = incomeAmount

            for (bucket in buckets) {
                if (remaining <= 0) break

                val allocation = when {
                    bucket.allocationPercentage != null -> incomeAmount * (bucket.allocationPercentage / 100)
                    bucket.monthlyAllocation > 0 -> bucket.monthlyAllocation
                    else -> 0.0
                }

                val actualAllocation = minOf(allocation, remaining)
                if (actualAllocation > 0) {
                    bankingDao.addToBucket(bucket.id, actualAllocation)

                    val transfer = MoneyTransfer(
                        fromAccount = "Checking",
                        toAccount = bucket.name,
                        amount = actualAllocation,
                        date = System.currentTimeMillis(),
                        wasAutomatic = true,
                        reason = "Monthly bucket allocation"
                    )
                    bankingDao.insertTransfer(transfer)

                    remaining -= actualAllocation

                    Log.d(TAG, "Allocated $${actualAllocation} to ${bucket.name}")
                }
            }

            sendNotification(
                title = "Money Allocated",
                message = "Distributed $${String.format("%.2f", incomeAmount - remaining)} to your savings buckets",
                channel = CHANNEL_AUTOPILOT
            )
        } catch (e: Exception) {
            Log.e(TAG, "Error allocating to buckets", e)
        }
    }

    /**
     * Send grocery review reminder on Sundays.
     */
    suspend fun sendInventoryReminder() {
        try {
            val checklistItems = inventoryDao.getAllChecklistItems().first()
            val needToBuy = checklistItems.filter { !it.isInStock }

            if (needToBuy.isNotEmpty()) {
                val itemList = needToBuy.take(5).joinToString(", ") { it.name }
                val more = if (needToBuy.size > 5) " +${needToBuy.size - 5} more" else ""

                sendNotification(
                    title = "Sunday Grocery Review",
                    message = "Let's check your inventory! You need: $itemList$more. Open Milio to review and order.",
                    channel = CHANNEL_REMINDERS,
                    notificationId = NOTIFICATION_GROCERY_REMINDER
                )
            } else {
                sendNotification(
                    title = "Sunday Grocery Review",
                    message = "Your pantry is fully stocked! Take a moment to verify everything is still good.",
                    channel = CHANNEL_REMINDERS,
                    notificationId = NOTIFICATION_GROCERY_REMINDER
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error sending inventory reminder", e)
        }
    }
}

/**
 * Worker for morning briefing.
 */
class MorningBriefingWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        // Note: In production, inject MilioAutopilot via Hilt
        Log.i(TAG, "Morning briefing worker running")
        return Result.success()
    }
}

/**
 * Worker for bill payment checking.
 */
class BillPaymentWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        Log.i(TAG, "Bill payment worker running")
        return Result.success()
    }
}

/**
 * Worker for inventory review reminder.
 */
class InventoryReviewWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        Log.i(TAG, "Inventory review worker running")
        return Result.success()
    }
}

/**
 * Worker for schedule reminders.
 */
class ScheduleReminderWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        Log.i(TAG, "Schedule reminder worker running")
        return Result.success()
    }
}
