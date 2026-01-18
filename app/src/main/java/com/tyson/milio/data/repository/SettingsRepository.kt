package com.tyson.milio.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

data class UserSettings(
    val workHourlyRate: Double = 25.0,
    val medicationReminderTime: String = "08:30",
    val medicationName: String = "Daily Medication",
    val notificationsEnabled: Boolean = true,
    val medicationRemindersEnabled: Boolean = true,
    val scheduleRemindersEnabled: Boolean = true,
    val streakAlertsEnabled: Boolean = true,
    val darkModeEnabled: Boolean? = null, // null = system default
    val gymDays: Set<Int> = setOf(1, 2, 4, 5), // Mon, Tue, Thu, Fri
    val dockApps: List<String> = listOf(
        "com.google.android.dialer",
        "com.google.android.apps.messaging",
        "com.android.chrome",
        "com.google.android.gm"
    ) // Package names for dock apps
)

@Singleton
class SettingsRepository @Inject constructor(
    private val dataStore: DataStore<Preferences>
) {
    private object PreferencesKeys {
        val WORK_HOURLY_RATE = doublePreferencesKey("work_hourly_rate")
        val MEDICATION_REMINDER_TIME = stringPreferencesKey("medication_reminder_time")
        val MEDICATION_NAME = stringPreferencesKey("medication_name")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val MEDICATION_REMINDERS_ENABLED = booleanPreferencesKey("medication_reminders_enabled")
        val SCHEDULE_REMINDERS_ENABLED = booleanPreferencesKey("schedule_reminders_enabled")
        val STREAK_ALERTS_ENABLED = booleanPreferencesKey("streak_alerts_enabled")
        val DARK_MODE_ENABLED = stringPreferencesKey("dark_mode") // "true", "false", or "system"
        val GYM_DAYS = stringSetPreferencesKey("gym_days")
        val DOCK_APPS = stringSetPreferencesKey("dock_apps")
    }

    val settings: Flow<UserSettings> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { preferences ->
            UserSettings(
                workHourlyRate = preferences[PreferencesKeys.WORK_HOURLY_RATE] ?: 25.0,
                medicationReminderTime = preferences[PreferencesKeys.MEDICATION_REMINDER_TIME] ?: "08:30",
                medicationName = preferences[PreferencesKeys.MEDICATION_NAME] ?: "Daily Medication",
                notificationsEnabled = preferences[PreferencesKeys.NOTIFICATIONS_ENABLED] ?: true,
                medicationRemindersEnabled = preferences[PreferencesKeys.MEDICATION_REMINDERS_ENABLED] ?: true,
                scheduleRemindersEnabled = preferences[PreferencesKeys.SCHEDULE_REMINDERS_ENABLED] ?: true,
                streakAlertsEnabled = preferences[PreferencesKeys.STREAK_ALERTS_ENABLED] ?: true,
                darkModeEnabled = when (preferences[PreferencesKeys.DARK_MODE_ENABLED]) {
                    "true" -> true
                    "false" -> false
                    else -> null
                },
                gymDays = preferences[PreferencesKeys.GYM_DAYS]?.map { it.toInt() }?.toSet()
                    ?: setOf(1, 2, 4, 5),
                dockApps = preferences[PreferencesKeys.DOCK_APPS]?.toList()
                    ?: listOf(
                        "com.google.android.dialer",
                        "com.google.android.apps.messaging",
                        "com.android.chrome",
                        "com.google.android.gm"
                    )
            )
        }

    suspend fun updateWorkHourlyRate(rate: Double) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.WORK_HOURLY_RATE] = rate
        }
    }

    suspend fun updateMedicationReminderTime(time: String) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.MEDICATION_REMINDER_TIME] = time
        }
    }

    suspend fun updateMedicationName(name: String) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.MEDICATION_NAME] = name
        }
    }

    suspend fun updateNotificationsEnabled(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.NOTIFICATIONS_ENABLED] = enabled
        }
    }

    suspend fun updateMedicationRemindersEnabled(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.MEDICATION_REMINDERS_ENABLED] = enabled
        }
    }

    suspend fun updateScheduleRemindersEnabled(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.SCHEDULE_REMINDERS_ENABLED] = enabled
        }
    }

    suspend fun updateStreakAlertsEnabled(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.STREAK_ALERTS_ENABLED] = enabled
        }
    }

    suspend fun updateDarkMode(enabled: Boolean?) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.DARK_MODE_ENABLED] = when (enabled) {
                true -> "true"
                false -> "false"
                null -> "system"
            }
        }
    }

    suspend fun updateGymDays(days: Set<Int>) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.GYM_DAYS] = days.map { it.toString() }.toSet()
        }
    }

    suspend fun updateDockApps(apps: List<String>) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.DOCK_APPS] = apps.toSet()
        }
    }

    suspend fun addDockApp(packageName: String) {
        dataStore.edit { preferences ->
            val current = preferences[PreferencesKeys.DOCK_APPS]?.toMutableList()
                ?: mutableListOf()
            if (packageName !in current && current.size < 5) {
                current.add(packageName)
                preferences[PreferencesKeys.DOCK_APPS] = current.toSet()
            }
        }
    }

    suspend fun removeDockApp(packageName: String) {
        dataStore.edit { preferences ->
            val current = preferences[PreferencesKeys.DOCK_APPS]?.toMutableList()
                ?: mutableListOf()
            current.remove(packageName)
            preferences[PreferencesKeys.DOCK_APPS] = current.toSet()
        }
    }
}
