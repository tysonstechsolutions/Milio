package com.tyson.milio.features.business

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tyson.milio.ai.BusinessAgent
import com.tyson.milio.data.dao.ProspectDao
import com.tyson.milio.data.entities.Prospect
import com.tyson.milio.data.entities.ProspectStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ProspectUiState(
    val prospects: List<Prospect> = emptyList(),
    val selectedProspect: Prospect? = null,
    val isLoading: Boolean = true,
    val activeProspectCount: Int = 0,
    val wonCount: Int = 0,
    val showCallScript: Boolean = false,
    val isGeneratingLeads: Boolean = false,
    val lastGeneratedCount: Int = 0
)

@HiltViewModel
class ProspectViewModel @Inject constructor(
    private val prospectDao: ProspectDao,
    private val businessAgent: BusinessAgent
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProspectUiState())
    val uiState: StateFlow<ProspectUiState> = _uiState.asStateFlow()

    init {
        loadProspects()
    }

    private fun loadProspects() {
        viewModelScope.launch {
            prospectDao.getAllProspects().collect { prospects ->
                val activeCount = prospectDao.getActiveProspectCount()
                val wonCount = prospectDao.getWonProspectCount()
                _uiState.update {
                    it.copy(
                        prospects = prospects,
                        isLoading = false,
                        activeProspectCount = activeCount,
                        wonCount = wonCount
                    )
                }
            }
        }
    }

    fun selectProspect(prospect: Prospect) {
        _uiState.update { it.copy(selectedProspect = prospect, showCallScript = false) }
    }

    fun clearSelection() {
        _uiState.update { it.copy(selectedProspect = null, showCallScript = false) }
    }

    fun toggleCallScript() {
        _uiState.update { it.copy(showCallScript = !it.showCallScript) }
    }

    fun getRandomProspect() {
        viewModelScope.launch {
            val prospect = prospectDao.getRandomActiveProspect()
            if (prospect != null) {
                _uiState.update { it.copy(selectedProspect = prospect, showCallScript = true) }
            }
        }
    }

    fun generateLeads(industry: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isGeneratingLeads = true) }
            val count = businessAgent.generateLeads(industry, "Mount Vernon")
            _uiState.update { 
                it.copy(
                    isGeneratingLeads = false, 
                    lastGeneratedCount = count
                ) 
            }
        }
    }

    fun logCallAttempt(prospectId: Long, newStatus: ProspectStatus) {
        viewModelScope.launch {
            prospectDao.logCallAttempt(prospectId, newStatus, System.currentTimeMillis())
        }
    }

    fun updateProspect(prospect: Prospect) {
        viewModelScope.launch {
            prospectDao.update(prospect)
        }
    }

    fun updateInterestLevel(prospectId: Long, level: Int) {
        viewModelScope.launch {
            prospectDao.updateInterestLevel(prospectId, level)
        }
    }
}
