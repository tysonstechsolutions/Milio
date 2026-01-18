package com.tyson.milio.features.cleaning

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tyson.milio.data.entities.CleaningTask
import com.tyson.milio.data.repository.MilioRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.*
import javax.inject.Inject

private const val TAG = "CleaningViewModel"

data class CleaningUiState(
    val dayOfWeek: Int = 0,
    val dayName: String = "",
    val areaName: String = "",
    val tasks: List<CleaningTaskWithState> = emptyList(),
    val completedCount: Int = 0,
    val totalCount: Int = 0,
    val estimatedMinutes: Int = 0,
    val isLoading: Boolean = true,
    val error: String? = null
)

data class CleaningTaskWithState(
    val task: CleaningTask,
    val isCompleted: Boolean
)

@HiltViewModel
class CleaningViewModel @Inject constructor(
    private val repository: MilioRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(CleaningUiState())
    val uiState: StateFlow<CleaningUiState> = _uiState.asStateFlow()

    private val dayNames = arrayOf("Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday")

    init {
        loadTodaysCleaning()
    }

    private fun loadTodaysCleaning() {
        val dayOfWeek = repository.getCurrentDayOfWeek()

        viewModelScope.launch {
            repository.getCleaningTasksForDay(dayOfWeek)
                .catch { e ->
                    Log.e(TAG, "Error loading cleaning tasks", e)
                    emit(emptyList())
                }
                .collect { tasks ->
                    val today = getStartOfDay()
                    val tasksWithState = tasks.map { task ->
                        CleaningTaskWithState(
                            task = task,
                            isCompleted = task.lastCompleted?.let { it >= today } ?: false
                        )
                    }

                    val completedCount = tasksWithState.count { it.isCompleted }
                    val totalMinutes = tasks.sumOf { it.estimatedMinutes }
                    val remainingMinutes = tasksWithState
                        .filter { !it.isCompleted }
                        .sumOf { it.task.estimatedMinutes }

                    _uiState.value = CleaningUiState(
                        dayOfWeek = dayOfWeek,
                        dayName = dayNames.getOrElse(dayOfWeek) { "Today" },
                        areaName = tasks.firstOrNull()?.areaName ?: "No tasks",
                        tasks = tasksWithState,
                        completedCount = completedCount,
                        totalCount = tasks.size,
                        estimatedMinutes = remainingMinutes,
                        isLoading = false,
                        error = null
                    )
                }
        }
    }

    fun toggleTaskCompletion(task: CleaningTask) {
        viewModelScope.launch {
            try {
                repository.markCleaningTaskCompleted(task.id)
                // Update local state immediately
                _uiState.update { currentState ->
                    val updatedTasks = currentState.tasks.map { taskWithState ->
                        if (taskWithState.task.id == task.id) {
                            taskWithState.copy(isCompleted = true)
                        } else {
                            taskWithState
                        }
                    }
                    val completedCount = updatedTasks.count { it.isCompleted }
                    val remainingMinutes = updatedTasks
                        .filter { !it.isCompleted }
                        .sumOf { it.task.estimatedMinutes }

                    currentState.copy(
                        tasks = updatedTasks,
                        completedCount = completedCount,
                        estimatedMinutes = remainingMinutes
                    )
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error toggling task completion", e)
            }
        }
    }

    fun refresh() {
        _uiState.update { it.copy(isLoading = true) }
        loadTodaysCleaning()
    }

    private fun getStartOfDay(): Long {
        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return calendar.timeInMillis
    }
}
