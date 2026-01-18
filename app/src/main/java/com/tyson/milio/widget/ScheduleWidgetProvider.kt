package com.tyson.milio.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.tyson.milio.MainActivity
import com.tyson.milio.R
import com.tyson.milio.core.Constants
import com.tyson.milio.data.MilioDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

/**
 * Home screen widget showing today's schedule summary.
 * Displays current/next block, gym day status, and work earnings.
 */
class ScheduleWidgetProvider : AppWidgetProvider() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (appWidgetId in appWidgetIds) {
            updateWidget(context, appWidgetManager, appWidgetId)
        }
    }

    private fun updateWidget(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int
    ) {
        scope.launch {
            try {
                val views = buildWidgetViews(context)
                appWidgetManager.updateAppWidget(appWidgetId, views)
            } catch (e: Exception) {
                // Show error state
                val errorViews = RemoteViews(context.packageName, R.layout.widget_schedule)
                errorViews.setTextViewText(R.id.widget_current_block, "Tap to refresh")
                appWidgetManager.updateAppWidget(appWidgetId, errorViews)
            }
        }
    }

    private suspend fun buildWidgetViews(context: Context): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_schedule)

        // Get current day info
        val calendar = Calendar.getInstance()
        val dayOfWeek = (calendar.get(Calendar.DAY_OF_WEEK) + 5) % 7 // Convert to 0-6 (Mon-Sun)
        val isGymDay = dayOfWeek in Constants.GymDays.GYM_DAYS

        // Set day and date
        val dayFormat = SimpleDateFormat("EEEE", Locale.US)
        val dateFormat = SimpleDateFormat("MMM d", Locale.US)
        views.setTextViewText(R.id.widget_day, dayFormat.format(calendar.time))
        views.setTextViewText(R.id.widget_date, dateFormat.format(calendar.time))

        // Set gym day indicator
        views.setTextViewText(
            R.id.widget_gym_status,
            if (isGymDay) "GYM DAY" else "REST DAY"
        )

        // Get schedule blocks from database
        val database = MilioDatabase.getDatabase(context)
        val blocks = database.scheduleBlockDao().getBlocksForDay(dayOfWeek).first()

        // Find current or next block
        val currentMinutes = calendar.get(Calendar.HOUR_OF_DAY) * 60 + calendar.get(Calendar.MINUTE)
        val sortedBlocks = blocks.sortedBy { it.startTime }

        var currentBlockText = "No upcoming blocks"
        var nextBlockText = ""
        var timeRemainingText = ""

        for (block in sortedBlocks) {
            val startParts = block.startTime.split(":")
            val endParts = block.endTime.split(":")
            if (startParts.size != 2 || endParts.size != 2) continue

            val startMinutes = startParts[0].toIntOrNull()?.times(60)?.plus(startParts[1].toIntOrNull() ?: 0) ?: continue
            val endMinutes = endParts[0].toIntOrNull()?.times(60)?.plus(endParts[1].toIntOrNull() ?: 0) ?: continue

            when {
                currentMinutes in startMinutes until endMinutes -> {
                    // Currently in this block
                    currentBlockText = "NOW: ${block.title}"
                    val remaining = endMinutes - currentMinutes
                    timeRemainingText = "${remaining}m remaining"

                    // Find next block
                    val nextBlock = sortedBlocks.find {
                        val nextStart = it.startTime.split(":").let { p ->
                            p[0].toIntOrNull()?.times(60)?.plus(p[1].toIntOrNull() ?: 0) ?: 0
                        }
                        nextStart > endMinutes
                    }
                    nextBlockText = nextBlock?.let { "Next: ${it.title}" } ?: ""
                    break
                }
                currentMinutes < startMinutes -> {
                    // Upcoming block
                    currentBlockText = "NEXT: ${block.title}"
                    val until = startMinutes - currentMinutes
                    timeRemainingText = formatTimeUntil(until)
                    break
                }
            }
        }

        views.setTextViewText(R.id.widget_current_block, currentBlockText)
        views.setTextViewText(R.id.widget_next_block, nextBlockText)
        views.setTextViewText(R.id.widget_time_remaining, timeRemainingText)

        // Get work earnings
        val todayStart = calendar.apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val earnings = database.workShiftDao().getTotalEarningsForDate(todayStart).first() ?: 0.0
        views.setTextViewText(R.id.widget_work_earnings, String.format("$%.2f", earnings))

        // Set click intent to open app
        val intent = Intent(context, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.widget_container, pendingIntent)

        // Set refresh intent
        val refreshIntent = Intent(context, ScheduleWidgetProvider::class.java).apply {
            action = ACTION_REFRESH
        }
        val refreshPendingIntent = PendingIntent.getBroadcast(
            context,
            1,
            refreshIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.widget_refresh_button, refreshPendingIntent)

        return views
    }

    private fun formatTimeUntil(minutes: Int): String {
        return when {
            minutes < 60 -> "in ${minutes}m"
            minutes < 120 -> "in 1h ${minutes - 60}m"
            else -> "in ${minutes / 60}h ${minutes % 60}m"
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)

        if (intent.action == ACTION_REFRESH) {
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val componentName = ComponentName(context, ScheduleWidgetProvider::class.java)
            val appWidgetIds = appWidgetManager.getAppWidgetIds(componentName)
            onUpdate(context, appWidgetManager, appWidgetIds)
        }
    }

    companion object {
        const val ACTION_REFRESH = "com.tyson.milio.widget.ACTION_REFRESH"

        /**
         * Triggers a widget update from anywhere in the app.
         */
        fun refreshWidget(context: Context) {
            val intent = Intent(context, ScheduleWidgetProvider::class.java).apply {
                action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
            }
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val componentName = ComponentName(context, ScheduleWidgetProvider::class.java)
            intent.putExtra(
                AppWidgetManager.EXTRA_APPWIDGET_IDS,
                appWidgetManager.getAppWidgetIds(componentName)
            )
            context.sendBroadcast(intent)
        }
    }
}
