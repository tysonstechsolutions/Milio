package com.tyson.milio.features.work

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tyson.milio.core.Constants
import com.tyson.milio.data.dao.WorkShiftDao
import com.tyson.milio.data.dao.StreakDao
import com.tyson.milio.data.entities.WorkShift
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.*
import javax.inject.Inject

data class WorkUiState(
    val activeShift: WorkShift? = null,
    val todayShifts: List<WorkShift> = emptyList(),
    val todayHours: Double = 0.0,
    val todayEarnings: Double = 0.0,
    val weekHours: Double = 0.0,
    val weekEarnings: Double = 0.0,
    val monthEarnings: Double = 0.0,
    val isShiftActive: Boolean = false,
    val shiftDurationMinutes: Long = 0
)

@HiltViewModel
class WorkViewModel @Inject constructor(
    private val workShiftDao: WorkShiftDao,
    private val streakDao: StreakDao
) : ViewModel() {

    private val _uiState = MutableStateFlow(WorkUiState())
    val uiState: StateFlow<WorkUiState> = _uiState.asStateFlow()

    init {
        loadTodayData()
        loadWeekData()
        checkActiveShift()
    }

    private fun loadTodayData() {
        viewModelScope.launch {
            val today = getStartOfDay(System.currentTimeMillis())
            workShiftDao.getShiftsForDate(today).collect { shifts ->
                val totalHours = shifts.sumOf { it.hoursWorked }
                val totalEarnings = shifts.sumOf {
                    it.actualEarnings ?: it.estimatedEarnings
                }
                _uiState.update {
                    it.copy(
                        todayShifts = shifts,
                        todayHours = totalHours,
                        todayEarnings = totalEarnings
                    )
                }
            }
        }
    }

    private fun loadWeekData() {
        viewModelScope.launch {
            val weekStart = getStartOfWeek()
            val weekHours = workShiftDao.getTotalHoursForPeriod(weekStart, System.currentTimeMillis()) ?: 0.0
            val weekEarnings = workShiftDao.getTotalEarningsForPeriod(weekStart, System.currentTimeMillis()) ?: 0.0

            val monthStart = getStartOfMonth()
            val monthEarnings = workShiftDao.getTotalEarningsForPeriod(monthStart, System.currentTimeMillis()) ?: 0.0

            _uiState.update {
                it.copy(
                    weekHours = weekHours,
                    weekEarnings = weekEarnings,
                    monthEarnings = monthEarnings
                )
            }
        }
    }

    private fun checkActiveShift() {
        viewModelScope.launch {
            val activeShift = workShiftDao.getActiveShift()
            if (activeShift != null) {
                val duration = (System.currentTimeMillis() - activeShift.startTime) / 60000
                _uiState.update {
                    it.copy(
                        activeShift = activeShift,
                        isShiftActive = true,
                        shiftDurationMinutes = duration
                    )
                }
            }
        }
    }

    fun startShift() {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val shift = WorkShift(
                date = getStartOfDay(now),
                startTime = now
            )
            val id = workShiftDao.insert(shift)
            val insertedShift = workShiftDao.getShiftById(id)

            _uiState.update {
                it.copy(
                    activeShift = insertedShift,
                    isShiftActive = true,
                    shiftDurationMinutes = 0
                )
            }

            // Update streak
            streakDao.updateStreak(Constants.Habits.WORK_DRIVING, now)
        }
    }

    fun endShift() {
        viewModelScope.launch {
            val activeShift = _uiState.value.activeShift ?: return@launch
            val now = System.currentTimeMillis()
            val hoursWorked = (now - activeShift.startTime) / 3600000.0
            val estimatedEarnings = hoursWorked * Constants.Work.HOURLY_RATE

            val updatedShift = activeShift.copy(
                endTime = now,
                hoursWorked = hoursWorked,
                estimatedEarnings = estimatedEarnings
            )
            workShiftDao.update(updatedShift)

            _uiState.update {
                it.copy(
                    activeShift = null,
                    isShiftActive = false,
                    shiftDurationMinutes = 0
                )
            }

            loadTodayData()
            loadWeekData()
        }
    }

    fun logManualHours(hours: Double, actualEarnings: Double? = null) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val estimatedEarnings = hours * Constants.Work.HOURLY_RATE

            val shift = WorkShift(
                date = getStartOfDay(now),
                startTime = now - (hours * 3600000).toLong(),
                endTime = now,
                hoursWorked = hours,
                estimatedEarnings = estimatedEarnings,
                actualEarnings = actualEarnings
            )
            workShiftDao.insert(shift)

            // Update streak
            streakDao.updateStreak(Constants.Habits.WORK_DRIVING, now)

            loadTodayData()
            loadWeekData()
        }
    }

    fun updateActualEarnings(shiftId: Long, actualEarnings: Double) {
        viewModelScope.launch {
            workShiftDao.updateActualEarnings(shiftId, actualEarnings)
            loadTodayData()
            loadWeekData()
        }
    }

    private fun getStartOfDay(timestamp: Long): Long {
        val calendar = Calendar.getInstance()
        calendar.timeInMillis = timestamp
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        return calendar.timeInMillis
    }

    private fun getStartOfWeek(): Long {
        val calendar = Calendar.getInstance()
        calendar.set(Calendar.DAY_OF_WEEK, calendar.firstDayOfWeek)
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        return calendar.timeInMillis
    }

    private fun getStartOfMonth(): Long {
        val calendar = Calendar.getInstance()
        calendar.set(Calendar.DAY_OF_MONTH, 1)
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        return calendar.timeInMillis
    }
}
