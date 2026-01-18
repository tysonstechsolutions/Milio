package com.tyson.milio.features.chat

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tyson.milio.ai.ChatMessageDto
import com.tyson.milio.ai.ClaudeClient
import com.tyson.milio.ai.SpeechManager
import com.tyson.milio.ai.SystemPromptBuilder
import com.tyson.milio.data.dao.ChatDao
import com.tyson.milio.data.entities.AppSetting
import com.tyson.milio.data.entities.ChatMessage
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

private const val TAG = "ChatViewModel"

data class ChatUiState(
    val messages: List<ChatMessage> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null,
    val hasApiKey: Boolean = false,
    val showApiKeyDialog: Boolean = false,
    val inputText: String = "",
    val isListening: Boolean = false,
    val voiceEnabled: Boolean = true
)

@HiltViewModel
class ChatViewModel @Inject constructor(
    private val chatDao: ChatDao,
    private val claudeClient: ClaudeClient,
    private val speechManager: SpeechManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(ChatUiState())
    val uiState: StateFlow<ChatUiState> = _uiState.asStateFlow()

    init {
        loadMessages()
        checkApiKey()
        observeSpeech()
    }

    private fun observeSpeech() {
        viewModelScope.launch {
            speechManager.isListening.collect { isListening ->
                _uiState.update { it.copy(isListening = isListening) }
            }
        }

        viewModelScope.launch {
            speechManager.speechResult.collect { result ->
                if (result != null) {
                    _uiState.update { it.copy(inputText = result) }
                    speechManager.clearResult()
                    // Auto-send after voice input
                    sendMessage()
                }
            }
        }

        viewModelScope.launch {
            speechManager.error.collect { error ->
                if (error != null && error != "No speech detected" && error != "No speech input") {
                    _uiState.update { it.copy(error = error) }
                    speechManager.clearError()
                }
            }
        }
    }

    private fun loadMessages() {
        viewModelScope.launch {
            chatDao.getMessages().collect { messages ->
                _uiState.update { it.copy(messages = messages) }
            }
        }
    }

    private fun checkApiKey() {
        viewModelScope.launch {
            val apiKey = chatDao.getApiKey()
            _uiState.update { it.copy(hasApiKey = !apiKey.isNullOrBlank()) }
        }
    }

    fun updateInputText(text: String) {
        _uiState.update { it.copy(inputText = text) }
    }

    fun showApiKeyDialog() {
        _uiState.update { it.copy(showApiKeyDialog = true) }
    }

    fun hideApiKeyDialog() {
        _uiState.update { it.copy(showApiKeyDialog = false) }
    }

    fun saveApiKey(apiKey: String) {
        viewModelScope.launch {
            chatDao.saveApiKey(apiKey.trim())
            _uiState.update { it.copy(
                hasApiKey = true,
                showApiKeyDialog = false
            )}
        }
    }

    fun sendMessage() {
        val text = _uiState.value.inputText.trim()
        if (text.isBlank()) return

        viewModelScope.launch {
            // Clear input immediately
            _uiState.update { it.copy(inputText = "", isLoading = true, error = null) }

            // Save user message
            val userMessage = ChatMessage(
                role = "user",
                content = text
            )
            chatDao.insertMessage(userMessage)

            // Get API key from stored settings
            val storedKey = chatDao.getApiKey()
            if (storedKey.isNullOrBlank()) {
                _uiState.update { it.copy(isLoading = false, error = "Please set your Claude API key in Settings") }
                return@launch
            }
            val apiKey = storedKey

            // Build conversation history (last 20 messages)
            val recentMessages = chatDao.getRecentMessages(limit = 20)
                .reversed()  // Chronological order
                .map { ChatMessageDto(role = it.role, content = it.content) }

            // Build system prompt with context
            val systemPrompt = SystemPromptBuilder.buildSystemPrompt()

            // Send to Claude
            val result = claudeClient.sendMessage(
                apiKey = apiKey,
                messages = recentMessages,
                systemPrompt = systemPrompt,
                useFastModel = false  // Use Sonnet for quality
            )

            result.onSuccess { response ->
                // Save assistant response
                val assistantMessage = ChatMessage(
                    role = "assistant",
                    content = response
                )
                chatDao.insertMessage(assistantMessage)
                _uiState.update { it.copy(isLoading = false) }
            }.onFailure { error ->
                Log.e(TAG, "Error sending message", error)
                _uiState.update { it.copy(
                    isLoading = false,
                    error = error.message ?: "Failed to get response"
                )}
            }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(error = null) }
    }

    fun clearConversation() {
        viewModelScope.launch {
            chatDao.clearConversation()
        }
    }

    fun startVoiceInput() {
        speechManager.startListening()
    }

    fun stopVoiceInput() {
        speechManager.stopListening()
    }

    fun speakResponse(text: String) {
        speechManager.speak(text)
    }

    override fun onCleared() {
        super.onCleared()
        speechManager.release()
    }
}
