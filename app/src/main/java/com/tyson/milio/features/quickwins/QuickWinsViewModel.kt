package com.tyson.milio.features.quickwins

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tyson.milio.data.entities.QuickWin
import com.tyson.milio.data.entities.TaskCategory
import com.tyson.milio.data.repository.MilioRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

private const val TAG = "QuickWinsViewModel"

data class QuickWinsUiState(
    val currentQuickWin: QuickWin? = null,
    val allQuickWins: List<QuickWin> = emptyList(),
    val completedToday: Int = 0,
    val isLoading: Boolean = true,
    val isSpinning: Boolean = false,
    val showConfetti: Boolean = false,
    val selectedCategory: TaskCategory? = null,
    val error: String? = null,
    val noQuickWinsAvailable: Boolean = false
)

@HiltViewModel
class QuickWinsViewModel @Inject constructor(
    private val repository: MilioRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(QuickWinsUiState())
    val uiState: StateFlow<QuickWinsUiState> = _uiState.asStateFlow()

    init {
        loadQuickWins()
    }

    private fun loadQuickWins() {
        viewModelScope.launch {
            repository.getAllQuickWins()
                .catch { e ->
                    Log.e(TAG, "Error loading quick wins", e)
                    emit(emptyList())
                }
                .collect { quickWins ->
                    _uiState.update {
                        it.copy(
                            allQuickWins = quickWins,
                            isLoading = false
                        )
                    }
                }
        }
    }

    fun spinForQuickWin() {
        viewModelScope.launch {
            _uiState.update { it.copy(isSpinning = true, currentQuickWin = null, noQuickWinsAvailable = false) }

            // Simulate spinning animation
            kotlinx.coroutines.delay(1500)

            try {
                val quickWin = if (_uiState.value.selectedCategory != null) {
                    repository.getRandomQuickWinByCategory(_uiState.value.selectedCategory!!)
                } else {
                    repository.getRandomQuickWin()
                }

                if (quickWin != null) {
                    _uiState.update {
                        it.copy(
                            currentQuickWin = quickWin,
                            isSpinning = false,
                            noQuickWinsAvailable = false
                        )
                    }
                } else {
                    Log.w(TAG, "No quick wins available in database")
                    _uiState.update {
                        it.copy(
                            isSpinning = false,
                            noQuickWinsAvailable = true,
                            error = "No quick wins available. Try a different category or check back later!"
                        )
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error getting random quick win", e)
                _uiState.update {
                    it.copy(
                        isSpinning = false,
                        error = "Failed to get quick win: ${e.message}"
                    )
                }
            }
        }
    }

    fun completeQuickWin() {
        val currentWin = _uiState.value.currentQuickWin ?: return

        viewModelScope.launch {
            try {
                repository.markQuickWinUsed(currentWin.id)
                _uiState.update {
                    it.copy(
                        completedToday = it.completedToday + 1,
                        showConfetti = true,
                        currentQuickWin = null
                    )
                }
                // Hide confetti after animation
                kotlinx.coroutines.delay(2000)
                _uiState.update { it.copy(showConfetti = false) }
            } catch (e: Exception) {
                Log.e(TAG, "Error completing quick win", e)
            }
        }
    }

    fun skipQuickWin() {
        _uiState.update { it.copy(currentQuickWin = null) }
    }

    fun selectCategory(category: TaskCategory?) {
        _uiState.update { it.copy(selectedCategory = category) }
    }

    fun clearError() {
        _uiState.update { it.copy(error = null) }
    }
}
