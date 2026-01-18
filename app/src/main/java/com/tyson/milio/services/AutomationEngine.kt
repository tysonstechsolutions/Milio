package com.tyson.milio.services

import android.content.Context
import android.content.Intent
import android.location.Location
import android.media.AudioManager
import android.net.wifi.WifiManager
import android.os.BatteryManager
import android.provider.Settings
import android.util.Log
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.*

/**
 * Automation engine for trigger-based actions.
 * Like Tasker/IFTTT but built into Milio.
 */
class AutomationEngine(private val context: Context) {

    companion object {
        private const val TAG = "AutomationEngine"
        private var instance: AutomationEngine? = null

        fun getInstance(context: Context): AutomationEngine {
            return instance ?: AutomationEngine(context.applicationContext).also {
                instance = it
            }
        }
    }

    private val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())

    private val _automations = MutableStateFlow<List<Automation>>(emptyList())
    val automations: StateFlow<List<Automation>> = _automations.asStateFlow()

    private val _lastTriggered = MutableStateFlow<Map<String, Long>>(emptyMap())
    val lastTriggered: StateFlow<Map<String, Long>> = _lastTriggered.asStateFlow()

    // Current context for trigger evaluation
    private var currentLocation: Location? = null
    private var currentBatteryLevel: Int = 100
    private var currentApp: String = ""
    private var isCharging: Boolean = false
    private var currentHour: Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)

    init {
        // Start monitoring loop
        startMonitoring()

        // Initialize with default automations
        initializeDefaults()
    }

    private fun initializeDefaults() {
        val defaults = listOf(
            // When arriving at Walmart, enable driving mode
            Automation(
                id = "walmart_arrival",
                name = "Walmart Arrival",
                description = "Enable driving mode when arriving at Walmart",
                trigger = Trigger.LocationArrival(
                    latitude = 38.3170, // Mount Vernon Walmart (example)
                    longitude = -88.9034,
                    radiusMeters = 200f
                ),
                actions = listOf(
                    Action.SetDrivingMode(true),
                    Action.ShowNotification("Milio", "Driving mode enabled - at Walmart")
                ),
                isEnabled = true
            ),

            // At bedtime, lock phone and enable DND
            Automation(
                id = "bedtime",
                name = "Bedtime Routine",
                description = "Lock phone at 11:30 PM",
                trigger = Trigger.TimeOfDay(hour = 23, minute = 30),
                actions = listOf(
                    Action.ShowNotification("Milio", "Bedtime! Locking phone in 5 minutes..."),
                    Action.LockDevice
                ),
                isEnabled = true
            ),

            // When battery low, reduce brightness
            Automation(
                id = "battery_saver",
                name = "Battery Saver",
                description = "Reduce brightness when battery below 20%",
                trigger = Trigger.BatteryLevel(threshold = 20, isBelow = true),
                actions = listOf(
                    Action.SetBrightness(30),
                    Action.ShowNotification("Milio", "Battery low - reducing brightness")
                ),
                isEnabled = true
            ),

            // When Work earnings hit target, celebrate
            Automation(
                id = "work_goal",
                name = "Work Daily Goal",
                description = "Notify when daily earnings hit $150",
                trigger = Trigger.WorkEarningsGoal(amount = 150.0),
                actions = listOf(
                    Action.ShowNotification("Milio", "You hit your $150 goal! Great work!"),
                    Action.Vibrate(pattern = longArrayOf(0, 200, 100, 200, 100, 200))
                ),
                isEnabled = true
            ),

            // Morning alarm follow-up
            Automation(
                id = "morning_wakeup",
                name = "Morning Wake-up",
                description = "Start morning routine at 8 AM",
                trigger = Trigger.TimeOfDay(hour = 8, minute = 0),
                actions = listOf(
                    Action.ShowNotification("Milio", "Good morning! Time for your routine."),
                    Action.SetDrivingMode(false)
                ),
                isEnabled = true
            ),

            // When opening distracting apps during work hours
            Automation(
                id = "focus_guard",
                name = "Focus Guard",
                description = "Warn when opening distracting apps during work hours",
                trigger = Trigger.AppOpened(packages = listOf(
                    "com.instagram.android",
                    "com.twitter.android",
                    "com.reddit.frontpage",
                    "com.zhiliaoapp.musically"
                )),
                actions = listOf(
                    Action.ShowNotification("Milio", "Focus! You have deliveries to do."),
                    Action.Vibrate(pattern = longArrayOf(0, 500))
                ),
                isEnabled = true,
                conditions = listOf(
                    Condition.TimeRange(startHour = 9, endHour = 21) // Work hours
                )
            )
        )

        _automations.value = defaults
    }

    private fun startMonitoring() {
        // Time-based trigger check (every minute)
        scope.launch {
            while (isActive) {
                delay(60_000) // Check every minute
                checkTimeTriggers()
            }
        }

        // Battery monitoring
        scope.launch {
            while (isActive) {
                delay(300_000) // Check every 5 minutes
                checkBatteryTriggers()
            }
        }
    }

    fun updateLocation(location: Location) {
        currentLocation = location
        checkLocationTriggers()
    }

    fun updateBattery(level: Int, isCharging: Boolean) {
        val wasLow = currentBatteryLevel <= 20
        currentBatteryLevel = level
        this.isCharging = isCharging

        val isLow = level <= 20
        if (wasLow != isLow) {
            checkBatteryTriggers()
        }
    }

    fun updateCurrentApp(packageName: String) {
        val previousApp = currentApp
        currentApp = packageName

        if (previousApp != packageName) {
            checkAppTriggers(packageName)
        }
    }

    fun updateWorkEarnings(todayEarnings: Double) {
        checkWorkEarningsTriggers(todayEarnings)
    }

    private fun checkTimeTriggers() {
        val calendar = Calendar.getInstance()
        val hour = calendar.get(Calendar.HOUR_OF_DAY)
        val minute = calendar.get(Calendar.MINUTE)

        _automations.value
            .filter { it.isEnabled }
            .filter { it.trigger is Trigger.TimeOfDay }
            .forEach { automation ->
                val trigger = automation.trigger as Trigger.TimeOfDay
                if (trigger.hour == hour && trigger.minute == minute) {
                    if (checkConditions(automation)) {
                        executeAutomation(automation)
                    }
                }
            }
    }

    private fun checkLocationTriggers() {
        val location = currentLocation ?: return

        _automations.value
            .filter { it.isEnabled }
            .filter { it.trigger is Trigger.LocationArrival }
            .forEach { automation ->
                val trigger = automation.trigger as Trigger.LocationArrival
                val targetLocation = Location("").apply {
                    latitude = trigger.latitude
                    longitude = trigger.longitude
                }

                val distance = location.distanceTo(targetLocation)
                if (distance <= trigger.radiusMeters) {
                    if (checkConditions(automation) && !wasRecentlyTriggered(automation.id)) {
                        executeAutomation(automation)
                    }
                }
            }
    }

    private fun checkBatteryTriggers() {
        _automations.value
            .filter { it.isEnabled }
            .filter { it.trigger is Trigger.BatteryLevel }
            .forEach { automation ->
                val trigger = automation.trigger as Trigger.BatteryLevel
                val shouldTrigger = if (trigger.isBelow) {
                    currentBatteryLevel <= trigger.threshold
                } else {
                    currentBatteryLevel >= trigger.threshold
                }

                if (shouldTrigger && checkConditions(automation) && !wasRecentlyTriggered(automation.id)) {
                    executeAutomation(automation)
                }
            }
    }

    private fun checkAppTriggers(packageName: String) {
        _automations.value
            .filter { it.isEnabled }
            .filter { it.trigger is Trigger.AppOpened }
            .forEach { automation ->
                val trigger = automation.trigger as Trigger.AppOpened
                if (packageName in trigger.packages) {
                    if (checkConditions(automation) && !wasRecentlyTriggered(automation.id, cooldownMs = 300_000)) {
                        executeAutomation(automation)
                    }
                }
            }
    }

    private fun checkWorkEarningsTriggers(earnings: Double) {
        _automations.value
            .filter { it.isEnabled }
            .filter { it.trigger is Trigger.WorkEarningsGoal }
            .forEach { automation ->
                val trigger = automation.trigger as Trigger.WorkEarningsGoal
                if (earnings >= trigger.amount) {
                    if (checkConditions(automation) && !wasRecentlyTriggered(automation.id, cooldownMs = 86400_000)) { // Once per day
                        executeAutomation(automation)
                    }
                }
            }
    }

    private fun checkConditions(automation: Automation): Boolean {
        return automation.conditions.all { condition ->
            when (condition) {
                is Condition.TimeRange -> {
                    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
                    hour in condition.startHour..condition.endHour
                }
                is Condition.DayOfWeek -> {
                    val day = Calendar.getInstance().get(Calendar.DAY_OF_WEEK)
                    day in condition.days
                }
                is Condition.BatteryAbove -> currentBatteryLevel >= condition.threshold
                is Condition.IsCharging -> isCharging == condition.charging
                is Condition.DrivingMode -> SmsCallManager.isDrivingMode.value == condition.enabled
            }
        }
    }

    private fun wasRecentlyTriggered(automationId: String, cooldownMs: Long = 60_000): Boolean {
        val lastTime = _lastTriggered.value[automationId] ?: return false
        return System.currentTimeMillis() - lastTime < cooldownMs
    }

    private fun executeAutomation(automation: Automation) {
        Log.i(TAG, "Executing automation: ${automation.name}")

        // Update last triggered
        _lastTriggered.value = _lastTriggered.value + (automation.id to System.currentTimeMillis())

        automation.actions.forEach { action ->
            executeAction(action)
        }
    }

    private fun executeAction(action: Action) {
        when (action) {
            is Action.ShowNotification -> {
                // Use Android notification manager
                Log.i(TAG, "Notification: ${action.title} - ${action.message}")
                // TODO: Implement actual notification
            }

            is Action.SetDrivingMode -> {
                SmsCallManager.setDrivingMode(action.enabled)
            }

            is Action.LockDevice -> {
                // MilioAccessibilityService.getInstance()?.lockScreen()
            }

            is Action.SetBrightness -> {
                try {
                    Settings.System.putInt(
                        context.contentResolver,
                        Settings.System.SCREEN_BRIGHTNESS,
                        (action.level * 255 / 100)
                    )
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to set brightness", e)
                }
            }

            is Action.SetVolume -> {
                val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
                val maxVolume = audioManager.getStreamMaxVolume(AudioManager.STREAM_RING)
                audioManager.setStreamVolume(
                    AudioManager.STREAM_RING,
                    (action.level * maxVolume / 100),
                    0
                )
            }

            is Action.Vibrate -> {
                val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as android.os.Vibrator
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                    vibrator.vibrate(android.os.VibrationEffect.createWaveform(action.pattern, -1))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(action.pattern, -1)
                }
            }

            is Action.LaunchApp -> {
                val launchIntent = context.packageManager.getLaunchIntentForPackage(action.packageName)
                launchIntent?.let {
                    it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(it)
                }
            }

            is Action.SendSms -> {
                SmsCallManager.sendSms(context, action.phoneNumber, action.message)
            }

            is Action.ToggleWifi -> {
                // Note: Requires CHANGE_WIFI_STATE permission
                val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
                @Suppress("DEPRECATION")
                wifiManager.isWifiEnabled = action.enabled
            }
        }
    }

    fun addAutomation(automation: Automation) {
        _automations.value = _automations.value + automation
    }

    fun removeAutomation(id: String) {
        _automations.value = _automations.value.filter { it.id != id }
    }

    fun toggleAutomation(id: String) {
        _automations.value = _automations.value.map {
            if (it.id == id) it.copy(isEnabled = !it.isEnabled) else it
        }
    }

    fun shutdown() {
        scope.cancel()
    }
}

/**
 * Represents an automation rule.
 */
@Serializable
data class Automation(
    val id: String,
    val name: String,
    val description: String,
    val trigger: Trigger,
    val actions: List<Action>,
    val conditions: List<Condition> = emptyList(),
    val isEnabled: Boolean = true
)

/**
 * Trigger types for automations.
 */
@Serializable
sealed class Trigger {
    @Serializable
    data class TimeOfDay(val hour: Int, val minute: Int) : Trigger()

    @Serializable
    data class LocationArrival(
        val latitude: Double,
        val longitude: Double,
        val radiusMeters: Float = 100f,
        val name: String = ""
    ) : Trigger()

    @Serializable
    data class LocationDeparture(
        val latitude: Double,
        val longitude: Double,
        val radiusMeters: Float = 100f,
        val name: String = ""
    ) : Trigger()

    @Serializable
    data class BatteryLevel(val threshold: Int, val isBelow: Boolean) : Trigger()

    @Serializable
    data class AppOpened(val packages: List<String>) : Trigger()

    @Serializable
    data class WorkEarningsGoal(val amount: Double) : Trigger()

    @Serializable
    data class SmsReceived(val fromPattern: String = ".*") : Trigger()

    @Serializable
    data class Charging(val started: Boolean) : Trigger()
}

/**
 * Actions that can be performed.
 */
@Serializable
sealed class Action {
    @Serializable
    data class ShowNotification(val title: String, val message: String) : Action()

    @Serializable
    data class SetDrivingMode(val enabled: Boolean) : Action()

    @Serializable
    data object LockDevice : Action()

    @Serializable
    data class SetBrightness(val level: Int) : Action() // 0-100

    @Serializable
    data class SetVolume(val level: Int) : Action() // 0-100

    @Serializable
    data class Vibrate(val pattern: LongArray) : Action() {
        override fun equals(other: Any?) = other is Vibrate && pattern.contentEquals(other.pattern)
        override fun hashCode() = pattern.contentHashCode()
    }

    @Serializable
    data class LaunchApp(val packageName: String) : Action()

    @Serializable
    data class SendSms(val phoneNumber: String, val message: String) : Action()

    @Serializable
    data class ToggleWifi(val enabled: Boolean) : Action()
}

/**
 * Conditions that must be met for automation to run.
 */
@Serializable
sealed class Condition {
    @Serializable
    data class TimeRange(val startHour: Int, val endHour: Int) : Condition()

    @Serializable
    data class DayOfWeek(val days: List<Int>) : Condition() // 1=Sunday, 7=Saturday

    @Serializable
    data class BatteryAbove(val threshold: Int) : Condition()

    @Serializable
    data class IsCharging(val charging: Boolean) : Condition()

    @Serializable
    data class DrivingMode(val enabled: Boolean) : Condition()
}
