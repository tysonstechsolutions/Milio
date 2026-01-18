package com.tyson.milio.features.ideas

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tyson.milio.data.entities.IdeaCategory
import com.tyson.milio.data.entities.IdeaPriority
import com.tyson.milio.data.entities.MilioIdea
import com.tyson.milio.data.repository.MilioRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*
import javax.inject.Inject

data class IdeasUiState(
    val ideas: List<MilioIdea> = emptyList(),
    val pendingCount: Int = 0,
    val isLoading: Boolean = true
)

@HiltViewModel
class IdeasViewModel @Inject constructor(
    private val repository: MilioRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(IdeasUiState())
    val uiState: StateFlow<IdeasUiState> = _uiState.asStateFlow()

    init {
        loadIdeas()
    }

    private fun loadIdeas() {
        viewModelScope.launch {
            repository.getAllIdeas().collect { ideas ->
                _uiState.update {
                    it.copy(
                        ideas = ideas,
                        pendingCount = ideas.count { idea -> !idea.isImplemented },
                        isLoading = false
                    )
                }
            }
        }
    }

    fun addIdea(
        title: String,
        description: String,
        category: IdeaCategory,
        priority: IdeaPriority,
        sourceContext: String? = null,
        voiceTranscript: String? = null
    ) {
        viewModelScope.launch {
            val idea = MilioIdea(
                title = title,
                description = description,
                category = category,
                priority = priority,
                sourceContext = sourceContext,
                voiceTranscript = voiceTranscript
            )
            repository.insertIdea(idea)
        }
    }

    fun markAsImplemented(ideaId: Long) {
        viewModelScope.launch {
            repository.markIdeaAsImplemented(ideaId)
        }
    }

    fun deleteIdea(idea: MilioIdea) {
        viewModelScope.launch {
            repository.deleteIdea(idea)
        }
    }

    /**
     * Export all pending ideas as text for sharing with Claude.
     */
    fun exportIdeasAsText(): String {
        val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val ideas = _uiState.value.ideas.filter { !it.isImplemented }

        if (ideas.isEmpty()) {
            return "No pending Milio ideas to implement."
        }

        val sb = StringBuilder()
        sb.appendLine("# Milio Ideas for Implementation")
        sb.appendLine("Generated: ${dateFormat.format(Date())}")
        sb.appendLine()

        val byPriority = ideas.groupBy { it.priority }

        // Critical first
        IdeaPriority.entries.reversed().forEach { priority ->
            val priorityIdeas = byPriority[priority] ?: emptyList()
            if (priorityIdeas.isNotEmpty()) {
                sb.appendLine("## ${priority.name} Priority")
                sb.appendLine()
                priorityIdeas.forEach { idea ->
                    sb.appendLine("### ${idea.title}")
                    sb.appendLine("- **Category**: ${idea.category.name}")
                    sb.appendLine("- **Created**: ${dateFormat.format(Date(idea.createdAt))}")
                    sb.appendLine("- **Description**: ${idea.description}")
                    if (idea.sourceContext != null) {
                        sb.appendLine("- **Context**: ${idea.sourceContext}")
                    }
                    sb.appendLine()
                }
            }
        }

        return sb.toString()
    }
}
