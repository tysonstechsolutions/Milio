package com.tyson.milio.features.schedule

import android.util.Log
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tyson.milio.core.Constants
import com.tyson.milio.data.entities.ScheduleBlock
import com.tyson.milio.data.entities.TaskCategory
import com.tyson.milio.data.entities.WeatherCache
import com.tyson.milio.data.repository.MilioRepository
import com.tyson.milio.services.WeatherService
import com.tyson.milio.ui.theme.*
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*
import javax.inject.Inject

private const val TAG = "ScheduleViewModel"

data class ScheduleUiState(
    val currentTime: String = "",
    val dayOfWeek: String = "",
    val dateFormatted: String = "",
    val isGymDay: Boolean = false,
    val workoutType: String? = null,
    val scheduleBlocks: List<ScheduleBlockWithStatus> = emptyList(),
    val currentBlockIndex: Int = -1,
    val tasksCompleted: Int = 0,
    val tasksTotal: Int = 0,
    val workHoursToday: Double = 0.0,
    val workEarningsToday: Double = 0.0,
    val medicationTaken: Boolean = false,
    val streaks: Map<String, Int> = emptyMap(),
    val isLoading: Boolean = true,
    val error: String? = null,
    // Multi-day view
    val selectedDayOffset: Int = 0,  // 0 = today, 1 = tomorrow, etc.
    val availableDays: List<DayInfo> = emptyList(),
    val weather: WeatherCache? = null,
    val weekWeather: List<WeatherCache> = emptyList(),
    val freeTimeSlots: List<TimeSlot> = emptyList()
)

data class DayInfo(
    val dayOffset: Int,
    val dayName: String,
    val dateFormatted: String,
    val isToday: Boolean,
    val isGymDay: Boolean,
    val weather: WeatherCache? = null,
    val hasWeatherWarning: Boolean = false
)

data class TimeSlot(
    val startTime: String,
    val endTime: String,
    val durationMinutes: Int
)

data class ScheduleBlockWithStatus(
    val block: ScheduleBlock,
    val status: BlockStatus,
    val isCurrentBlock: Boolean
)

enum class BlockStatus {
    UPCOMING, CURRENT, COMPLETED, SKIPPED
}

@HiltViewModel
class ScheduleViewModel @Inject constructor(
    private val repository: MilioRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ScheduleUiState())
    val uiState: StateFlow<ScheduleUiState> = _uiState.asStateFlow()

    // Thread-safe date formatters - created per use to avoid thread safety issues
    private fun createTimeFormat(): SimpleDateFormat =
        SimpleDateFormat("h:mm a", Locale.US)
    private fun createDateFormat(): SimpleDateFormat =
        SimpleDateFormat("EEEE, MMMM d", Locale.US)

    private val dayNames = arrayOf("Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday")
    private val workoutTypes = mapOf(
        1 to "Push Day",
        2 to "Pull Day",
        4 to "Leg Day",
        5 to "Full Body"
    )

    private var timeUpdateJob: Job? = null
    private var lastLoadedDayOfWeek: Int = -1

    init {
        loadSchedule()
        startTimeUpdates()
        loadWeather()
        initAvailableDays()
    }

    /**
     * Load weather data for the week.
     */
    private fun loadWeather() {
        viewModelScope.launch {
            WeatherService.fetchWeather()
            WeatherService.weekForecast.collect { forecast ->
                _uiState.update { state ->
                    val updatedDays = state.availableDays.mapIndexed { index, day ->
                        val weather = forecast.getOrNull(index)
                        val hasWarning = weather?.let { WeatherService.shouldCancelOutdoorActivity(it) } != null
                        day.copy(weather = weather, hasWeatherWarning = hasWarning)
                    }
                    state.copy(
                        weekWeather = forecast,
                        weather = forecast.getOrNull(state.selectedDayOffset),
                        availableDays = updatedDays
                    )
                }
            }
        }
    }

    /**
     * Initialize the available days for the week view.
     */
    private fun initAvailableDays() {
        val calendar = Calendar.getInstance()
        val days = (0..6).map { offset ->
            calendar.timeInMillis = System.currentTimeMillis() + (offset * 24 * 60 * 60 * 1000L)
            val dayOfWeek = calendar.get(Calendar.DAY_OF_WEEK) - 1
            DayInfo(
                dayOffset = offset,
                dayName = if (offset == 0) "Today" else if (offset == 1) "Tomorrow" else dayNames[dayOfWeek],
                dateFormatted = SimpleDateFormat("MMM d", Locale.US).format(calendar.time),
                isToday = offset == 0,
                isGymDay = dayOfWeek in Constants.GymDays.GYM_DAYS
            )
        }
        _uiState.update { it.copy(availableDays = days) }
    }

    /**
     * Select a different day to view.
     */
    fun selectDay(dayOffset: Int) {
        if (dayOffset == _uiState.value.selectedDayOffset) return

        _uiState.update { it.copy(selectedDayOffset = dayOffset, isLoading = true) }
        loadScheduleForDay(dayOffset)
    }

    private fun loadSchedule() {
        val dayOfWeek = repository.getCurrentDayOfWeek()
        lastLoadedDayOfWeek = dayOfWeek

        viewModelScope.launch {
            try {
                combine(
                    repository.getScheduleBlocksForDay(dayOfWeek),
                    repository.getTotalHoursForDate(repository.getTodayDateMillis()),
                    repository.getTotalEarningsForDate(repository.getTodayDateMillis()),
                    repository.getAllStreaks()
                ) { blocks, hours, earnings, streaks ->
                    val isGymDay = dayOfWeek in Constants.GymDays.GYM_DAYS
                    val workoutType = workoutTypes[dayOfWeek]

                    val currentTimeMinutes = getCurrentTimeInMinutes()
                    val blocksWithStatus = blocks.sortedBy { it.startTime }.mapNotNull { block ->
                        val blockStartMinutes = parseTimeToMinutes(block.startTime)
                        val blockEndMinutes = parseTimeToMinutes(block.endTime)

                        // Skip blocks with invalid time parsing
                        if (blockStartMinutes == null || blockEndMinutes == null) {
                            Log.w(TAG, "Skipping block with invalid time: ${block.startTime} - ${block.endTime}")
                            return@mapNotNull null
                        }

                        val status = when {
                            currentTimeMinutes >= blockEndMinutes -> BlockStatus.COMPLETED
                            currentTimeMinutes >= blockStartMinutes -> BlockStatus.CURRENT
                            else -> BlockStatus.UPCOMING
                        }

                        ScheduleBlockWithStatus(
                            block = block,
                            status = status,
                            isCurrentBlock = status == BlockStatus.CURRENT
                        )
                    }

                    val currentBlockIndex = blocksWithStatus.indexOfFirst { it.isCurrentBlock }
                    val streakMap = streaks.associate { it.habitName to it.currentStreak }

                    _uiState.value.copy(
                        currentTime = createTimeFormat().format(Date()),
                        dayOfWeek = dayNames.getOrElse(dayOfWeek) { "Unknown" },
                        dateFormatted = createDateFormat().format(Date()),
                        isGymDay = isGymDay,
                        workoutType = workoutType,
                        scheduleBlocks = blocksWithStatus,
                        currentBlockIndex = currentBlockIndex,
                        workHoursToday = hours ?: 0.0,
                        workEarningsToday = earnings ?: 0.0,
                        streaks = streakMap,
                        isLoading = false,
                        error = null
                    )
                }.catch { e ->
                    Log.e(TAG, "Error loading schedule", e)
                    emit(_uiState.value.copy(
                        isLoading = false,
                        error = "Failed to load schedule: ${e.message}"
                    ))
                }.collect { state ->
                    _uiState.update { currentState ->
                        // Preserve availableDays and weather data that may have been set
                        state.copy(
                            availableDays = currentState.availableDays.ifEmpty { state.availableDays },
                            weekWeather = currentState.weekWeather.ifEmpty { state.weekWeather },
                            weather = currentState.weather ?: state.weather,
                            selectedDayOffset = currentState.selectedDayOffset
                        )
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Unexpected error in loadSchedule", e)
                _uiState.update { it.copy(
                    isLoading = false,
                    error = "Unexpected error: ${e.message}"
                ) }
            }
        }
    }

    /**
     * Starts periodic time updates using a controlled coroutine job.
     * Updates only the time display and checks if schedule needs refresh.
     */
    private fun startTimeUpdates() {
        timeUpdateJob?.cancel()
        timeUpdateJob = viewModelScope.launch {
            while (isActive) {
                delay(Constants.Schedule.TIME_UPDATE_INTERVAL_MS)

                // Update time display
                _uiState.update { it.copy(currentTime = createTimeFormat().format(Date())) }

                // Only reload full schedule if the day has changed
                val currentDayOfWeek = repository.getCurrentDayOfWeek()
                if (currentDayOfWeek != lastLoadedDayOfWeek) {
                    loadSchedule()
                } else {
                    // Just update block statuses based on current time
                    updateBlockStatuses()
                }
            }
        }
    }

    /**
     * Updates block statuses without reloading from database.
     */
    private fun updateBlockStatuses() {
        val currentTimeMinutes = getCurrentTimeInMinutes()
        _uiState.update { currentState ->
            val updatedBlocks = currentState.scheduleBlocks.map { blockWithStatus ->
                val blockStartMinutes = parseTimeToMinutes(blockWithStatus.block.startTime) ?: return@map blockWithStatus
                val blockEndMinutes = parseTimeToMinutes(blockWithStatus.block.endTime) ?: return@map blockWithStatus

                val newStatus = when {
                    currentTimeMinutes >= blockEndMinutes -> BlockStatus.COMPLETED
                    currentTimeMinutes >= blockStartMinutes -> BlockStatus.CURRENT
                    else -> BlockStatus.UPCOMING
                }

                blockWithStatus.copy(
                    status = newStatus,
                    isCurrentBlock = newStatus == BlockStatus.CURRENT
                )
            }

            val currentBlockIndex = updatedBlocks.indexOfFirst { it.isCurrentBlock }
            currentState.copy(
                scheduleBlocks = updatedBlocks,
                currentBlockIndex = currentBlockIndex
            )
        }
    }

    override fun onCleared() {
        super.onCleared()
        timeUpdateJob?.cancel()
    }

    private fun getCurrentTimeInMinutes(): Int {
        val calendar = Calendar.getInstance()
        return calendar.get(Calendar.HOUR_OF_DAY) * 60 + calendar.get(Calendar.MINUTE)
    }

    /**
     * Parses a time string in "HH:mm" format to minutes since midnight.
     * Returns null if the format is invalid.
     */
    private fun parseTimeToMinutes(time: String): Int? {
        return try {
            val parts = time.split(":")
            if (parts.size != 2) {
                Log.w(TAG, "Invalid time format: $time")
                return null
            }
            val hours = parts[0].toIntOrNull()
            val minutes = parts[1].toIntOrNull()
            if (hours == null || minutes == null || hours !in 0..23 || minutes !in 0..59) {
                Log.w(TAG, "Invalid time values in: $time")
                return null
            }
            hours * 60 + minutes
        } catch (e: Exception) {
            Log.w(TAG, "Error parsing time: $time", e)
            null
        }
    }

    /**
     * Returns the Compose Color for a given TaskCategory.
     * Uses colors defined in the theme for consistency.
     */
    fun getCategoryColor(category: TaskCategory): Color {
        return when (category) {
            TaskCategory.HEALTH -> CategoryHealth
            TaskCategory.FOOD -> CategoryFood
            TaskCategory.MONEY -> CategoryMoney
            TaskCategory.FITNESS -> CategoryFitness
            TaskCategory.HOME -> CategoryHome
            TaskCategory.PERSONAL -> CategoryPersonal
            TaskCategory.BUSINESS -> CategoryBusiness
            TaskCategory.GOLF -> CategoryGolf
        }
    }

    fun formatTimeRange(startTime: String, endTime: String): String {
        val startMinutes = parseTimeToMinutes(startTime) ?: return "$startTime - $endTime"
        val endMinutes = parseTimeToMinutes(endTime) ?: return "$startTime - $endTime"

        val startHour = startMinutes / 60
        val startMin = startMinutes % 60
        val endHour = endMinutes / 60
        val endMin = endMinutes % 60

        val startAmPm = if (startHour < 12) "am" else "pm"
        val endAmPm = if (endHour < 12) "am" else "pm"

        val displayStartHour = when {
            startHour == 0 -> 12
            startHour > 12 -> startHour - 12
            else -> startHour
        }
        val displayEndHour = when {
            endHour == 0 -> 12
            endHour > 12 -> endHour - 12
            else -> endHour
        }

        val startStr = if (startMin == 0) "$displayStartHour$startAmPm" else "$displayStartHour:${startMin.toString().padStart(2, '0')}$startAmPm"
        val endStr = if (endMin == 0) "$displayEndHour$endAmPm" else "$displayEndHour:${endMin.toString().padStart(2, '0')}$endAmPm"

        return "$startStr - $endStr"
    }

    /**
     * Clears any error state.
     */
    fun clearError() {
        _uiState.update { it.copy(error = null) }
    }

    /**
     * Forces a full schedule reload.
     */
    fun refresh() {
        _uiState.update { it.copy(isLoading = true, error = null) }
        loadSchedule()
        loadWeather()
    }

    /**
     * Load schedule for a specific day offset from today.
     */
    private fun loadScheduleForDay(dayOffset: Int) {
        val calendar = Calendar.getInstance()
        calendar.add(Calendar.DAY_OF_YEAR, dayOffset)
        val targetDayOfWeek = calendar.get(Calendar.DAY_OF_WEEK) - 1 // Convert to 0-6

        viewModelScope.launch {
            try {
                repository.getScheduleBlocksForDay(targetDayOfWeek).collect { blocks ->
                    val isGymDay = targetDayOfWeek in Constants.GymDays.GYM_DAYS
                    val workoutType = workoutTypes[targetDayOfWeek]

                    // For future days, all blocks are UPCOMING
                    val blocksWithStatus = blocks.sortedBy { it.startTime }.mapNotNull { block ->
                        val blockStartMinutes = parseTimeToMinutes(block.startTime) ?: return@mapNotNull null
                        val blockEndMinutes = parseTimeToMinutes(block.endTime) ?: return@mapNotNull null

                        val status = if (dayOffset == 0) {
                            val currentTimeMinutes = getCurrentTimeInMinutes()
                            when {
                                currentTimeMinutes >= blockEndMinutes -> BlockStatus.COMPLETED
                                currentTimeMinutes >= blockStartMinutes -> BlockStatus.CURRENT
                                else -> BlockStatus.UPCOMING
                            }
                        } else {
                            BlockStatus.UPCOMING
                        }

                        ScheduleBlockWithStatus(
                            block = block,
                            status = status,
                            isCurrentBlock = dayOffset == 0 && status == BlockStatus.CURRENT
                        )
                    }

                    val freeSlots = findFreeTimeSlots(blocksWithStatus)

                    _uiState.update { state ->
                        state.copy(
                            dayOfWeek = if (dayOffset == 0) dayNames.getOrElse(targetDayOfWeek) { "Unknown" }
                                       else state.availableDays.getOrNull(dayOffset)?.dayName ?: "Unknown",
                            dateFormatted = SimpleDateFormat("EEEE, MMMM d", Locale.US).format(calendar.time),
                            isGymDay = isGymDay,
                            workoutType = workoutType,
                            scheduleBlocks = blocksWithStatus,
                            currentBlockIndex = blocksWithStatus.indexOfFirst { it.isCurrentBlock },
                            weather = state.weekWeather.getOrNull(dayOffset),
                            freeTimeSlots = freeSlots,
                            isLoading = false,
                            error = null
                        )
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error loading schedule for day offset $dayOffset", e)
                _uiState.update { it.copy(isLoading = false, error = "Failed to load schedule") }
            }
        }
    }

    /**
     * Find free time slots in the schedule.
     */
    private fun findFreeTimeSlots(blocks: List<ScheduleBlockWithStatus>): List<TimeSlot> {
        if (blocks.isEmpty()) return emptyList()

        val freeSlots = mutableListOf<TimeSlot>()
        val dayStart = 8 * 60  // 8 AM
        val dayEnd = 23 * 60   // 11 PM

        // Sort blocks by start time
        val sortedBlocks = blocks.sortedBy { parseTimeToMinutes(it.block.startTime) ?: 0 }

        var currentEnd = dayStart

        for (blockWithStatus in sortedBlocks) {
            val blockStart = parseTimeToMinutes(blockWithStatus.block.startTime) ?: continue
            val blockEnd = parseTimeToMinutes(blockWithStatus.block.endTime) ?: continue

            if (blockStart > currentEnd) {
                val gapMinutes = blockStart - currentEnd
                if (gapMinutes >= 30) { // Only show gaps of 30+ minutes
                    freeSlots.add(
                        TimeSlot(
                            startTime = formatMinutesToTime(currentEnd),
                            endTime = formatMinutesToTime(blockStart),
                            durationMinutes = gapMinutes
                        )
                    )
                }
            }
            currentEnd = maxOf(currentEnd, blockEnd)
        }

        // Check for free time at end of day
        if (currentEnd < dayEnd) {
            val gapMinutes = dayEnd - currentEnd
            if (gapMinutes >= 30) {
                freeSlots.add(
                    TimeSlot(
                        startTime = formatMinutesToTime(currentEnd),
                        endTime = formatMinutesToTime(dayEnd),
                        durationMinutes = gapMinutes
                    )
                )
            }
        }

        return freeSlots
    }

    private fun formatMinutesToTime(minutes: Int): String {
        val hours = minutes / 60
        val mins = minutes % 60
        return String.format("%02d:%02d", hours, mins)
    }

    /**
     * Check if an activity title indicates an outdoor activity.
     */
    fun isOutdoorActivity(title: String): Boolean = WeatherService.isOutdoorActivity(title)

    /**
     * Get weather warning for outdoor activities.
     */
    fun getWeatherWarning(): String? {
        val weather = _uiState.value.weather ?: return null
        val cancelReason = WeatherService.shouldCancelOutdoorActivity(weather)
        return cancelReason?.getMessage()
    }
}
