package com.shreyansh.aquafit

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class AiCoachViewModel(private val repository: AiRepository) : ViewModel() {

    private val _messages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val messages: StateFlow<List<ChatMessage>> = _messages.asStateFlow()

    private val _isTyping = MutableStateFlow(false)
    val isTyping: StateFlow<Boolean> = _isTyping.asStateFlow()

    private val _reports = MutableStateFlow<List<AiReport>>(emptyList())
    val reports: StateFlow<List<AiReport>> = _reports.asStateFlow()

    private val _isGeneratingReport = MutableStateFlow(false)
    val isGeneratingReport: StateFlow<Boolean> = _isGeneratingReport.asStateFlow()

    init {
        viewModelScope.launch {
            repository.getChatMessages().collect {
                _messages.value = it
            }
        }
        viewModelScope.launch {
            repository.getAllReports().collect {
                _reports.value = it
            }
        }
    }

    fun sendMessage(text: String) {
        if (text.isBlank()) return
        viewModelScope.launch {
            _isTyping.value = true
            repository.sendMessage(text)
            _isTyping.value = false
        }
    }

    fun generateReport() {
        viewModelScope.launch {
            _isGeneratingReport.value = true
            repository.generateDailyReport()
            _isGeneratingReport.value = false
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            repository.clearHistory()
        }
    }

    class Factory(private val repository: AiRepository) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(AiCoachViewModel::class.java)) {
                @Suppress("UNCHECKED_CAST")
                return AiCoachViewModel(repository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}
