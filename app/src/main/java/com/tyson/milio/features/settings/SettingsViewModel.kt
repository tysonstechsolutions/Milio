package com.tyson.milio.features.settings

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tyson.milio.data.repository.SettingsRepository
import com.tyson.milio.data.repository.UserSettings
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

private const val TAG = "SettingsViewModel"

data class SettingsUiState(
    val settings: UserSettings = UserSettings(),
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val showRateDialog: Boolean = false,
    val showTimePickerDialog: Boolean = false,
    val message: String? = null
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        loadSettings()
    }

    private fun loadSettings() {
        viewModelScope.launch {
            settingsRepository.settings
                .catch { e ->
                    Log.e(TAG, "Error loading settings", e)
                }
                .collect { settings ->
                    _uiState.update {
                        it.copy(
                            settings = settings,
                            isLoading = false
                        )
                    }
                }
        }
    }

    fun updateWorkHourlyRate(rate: Double) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            try {
                settingsRepository.updateWorkHourlyRate(rate)
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        showRateDialog = false,
                        message = "Hourly rate updated"
                    )
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error updating rate", e)
                _uiState.update {
                    it.copy(isSaving = false, message = "Failed to update rate")
                }
            }
        }
    }

    fun updateMedicationReminderTime(time: String) {
        viewModelScope.launch {
            try {
                settingsRepository.updateMedicationReminderTime(time)
                _uiState.update {
                    it.copy(showTimePickerDialog = false, message = "Reminder time updated")
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error updating time", e)
            }
        }
    }

    fun updateMedicationName(name: String) {
        viewModelScope.launch {
            try {
                settingsRepository.updateMedicationName(name)
            } catch (e: Exception) {
                Log.e(TAG, "Error updating medication name", e)
            }
        }
    }

    fun toggleNotifications(enabled: Boolean) {
        viewModelScope.launch {
            try {
                settingsRepository.updateNotificationsEnabled(enabled)
            } catch (e: Exception) {
                Log.e(TAG, "Error toggling notifications", e)
            }
        }
    }

    fun toggleMedicationReminders(enabled: Boolean) {
        viewModelScope.launch {
            try {
                settingsRepository.updateMedicationRemindersEnabled(enabled)
            } catch (e: Exception) {
                Log.e(TAG, "Error toggling medication reminders", e)
            }
        }
    }

    fun toggleScheduleReminders(enabled: Boolean) {
        viewModelScope.launch {
            try {
                settingsRepository.updateScheduleRemindersEnabled(enabled)
            } catch (e: Exception) {
                Log.e(TAG, "Error toggling schedule reminders", e)
            }
        }
    }

    fun toggleStreakAlerts(enabled: Boolean) {
        viewModelScope.launch {
            try {
                settingsRepository.updateStreakAlertsEnabled(enabled)
            } catch (e: Exception) {
                Log.e(TAG, "Error toggling streak alerts", e)
            }
        }
    }

    fun updateDarkMode(enabled: Boolean?) {
        viewModelScope.launch {
            try {
                settingsRepository.updateDarkMode(enabled)
            } catch (e: Exception) {
                Log.e(TAG, "Error updating dark mode", e)
            }
        }
    }

    fun toggleGymDay(dayOfWeek: Int) {
        viewModelScope.launch {
            try {
                val currentDays = _uiState.value.settings.gymDays.toMutableSet()
                if (currentDays.contains(dayOfWeek)) {
                    currentDays.remove(dayOfWeek)
                } else {
                    currentDays.add(dayOfWeek)
                }
                settingsRepository.updateGymDays(currentDays)
            } catch (e: Exception) {
                Log.e(TAG, "Error toggling gym day", e)
            }
        }
    }

    fun showRateDialog() {
        _uiState.update { it.copy(showRateDialog = true) }
    }

    fun hideRateDialog() {
        _uiState.update { it.copy(showRateDialog = false) }
    }

    fun showTimePickerDialog() {
        _uiState.update { it.copy(showTimePickerDialog = true) }
    }

    fun hideTimePickerDialog() {
        _uiState.update { it.copy(showTimePickerDialog = false) }
    }

    fun clearMessage() {
        _uiState.update { it.copy(message = null) }
    }
}
