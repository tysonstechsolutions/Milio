package com.tyson.milio.features.focus

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tyson.milio.data.dao.BodyDoublingDao
import com.tyson.milio.data.dao.PanicButtonDao
import com.tyson.milio.data.dao.QuickWinDao
import com.tyson.milio.data.entities.BodyDoublingSession
import com.tyson.milio.data.entities.MicroStepTemplates
import com.tyson.milio.data.entities.PanicButtonLog
import com.tyson.milio.data.entities.QuickWin
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class FocusUiState(
    val isInPanicMode: Boolean = false,
    val currentMicroStep: String = "",
    val activePanicSession: PanicButtonLog? = null,
    val isBodyDoubling: Boolean = false,
    val activeBodySession: BodyDoublingSession? = null,
    val bodyDoubleMinutesElapsed: Int = 0,
    val lastCheckIn: String = "",
    val quickWins: List<QuickWin> = emptyList(),
    val totalPanicSessions: Int = 0,
    val completedPanicSessions: Int = 0,
    val encouragementMessage: String = ""
)

@HiltViewModel
class FocusViewModel @Inject constructor(
    private val bodyDoublingDao: BodyDoublingDao,
    private val panicButtonDao: PanicButtonDao,
    private val quickWinDao: QuickWinDao
) : ViewModel() {

    private val _uiState = MutableStateFlow(FocusUiState())
    val uiState: StateFlow<FocusUiState> = _uiState.asStateFlow()

    private val encouragements = listOf(
        "You're doing it. One step at a time.",
        "That's your ADHD brain, not a character flaw.",
        "Small steps count. They all count.",
        "You don't have to do everything. Just one thing.",
        "You've got this. I'm here.",
        "Progress isn't always visible. But you're moving.",
        "Every action breaks the freeze. You're doing it.",
        "This is hard. And you're doing it anyway."
    )

    init {
        loadData()
        checkActiveSession()
    }

    private fun loadData() {
        viewModelScope.launch {
            val totalPanic = panicButtonDao.getTotalPanicSessions()
            val completedPanic = panicButtonDao.getCompletedPanicSessions()

            quickWinDao.getAllQuickWins().collect { wins ->
                _uiState.update {
                    it.copy(
                        quickWins = wins.take(5),
                        totalPanicSessions = totalPanic,
                        completedPanicSessions = completedPanic
                    )
                }
            }
        }
    }

    private fun checkActiveSession() {
        viewModelScope.launch {
            val activeBody = bodyDoublingDao.getActiveSession()
            val activePanic = panicButtonDao.getActivePanicSession()

            if (activeBody != null) {
                val minutes = ((System.currentTimeMillis() - activeBody.startTime) / 60000).toInt()
                _uiState.update {
                    it.copy(
                        isBodyDoubling = true,
                        activeBodySession = activeBody,
                        bodyDoubleMinutesElapsed = minutes
                    )
                }
                startBodyDoubleTimer()
            }

            if (activePanic != null) {
                _uiState.update {
                    it.copy(
                        isInPanicMode = true,
                        activePanicSession = activePanic,
                        currentMicroStep = activePanic.microStepGiven
                    )
                }
            }
        }
    }

    fun triggerPanicButton(taskContext: String? = null) {
        viewModelScope.launch {
            val microStep = MicroStepTemplates.getRandomMicroStep(taskContext)

            val log = PanicButtonLog(
                timestamp = System.currentTimeMillis(),
                triggeredBy = taskContext,
                microStepGiven = microStep
            )
            val id = panicButtonDao.insert(log)
            val insertedLog = log.copy(id = id)

            _uiState.update {
                it.copy(
                    isInPanicMode = true,
                    activePanicSession = insertedLog,
                    currentMicroStep = microStep,
                    encouragementMessage = "Okay. Freeze mode. That's your ADHD, not a character flaw.\n\nYou don't have to do everything. You don't have to do anything big.\n\nHere's the smallest possible thing:"
                )
            }
        }
    }

    fun completeMicroStep() {
        viewModelScope.launch {
            val session = _uiState.value.activePanicSession ?: return@launch
            panicButtonDao.markCompleted(session.id, System.currentTimeMillis())

            _uiState.update {
                it.copy(
                    encouragementMessage = encouragements.random(),
                    completedPanicSessions = it.completedPanicSessions + 1
                )
            }

            // Give them a moment then offer next step
            delay(2000)

            _uiState.update {
                it.copy(
                    encouragementMessage = "Nice. Want another step, or are you good?"
                )
            }
        }
    }

    fun getNextMicroStep(category: String? = null) {
        viewModelScope.launch {
            val session = _uiState.value.activePanicSession ?: return@launch
            panicButtonDao.incrementFollowUpSteps(session.id)

            val newStep = MicroStepTemplates.getRandomMicroStep(category)
            _uiState.update {
                it.copy(
                    currentMicroStep = newStep,
                    encouragementMessage = "Keep going:"
                )
            }
        }
    }

    fun exitPanicMode() {
        _uiState.update {
            it.copy(
                isInPanicMode = false,
                activePanicSession = null,
                currentMicroStep = "",
                encouragementMessage = ""
            )
        }
    }

    fun startBodyDoubling(taskDescription: String) {
        viewModelScope.launch {
            val session = BodyDoublingSession(
                startTime = System.currentTimeMillis(),
                taskDescription = taskDescription
            )
            val id = bodyDoublingDao.insert(session)
            val insertedSession = session.copy(id = id)

            _uiState.update {
                it.copy(
                    isBodyDoubling = true,
                    activeBodySession = insertedSession,
                    bodyDoubleMinutesElapsed = 0,
                    lastCheckIn = "Got it. I'm here. Starting now. I'll check in every 5 minutes. Go."
                )
            }

            startBodyDoubleTimer()
        }
    }

    private fun startBodyDoubleTimer() {
        viewModelScope.launch {
            while (_uiState.value.isBodyDoubling) {
                delay(60000) // Every minute
                val session = _uiState.value.activeBodySession ?: break
                val minutes = ((System.currentTimeMillis() - session.startTime) / 60000).toInt()

                _uiState.update {
                    it.copy(bodyDoubleMinutesElapsed = minutes)
                }

                // Check in every 5 minutes
                if (minutes > 0 && minutes % 5 == 0) {
                    bodyDoublingDao.incrementCheckIn(session.id)
                    _uiState.update {
                        it.copy(lastCheckIn = "Still there? ${minutes} minutes in. How's it going?")
                    }
                }
            }
        }
    }

    fun respondToCheckIn(stillWorking: Boolean) {
        viewModelScope.launch {
            if (stillWorking) {
                _uiState.update {
                    it.copy(lastCheckIn = "Good. Keep going. Next check in 5 minutes.")
                }
            } else {
                endBodyDoubling()
            }
        }
    }

    fun endBodyDoubling() {
        viewModelScope.launch {
            val session = _uiState.value.activeBodySession ?: return@launch
            bodyDoublingDao.endSession(session.id, System.currentTimeMillis())

            val totalMinutes = _uiState.value.bodyDoubleMinutesElapsed
            _uiState.update {
                it.copy(
                    isBodyDoubling = false,
                    activeBodySession = null,
                    bodyDoubleMinutesElapsed = 0,
                    lastCheckIn = "Nice work! You focused for $totalMinutes minutes."
                )
            }
        }
    }

    fun getRandomQuickWin() {
        viewModelScope.launch {
            val win = quickWinDao.getRandomQuickWin()
            if (win != null) {
                _uiState.update {
                    it.copy(
                        currentMicroStep = win.title,
                        encouragementMessage = "Here's something easy (${win.estimatedSeconds} seconds):"
                    )
                }
            }
        }
    }
}
