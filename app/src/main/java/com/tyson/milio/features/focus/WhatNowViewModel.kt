package com.tyson.milio.features.focus

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tyson.milio.data.entities.*
import com.tyson.milio.data.repository.MilioRepository
import com.tyson.milio.services.DynamicScheduler
import com.tyson.milio.services.SmartTaskSuggestion
import com.tyson.milio.services.TaskPriority
import com.tyson.milio.services.UserContext
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.*
import javax.inject.Inject

private const val TAG = "WhatNowViewModel"

data class WhatNowUiState(
    val currentSuggestion: SmartTaskSuggestion? = null,
    val energyLevel: Int = 5,
    val isLoading: Boolean = true,
    val isPanicMode: Boolean = false,
    val tasksCompletedToday: Int = 0,
    val currentStreak: Int = 0,
    val showMicroSteps: Boolean = false,
    val currentMicroStep: Int = 0,
    val error: String? = null
)

/**
 * ViewModel for the "What Should I Do Now?" feature.
 *
 * This is the core ADHD-friendly feature that provides one clear action
 * instead of overwhelming the user with a list.
 */
@HiltViewModel
class WhatNowViewModel @Inject constructor(
    private val repository: MilioRepository,
    private val scheduler: DynamicScheduler
) : ViewModel() {

    private val _uiState = MutableStateFlow(WhatNowUiState())
    val uiState: StateFlow<WhatNowUiState> = _uiState.asStateFlow()

    init {
        loadSuggestion()
    }

    /**
     * Load a smart task suggestion based on current context
     */
    fun loadSuggestion() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }

            try {
                // Gather current context
                val context = UserContext(
                    currentTime = Calendar.getInstance(),
                    energyLevel = _uiState.value.energyLevel,
                    isAtHome = true,  // TODO: Use location if available
                    dayOfWeek = repository.getCurrentDayOfWeek(),
                    tasksCompletedToday = _uiState.value.tasksCompletedToday,
                    isInTaskParalysis = _uiState.value.isPanicMode
                )

                // Collect required data
                combine(
                    repository.getPendingTasks(),
                    repository.getCleaningTasksForDay(context.dayOfWeek),
                    repository.getAllQuickWins(),
                    repository.getScheduleBlocksForDay(context.dayOfWeek),
                    repository.getAllStreaks()
                ) { pendingTasks, cleaningTasks, quickWins, scheduleBlocks, streaks ->

                    val medicationTaken = checkMedicationTaken()
                    val streakMap = streaks.associate { it.habitName to it.currentStreak }

                    // Get the smart suggestion
                    val suggestion = scheduler.getNextTask(
                        context = context,
                        pendingTasks = pendingTasks,
                        todaysCleaningTasks = cleaningTasks,
                        availableQuickWins = quickWins.filter { it.isAvailable },
                        upcomingBlocks = scheduleBlocks,
                        medicationTaken = medicationTaken,
                        streaks = streakMap
                    )

                    _uiState.update { state ->
                        state.copy(
                            currentSuggestion = suggestion,
                            isLoading = false,
                            currentStreak = streakMap.values.maxOrNull() ?: 0,
                            error = null
                        )
                    }
                }.catch { e ->
                    Log.e(TAG, "Error loading suggestion", e)
                    _uiState.update { it.copy(isLoading = false, error = e.message) }
                }.collect()

            } catch (e: Exception) {
                Log.e(TAG, "Error in loadSuggestion", e)
                _uiState.update { it.copy(isLoading = false, error = e.message) }
            }
        }
    }

    /**
     * Activate panic mode for task paralysis
     */
    fun activatePanicMode() {
        _uiState.update { it.copy(isPanicMode = true) }
        loadSuggestion()
    }

    /**
     * Deactivate panic mode
     */
    fun deactivatePanicMode() {
        _uiState.update { it.copy(isPanicMode = false) }
        loadSuggestion()
    }

    /**
     * Update energy level and refresh suggestion
     */
    fun updateEnergyLevel(level: Int) {
        val validated = level.coerceIn(1, 10)
        _uiState.update { it.copy(energyLevel = validated) }
        loadSuggestion()
    }

    /**
     * Mark current suggestion as complete
     */
    fun completeSuggestion() {
        viewModelScope.launch {
            val suggestion = _uiState.value.currentSuggestion ?: return@launch

            // Update based on type
            suggestion.task?.let { task ->
                repository.updateTaskStatus(task.id, TaskStatus.COMPLETED, System.currentTimeMillis())
            }

            suggestion.cleaningTask?.let { task ->
                repository.markCleaningTaskCompleted(task.id)
            }

            suggestion.quickWin?.let { win ->
                repository.markQuickWinUsed(win.id)
            }

            // Increment completed count
            _uiState.update { it.copy(
                tasksCompletedToday = it.tasksCompletedToday + 1,
                isPanicMode = false,  // Success breaks the panic cycle
                showMicroSteps = false,
                currentMicroStep = 0
            )}

            // Load next suggestion
            loadSuggestion()
        }
    }

    /**
     * Skip current suggestion and get a new one
     */
    fun skipSuggestion() {
        _uiState.update { it.copy(showMicroSteps = false, currentMicroStep = 0) }
        loadSuggestion()
    }

    /**
     * Toggle micro-steps visibility
     */
    fun toggleMicroSteps() {
        _uiState.update { it.copy(showMicroSteps = !it.showMicroSteps) }
    }

    /**
     * Advance to next micro-step
     */
    fun nextMicroStep() {
        val suggestion = _uiState.value.currentSuggestion ?: return
        val maxStep = suggestion.microSteps.size - 1

        if (_uiState.value.currentMicroStep >= maxStep) {
            // Completed all micro-steps
            completeSuggestion()
        } else {
            _uiState.update { it.copy(currentMicroStep = it.currentMicroStep + 1) }
        }
    }

    /**
     * Check if medication was taken today
     */
    private suspend fun checkMedicationTaken(): Boolean {
        return try {
            repository.getTodaysMedicationStatus()?.status == MedicationStatus.TAKEN
        } catch (e: Exception) {
            false
        }
    }

    fun clearError() {
        _uiState.update { it.copy(error = null) }
    }
}
