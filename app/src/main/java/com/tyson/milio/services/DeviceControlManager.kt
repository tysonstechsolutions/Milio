package com.tyson.milio.services

import android.app.admin.DeviceAdminReceiver
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.UserManager
import android.provider.Settings
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Device control manager for advanced device management.
 * Features:
 * - Lock device
 * - Block/restrict apps
 * - Bedtime mode (force lock)
 * - App usage limits
 */
class DeviceControlManager(private val context: Context) {

    companion object {
        private const val TAG = "DeviceControlManager"
        private var instance: DeviceControlManager? = null

        fun getInstance(context: Context): DeviceControlManager {
            return instance ?: DeviceControlManager(context.applicationContext).also {
                instance = it
            }
        }
    }

    private val devicePolicyManager = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
    private val componentName = ComponentName(context, MilioDeviceAdminReceiver::class.java)

    // State
    private val _isDeviceAdmin = MutableStateFlow(false)
    val isDeviceAdmin: StateFlow<Boolean> = _isDeviceAdmin.asStateFlow()

    private val _bedtimeModeEnabled = MutableStateFlow(false)
    val bedtimeModeEnabled: StateFlow<Boolean> = _bedtimeModeEnabled.asStateFlow()

    private val _blockedApps = MutableStateFlow<Set<String>>(emptySet())
    val blockedApps: StateFlow<Set<String>> = _blockedApps.asStateFlow()

    private val _appTimeLimits = MutableStateFlow<Map<String, Int>>(emptyMap())
    val appTimeLimits: StateFlow<Map<String, Int>> = _appTimeLimits.asStateFlow() // Package -> minutes

    private val _appUsageToday = MutableStateFlow<Map<String, Int>>(emptyMap())
    val appUsageToday: StateFlow<Map<String, Int>> = _appUsageToday.asStateFlow() // Package -> minutes used

    init {
        checkDeviceAdminStatus()
        initializeDefaults()
    }

    private fun checkDeviceAdminStatus() {
        _isDeviceAdmin.value = devicePolicyManager.isAdminActive(componentName)
    }

    private fun initializeDefaults() {
        // Default blocked apps (can be overridden in settings)
        _blockedApps.value = setOf(
            // None by default - user chooses
        )

        // Default time limits (minutes per day)
        _appTimeLimits.value = mapOf(
            "com.instagram.android" to 30,
            "com.twitter.android" to 30,
            "com.reddit.frontpage" to 30,
            "com.zhiliaoapp.musically" to 30, // TikTok
            "com.facebook.katana" to 30,
            "com.google.android.youtube" to 60,
        )
    }

    /**
     * Get intent to enable device admin.
     */
    fun getDeviceAdminIntent(): Intent {
        return Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
            putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, componentName)
            putExtra(
                DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                "Milio needs device admin permission to lock your phone at bedtime and enforce focus mode."
            )
        }
    }

    /**
     * Lock the device immediately.
     */
    fun lockDevice(): Boolean {
        if (!_isDeviceAdmin.value) {
            Log.w(TAG, "Cannot lock device - not a device admin")
            // Try using accessibility service instead
            return false
        }

        return try {
            devicePolicyManager.lockNow()
            Log.i(TAG, "Device locked")
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to lock device", e)
            false
        }
    }

    /**
     * Enable bedtime mode - locks device and prevents unlocking until morning.
     */
    fun enableBedtimeMode(unlockTime: Long) {
        _bedtimeModeEnabled.value = true
        Log.i(TAG, "Bedtime mode enabled until ${java.util.Date(unlockTime)}")

        // Lock the device
        lockDevice()

        // Note: True "kiosk mode" or preventing unlock requires device owner permissions
        // which can only be granted via ADB or during device setup.
        // For now, we use a softer approach - lock + notifications
    }

    /**
     * Disable bedtime mode.
     */
    fun disableBedtimeMode() {
        _bedtimeModeEnabled.value = false
        Log.i(TAG, "Bedtime mode disabled")
    }

    /**
     * Block an app from being opened.
     */
    fun blockApp(packageName: String) {
        _blockedApps.value = _blockedApps.value + packageName
        Log.i(TAG, "Blocked app: $packageName")
    }

    /**
     * Unblock an app.
     */
    fun unblockApp(packageName: String) {
        _blockedApps.value = _blockedApps.value - packageName
        Log.i(TAG, "Unblocked app: $packageName")
    }

    /**
     * Check if an app is blocked.
     */
    fun isAppBlocked(packageName: String): Boolean {
        return packageName in _blockedApps.value
    }

    /**
     * Set time limit for an app (minutes per day).
     */
    fun setAppTimeLimit(packageName: String, minutes: Int) {
        _appTimeLimits.value = _appTimeLimits.value + (packageName to minutes)
        Log.i(TAG, "Set time limit for $packageName: $minutes minutes")
    }

    /**
     * Remove time limit for an app.
     */
    fun removeAppTimeLimit(packageName: String) {
        _appTimeLimits.value = _appTimeLimits.value - packageName
        Log.i(TAG, "Removed time limit for $packageName")
    }

    /**
     * Check if app has exceeded its time limit.
     */
    fun isAppOverLimit(packageName: String): Boolean {
        val limit = _appTimeLimits.value[packageName] ?: return false
        val used = _appUsageToday.value[packageName] ?: 0
        return used >= limit
    }

    /**
     * Get remaining time for an app (in minutes).
     */
    fun getRemainingTime(packageName: String): Int? {
        val limit = _appTimeLimits.value[packageName] ?: return null
        val used = _appUsageToday.value[packageName] ?: 0
        return maxOf(0, limit - used)
    }

    /**
     * Record app usage (called by accessibility service).
     */
    fun recordAppUsage(packageName: String, seconds: Int) {
        val currentMinutes = _appUsageToday.value[packageName] ?: 0
        val newMinutes = currentMinutes + (seconds / 60)
        _appUsageToday.value = _appUsageToday.value + (packageName to newMinutes)
    }

    /**
     * Reset daily usage (call at midnight).
     */
    fun resetDailyUsage() {
        _appUsageToday.value = emptyMap()
        Log.i(TAG, "Daily usage reset")
    }

    /**
     * Force close an app.
     * Note: This requires accessibility service or root.
     */
    fun forceCloseApp(packageName: String): Boolean {
        Log.w(TAG, "Cannot force close app - no accessibility service")
        return false
    }

    /**
     * Set screen brightness.
     */
    fun setBrightness(level: Int): Boolean {
        return try {
            Settings.System.putInt(
                context.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS_MODE,
                Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL
            )
            Settings.System.putInt(
                context.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS,
                (level * 255 / 100).coerceIn(0, 255)
            )
            Log.i(TAG, "Set brightness to $level%")
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to set brightness", e)
            false
        }
    }

    /**
     * Set screen timeout.
     */
    fun setScreenTimeout(milliseconds: Int): Boolean {
        return try {
            Settings.System.putInt(
                context.contentResolver,
                Settings.System.SCREEN_OFF_TIMEOUT,
                milliseconds
            )
            Log.i(TAG, "Set screen timeout to ${milliseconds}ms")
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to set screen timeout", e)
            false
        }
    }
}

/**
 * Device Admin Receiver for Milio.
 * Enables device lock and other admin features.
 */
class MilioDeviceAdminReceiver : DeviceAdminReceiver() {

    companion object {
        private const val TAG = "MilioDeviceAdmin"
    }

    override fun onEnabled(context: Context, intent: Intent) {
        super.onEnabled(context, intent)
        Log.i(TAG, "Device admin enabled")
    }

    override fun onDisabled(context: Context, intent: Intent) {
        super.onDisabled(context, intent)
        Log.i(TAG, "Device admin disabled")
    }

    override fun onPasswordChanged(context: Context, intent: Intent, userHandle: android.os.UserHandle) {
        super.onPasswordChanged(context, intent, userHandle)
        Log.d(TAG, "Password changed")
    }

    override fun onPasswordFailed(context: Context, intent: Intent, userHandle: android.os.UserHandle) {
        super.onPasswordFailed(context, intent, userHandle)
        Log.d(TAG, "Password failed")
    }
}

/**
 * Focus session tracker.
 */
data class FocusSession(
    val startTime: Long,
    val endTime: Long?,
    val blockedApps: Set<String>,
    val interruptionCount: Int = 0
) {
    val durationMinutes: Int
        get() {
            val end = endTime ?: System.currentTimeMillis()
            return ((end - startTime) / 60_000).toInt()
        }

    val isActive: Boolean
        get() = endTime == null
}
