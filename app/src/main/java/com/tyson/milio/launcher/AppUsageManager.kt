package com.tyson.milio.launcher

import android.app.usage.UsageStats
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.provider.Settings
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.Calendar
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Manages app usage statistics via UsageStatsManager.
 * Used for screen time tracking and usage-based app predictions.
 */
@Singleton
class AppUsageManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val usageStatsManager = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
    private val packageManager = context.packageManager

    /**
     * Check if usage stats permission is granted.
     */
    fun hasUsageStatsPermission(): Boolean {
        val calendar = Calendar.getInstance()
        calendar.add(Calendar.DAY_OF_YEAR, -1)
        val stats = usageStatsManager.queryUsageStats(
            UsageStatsManager.INTERVAL_DAILY,
            calendar.timeInMillis,
            System.currentTimeMillis()
        )
        return stats != null && stats.isNotEmpty()
    }

    /**
     * Get intent to open usage stats permission settings.
     */
    fun getUsageStatsSettingsIntent(): Intent {
        return Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
    }

    /**
     * Get today's screen time in milliseconds.
     */
    fun getTodayScreenTime(): Long {
        val calendar = Calendar.getInstance()
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)

        val stats = usageStatsManager.queryUsageStats(
            UsageStatsManager.INTERVAL_DAILY,
            calendar.timeInMillis,
            System.currentTimeMillis()
        )

        return stats?.sumOf { it.totalTimeInForeground } ?: 0L
    }

    /**
     * Get usage stats for all apps today.
     */
    fun getTodayUsageStats(): List<AppUsageInfo> {
        val calendar = Calendar.getInstance()
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)

        val stats = usageStatsManager.queryUsageStats(
            UsageStatsManager.INTERVAL_DAILY,
            calendar.timeInMillis,
            System.currentTimeMillis()
        ) ?: return emptyList()

        return stats
            .filter { it.totalTimeInForeground > 0 }
            .mapNotNull { stat ->
                try {
                    val appInfo = packageManager.getApplicationInfo(stat.packageName, 0)
                    val appName = packageManager.getApplicationLabel(appInfo).toString()
                    val icon = packageManager.getApplicationIcon(stat.packageName)

                    AppUsageInfo(
                        packageName = stat.packageName,
                        appName = appName,
                        icon = icon,
                        usageTimeMs = stat.totalTimeInForeground,
                        lastUsed = stat.lastTimeUsed
                    )
                } catch (e: PackageManager.NameNotFoundException) {
                    null
                }
            }
            .sortedByDescending { it.usageTimeMs }
    }

    /**
     * Get most used apps for prediction in app drawer.
     */
    fun getPredictedApps(limit: Int = 8): List<AppUsageInfo> {
        val calendar = Calendar.getInstance()
        calendar.add(Calendar.DAY_OF_YEAR, -7) // Look at last 7 days

        val stats = usageStatsManager.queryUsageStats(
            UsageStatsManager.INTERVAL_DAILY,
            calendar.timeInMillis,
            System.currentTimeMillis()
        ) ?: return emptyList()

        // Aggregate stats by package
        val aggregated = stats
            .groupBy { it.packageName }
            .mapValues { (_, statsList) -> statsList.sumOf { it.totalTimeInForeground } }
            .filter { it.value > 0 }

        return aggregated.entries
            .sortedByDescending { it.value }
            .take(limit)
            .mapNotNull { (packageName, usageTime) ->
                try {
                    val appInfo = packageManager.getApplicationInfo(packageName, 0)
                    val appName = packageManager.getApplicationLabel(appInfo).toString()
                    val icon = packageManager.getApplicationIcon(packageName)

                    AppUsageInfo(
                        packageName = packageName,
                        appName = appName,
                        icon = icon,
                        usageTimeMs = usageTime,
                        lastUsed = 0L
                    )
                } catch (e: PackageManager.NameNotFoundException) {
                    null
                }
            }
    }

    /**
     * Get all launchable apps.
     */
    fun getAllApps(): List<AppInfo> {
        val intent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }

        return packageManager.queryIntentActivities(intent, 0)
            .map { resolveInfo ->
                AppInfo(
                    packageName = resolveInfo.activityInfo.packageName,
                    appName = resolveInfo.loadLabel(packageManager).toString(),
                    icon = resolveInfo.loadIcon(packageManager)
                )
            }
            .sortedBy { it.appName.lowercase() }
    }

    /**
     * Get usage time for a specific app today.
     */
    fun getAppUsageToday(packageName: String): Long {
        val calendar = Calendar.getInstance()
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)

        val stats = usageStatsManager.queryUsageStats(
            UsageStatsManager.INTERVAL_DAILY,
            calendar.timeInMillis,
            System.currentTimeMillis()
        ) ?: return 0L

        return stats
            .filter { it.packageName == packageName }
            .sumOf { it.totalTimeInForeground }
    }

    /**
     * Check if app is considered a "time sink" (social media, games, etc.)
     */
    fun isTimeSinkApp(packageName: String): Boolean {
        val timeSinkPackages = setOf(
            "com.facebook.katana",       // Facebook
            "com.facebook.orca",         // Messenger
            "com.instagram.android",     // Instagram
            "com.twitter.android",       // Twitter/X
            "com.zhiliaoapp.musically",  // TikTok
            "com.snapchat.android",      // Snapchat
            "com.reddit.frontpage",      // Reddit
            "com.google.android.youtube", // YouTube
            "com.netflix.mediaclient",   // Netflix
            "tv.twitch.android.app",     // Twitch
            "com.discord",               // Discord
            // Games are typically detected by category, but some popular ones:
            "com.supercell.clashofclans",
            "com.supercell.clashroyale",
            "com.king.candycrushsaga",
            "com.rovio.angrybirds",
        )

        if (packageName in timeSinkPackages) return true

        // Also check if it's a game by category
        try {
            val appInfo = packageManager.getApplicationInfo(packageName, 0)
            val category = appInfo.category
            return category == ApplicationInfo.CATEGORY_GAME
        } catch (e: PackageManager.NameNotFoundException) {
            return false
        }
    }

    /**
     * Format milliseconds to readable time string.
     */
    fun formatDuration(ms: Long): String {
        val hours = ms / (1000 * 60 * 60)
        val minutes = (ms / (1000 * 60)) % 60

        return when {
            hours > 0 -> "${hours}h ${minutes}m"
            minutes > 0 -> "${minutes}m"
            else -> "<1m"
        }
    }
}

/**
 * App usage information.
 */
data class AppUsageInfo(
    val packageName: String,
    val appName: String,
    val icon: Drawable,
    val usageTimeMs: Long,
    val lastUsed: Long
)

/**
 * Basic app information.
 */
data class AppInfo(
    val packageName: String,
    val appName: String,
    val icon: Drawable
)
