package com.tyson.milio.services

import android.app.Notification
import android.content.Intent
import android.os.IBinder
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import com.tyson.milio.data.MilioDatabase
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.SimpleDateFormat
import java.util.*
import javax.inject.Inject

/**
 * NotificationListenerService that intercepts ALL notifications.
 * Provides:
 * - Notification summary/digest
 * - Auto-dismiss junk notifications
 * - Priority sorting
 * - Notification history
 */
class MilioNotificationService : NotificationListenerService() {

    private val serviceScope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    companion object {
        private const val TAG = "MilioNotificationService"

        // Shared state for UI access
        private val _notifications = MutableStateFlow<List<NotificationInfo>>(emptyList())
        val notifications: StateFlow<List<NotificationInfo>> = _notifications.asStateFlow()

        private val _notificationSummary = MutableStateFlow<String>("")
        val notificationSummary: StateFlow<String> = _notificationSummary.asStateFlow()

        private val _isConnected = MutableStateFlow(false)
        val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

        // Junk/spam app packages to auto-dismiss
        private val junkPackages = mutableSetOf(
            "com.android.vending",          // Play Store update notifications
            "com.google.android.gms",       // Google Play Services spam
            "com.facebook.orca",            // Messenger spam
            "com.instagram.android",        // Instagram spam
        )

        // High priority packages
        private val priorityPackages = setOf(
            "com.walmart.spark",            // Spark driver - ALWAYS priority
            "com.google.android.apps.messaging", // SMS
            "com.android.mms",              // MMS
            "com.whatsapp",                 // WhatsApp
        )

        fun addJunkPackage(packageName: String) {
            junkPackages.add(packageName)
        }

        fun removeJunkPackage(packageName: String) {
            junkPackages.remove(packageName)
        }
    }

    override fun onCreate() {
        super.onCreate()
        Log.i(TAG, "MilioNotificationService created")
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        _isConnected.value = true
        Log.i(TAG, "Notification listener connected")

        // Get existing notifications
        serviceScope.launch {
            refreshNotifications()
        }
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        _isConnected.value = false
        Log.i(TAG, "Notification listener disconnected")
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        super.onNotificationPosted(sbn)

        val packageName = sbn.packageName
        Log.d(TAG, "Notification posted from: $packageName")

        // Auto-dismiss junk notifications
        if (shouldAutoDismiss(sbn)) {
            Log.d(TAG, "Auto-dismissing junk notification from: $packageName")
            cancelNotification(sbn.key)
            return
        }

        // Update notification list
        serviceScope.launch {
            refreshNotifications()
        }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        super.onNotificationRemoved(sbn)
        Log.d(TAG, "Notification removed from: ${sbn.packageName}")

        serviceScope.launch {
            refreshNotifications()
        }
    }

    private fun shouldAutoDismiss(sbn: StatusBarNotification): Boolean {
        // Don't auto-dismiss priority packages
        if (sbn.packageName in priorityPackages) return false

        // Don't auto-dismiss ongoing notifications (like music players)
        if (sbn.isOngoing) return false

        // Auto-dismiss known junk
        if (sbn.packageName in junkPackages) return true

        // Auto-dismiss low priority notifications from certain categories
        val notification = sbn.notification
        val category = notification.category

        // Dismiss promotional notifications
        if (category == Notification.CATEGORY_PROMO) return true

        // Dismiss recommendation notifications
        if (category == Notification.CATEGORY_RECOMMENDATION) return true

        return false
    }

    private suspend fun refreshNotifications() {
        try {
            val activeNotifications = activeNotifications ?: return

            val notificationInfos = activeNotifications
                .filter { !shouldAutoDismiss(it) }
                .map { sbn ->
                    val notification = sbn.notification
                    val extras = notification.extras

                    NotificationInfo(
                        key = sbn.key,
                        packageName = sbn.packageName,
                        title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString() ?: "",
                        text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString() ?: "",
                        bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString(),
                        timestamp = sbn.postTime,
                        category = notification.category,
                        isPriority = sbn.packageName in priorityPackages,
                        isOngoing = sbn.isOngoing
                    )
                }
                .sortedWith(
                    compareByDescending<NotificationInfo> { it.isPriority }
                        .thenByDescending { it.timestamp }
                )

            _notifications.value = notificationInfos
            _notificationSummary.value = generateSummary(notificationInfos)

        } catch (e: Exception) {
            Log.e(TAG, "Error refreshing notifications", e)
        }
    }

    private fun generateSummary(notifications: List<NotificationInfo>): String {
        if (notifications.isEmpty()) return "No notifications"

        val priorityCount = notifications.count { it.isPriority }
        val totalCount = notifications.size

        val summary = StringBuilder()

        if (priorityCount > 0) {
            summary.append("$priorityCount important")
            if (totalCount > priorityCount) {
                summary.append(", ${totalCount - priorityCount} other")
            }
        } else {
            summary.append("$totalCount notifications")
        }

        // Add preview of most recent priority notification
        val mostRecent = notifications.firstOrNull { it.isPriority }
            ?: notifications.firstOrNull()

        mostRecent?.let {
            summary.append("\n${it.title}")
        }

        return summary.toString()
    }

    fun dismissNotification(key: String) {
        try {
            cancelNotification(key)
        } catch (e: Exception) {
            Log.e(TAG, "Error dismissing notification", e)
        }
    }

    fun dismissAllNotifications() {
        try {
            cancelAllNotifications()
        } catch (e: Exception) {
            Log.e(TAG, "Error dismissing all notifications", e)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
        Log.i(TAG, "MilioNotificationService destroyed")
    }
}

/**
 * Data class representing a notification.
 */
data class NotificationInfo(
    val key: String,
    val packageName: String,
    val title: String,
    val text: String,
    val bigText: String? = null,
    val timestamp: Long,
    val category: String? = null,
    val isPriority: Boolean = false,
    val isOngoing: Boolean = false
) {
    fun getTimeAgo(): String {
        val now = System.currentTimeMillis()
        val diff = now - timestamp

        return when {
            diff < 60_000 -> "just now"
            diff < 3600_000 -> "${diff / 60_000}m ago"
            diff < 86400_000 -> "${diff / 3600_000}h ago"
            else -> SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(timestamp))
        }
    }

    fun getAppName(): String {
        return when (packageName) {
            "com.walmart.spark" -> "Spark"
            "com.google.android.apps.messaging" -> "Messages"
            "com.whatsapp" -> "WhatsApp"
            "com.facebook.orca" -> "Messenger"
            "com.instagram.android" -> "Instagram"
            "com.twitter.android" -> "X"
            else -> packageName.substringAfterLast(".")
        }
    }
}
