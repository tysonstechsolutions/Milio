package com.tyson.milio.launcher

import android.content.Context
import android.content.Intent
import android.graphics.drawable.Drawable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tyson.milio.ai.CoordinatorAgent
import com.tyson.milio.data.dao.BankingDao
import com.tyson.milio.data.dao.ScheduleBlockDao
import com.tyson.milio.data.dao.StreakDao
import com.tyson.milio.data.entities.MoneyBucket
import com.tyson.milio.data.entities.ScheduleBlock
import com.tyson.milio.data.entities.Streak
import com.tyson.milio.data.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*
import javax.inject.Inject

@HiltViewModel
class LauncherViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val scheduleBlockDao: ScheduleBlockDao,
    private val streakDao: StreakDao,
    private val bankingDao: BankingDao,
    private val appUsageManager: AppUsageManager,
    private val coordinatorAgent: CoordinatorAgent,
    private val medicationDao: com.tyson.milio.data.dao.MedicationDao,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(LauncherUiState())
    val uiState: StateFlow<LauncherUiState> = _uiState.asStateFlow()

    private val _showFocusModeOverlay = MutableStateFlow(false)
    val showFocusModeOverlay: StateFlow<Boolean> = _showFocusModeOverlay.asStateFlow()

    private val _focusModeApp = MutableStateFlow<AppInfo?>(null)
    val focusModeApp: StateFlow<AppInfo?> = _focusModeApp.asStateFlow()

    init {
        loadData()
        refreshOneThing()
        loadDockApps()
    }

    private fun loadDockApps() {
        viewModelScope.launch {
            settingsRepository.settings.collect { settings ->
                val dockAppInfos = settings.dockApps.mapNotNull { packageName ->
                    appUsageManager.getAllApps().find { it.packageName == packageName }
                }
                _uiState.update { it.copy(dockApps = dockAppInfos) }
            }
        }
    }

    fun addToDock(packageName: String) {
        viewModelScope.launch {
            settingsRepository.addDockApp(packageName)
        }
    }

    fun removeFromDock(packageName: String) {
        viewModelScope.launch {
            settingsRepository.removeDockApp(packageName)
        }
    }

    fun isInDock(packageName: String): Boolean {
        return _uiState.value.dockApps.any { it.packageName == packageName }
    }

    private fun loadData() {
        viewModelScope.launch {
            // Load current schedule block
            val calendar = Calendar.getInstance()
            val dayOfWeek = calendar.get(Calendar.DAY_OF_WEEK) - 1 // Adjust to 0-6

            scheduleBlockDao.getBlocksForDay(dayOfWeek).collect { blocks ->
                val currentTime = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
                val currentBlock = blocks.find { block ->
                    currentTime >= block.startTime && currentTime < block.endTime
                }
                val nextBlock = blocks.find { block ->
                    currentTime < block.startTime
                }

                _uiState.update { it.copy(
                    currentBlock = currentBlock,
                    nextBlock = nextBlock
                ) }
            }
        }

        viewModelScope.launch {
            // Load streaks
            streakDao.getAllStreaks().collect { streaks ->
                _uiState.update { it.copy(streaks = streaks) }
            }
        }

        viewModelScope.launch {
            // Load money buckets for Three Buckets visualization
            bankingDao.getActiveBuckets().collect { buckets ->
                _uiState.update { it.copy(moneyBuckets = buckets) }
            }
        }

        viewModelScope.launch {
            // Load total balance
            bankingDao.getTotalBalance().collect { balance ->
                _uiState.update { it.copy(totalBalance = balance ?: 0.0) }
            }
        }

        viewModelScope.launch {
            // Load total monthly bills
            bankingDao.getTotalMonthlyBills().collect { bills ->
                _uiState.update { it.copy(totalMonthlyBills = bills ?: 0.0) }
            }
        }

        // Load app usage stats
        loadAppUsageStats()
    }

    private fun loadAppUsageStats() {
        viewModelScope.launch {
            if (appUsageManager.hasUsageStatsPermission()) {
                val screenTime = appUsageManager.getTodayScreenTime()
                val predictedApps = appUsageManager.getPredictedApps()
                val allApps = appUsageManager.getAllApps()

                _uiState.update { it.copy(
                    hasUsageStatsPermission = true,
                    todayScreenTime = screenTime,
                    predictedApps = predictedApps,
                    allApps = allApps
                ) }
            } else {
                _uiState.update { it.copy(hasUsageStatsPermission = false) }
            }
        }
    }

    private fun refreshOneThing() {
        viewModelScope.launch {
            val recommendation = coordinatorAgent.getOneThing()
            _uiState.update { it.copy(oneThing = recommendation) }
        }
    }

    fun logMedicationTaken() {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            // Use consistent timestamp for start of day (matching CoordinatorAgent)
            val startOfDay = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis

            // Update or insert medication log
            val log = com.tyson.milio.data.entities.MedicationLog(
                scheduledTime = startOfDay,
                actionTime = now,
                status = com.tyson.milio.data.entities.MedicationStatus.TAKEN
            )
            medicationDao.insertLog(log)

            // Small delay to ensure database write completes
            kotlinx.coroutines.delay(100)

            // Refresh the one thing to get next recommendation
            refreshOneThing()
        }
    }

    fun launchApp(packageName: String) {
        viewModelScope.launch {
            // Check if this is a time-sink app and focus mode is enabled
            if (_uiState.value.focusModeEnabled && appUsageManager.isTimeSinkApp(packageName)) {
                // Show friction overlay instead of launching immediately
                val app = _uiState.value.allApps.find { it.packageName == packageName }
                _focusModeApp.value = app
                _showFocusModeOverlay.value = true
                return@launch
            }

            doLaunchApp(packageName)
        }
    }

    fun confirmLaunchTimeSinkApp() {
        val app = _focusModeApp.value
        _showFocusModeOverlay.value = false
        _focusModeApp.value = null
        app?.let { doLaunchApp(it.packageName) }
    }

    fun cancelLaunchTimeSinkApp() {
        _showFocusModeOverlay.value = false
        _focusModeApp.value = null
    }

    private fun doLaunchApp(packageName: String) {
        try {
            val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName)
            launchIntent?.let {
                it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(it)
            }
        } catch (e: Exception) {
            // Handle launch error
        }
    }

    fun toggleFocusMode() {
        _uiState.update { it.copy(focusModeEnabled = !it.focusModeEnabled) }
    }

    fun requestUsageStatsPermission(): Intent {
        return appUsageManager.getUsageStatsSettingsIntent()
    }

    fun refreshUsageStats() {
        loadAppUsageStats()
    }

    fun formatDuration(ms: Long): String {
        return appUsageManager.formatDuration(ms)
    }

    fun getCurrentTimeFormatted(): String {
        return SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date())
    }

    fun getCurrentDateFormatted(): String {
        return SimpleDateFormat("EEEE, MMMM d", Locale.getDefault()).format(Date())
    }

    fun getTimeUntilNextBlock(): String? {
        val nextBlock = _uiState.value.nextBlock ?: return null
        val currentTime = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())

        val currentParts = currentTime.split(":")
        val nextParts = nextBlock.startTime.split(":")

        val currentMinutes = currentParts[0].toInt() * 60 + currentParts[1].toInt()
        val nextMinutes = nextParts[0].toInt() * 60 + nextParts[1].toInt()

        val diffMinutes = nextMinutes - currentMinutes
        return when {
            diffMinutes <= 0 -> null
            diffMinutes < 60 -> "in ${diffMinutes}m"
            else -> "in ${diffMinutes / 60}h ${diffMinutes % 60}m"
        }
    }
}

data class LauncherUiState(
    // Schedule
    val currentBlock: ScheduleBlock? = null,
    val nextBlock: ScheduleBlock? = null,

    // Streaks
    val streaks: List<Streak> = emptyList(),

    // Money - Three Buckets
    val totalBalance: Double = 0.0,
    val totalMonthlyBills: Double = 0.0,
    val moneyBuckets: List<MoneyBucket> = emptyList(),

    // App Usage
    val hasUsageStatsPermission: Boolean = false,
    val todayScreenTime: Long = 0L,
    val predictedApps: List<AppUsageInfo> = emptyList(),
    val allApps: List<AppInfo> = emptyList(),

    // Dock Apps (customizable favorites)
    val dockApps: List<AppInfo> = emptyList(),

    // Focus Mode
    val focusModeEnabled: Boolean = true,

    // One Thing (Coordinator)
    val oneThing: CoordinatorAgent.Recommendation? = null
) {
    // Three Buckets calculation
    val billsBucket: Double
        get() = totalMonthlyBills

    val savingsBucket: Double
        get() = moneyBuckets.filter { it.name.contains("Emergency", ignoreCase = true) ||
                                      it.name.contains("Savings", ignoreCase = true) }
                           .sumOf { it.currentAmount }

    val spendingBucket: Double
        get() {
            val reserved = billsBucket + savingsBucket
            return maxOf(0.0, totalBalance - reserved)
        }
}
