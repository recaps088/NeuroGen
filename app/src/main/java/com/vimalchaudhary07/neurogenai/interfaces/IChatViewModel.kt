package com.vimalchaudhary07.neurogenai.interfaces

import com.vimalchaudhary07.neurogenai.model.ChatUiState
import com.vimalchaudhary07.neurogenai.model.VoiceUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

interface IChatViewModel {
    val uiState: StateFlow<ChatUiState>
    val chatUiState: StateFlow<ChatUiState>
        get() = uiState
    val voiceState: StateFlow<VoiceUiState>
        get() = MutableStateFlow(VoiceUiState())

    fun refresh() = Unit

    fun startNewSession()
    fun selectSession(sessionId: String)
    fun updateInput(text: String)
    fun sendMessage()
    fun sendMessage(text: String) {
        updateInput(text)
        sendMessage()
    }
    fun stopGeneration()
    fun startVoiceInput() = Unit
    fun stopVoiceInput() = Unit
    fun speakMessage(messageId: String) = Unit
    fun stopSpeaking() = Unit
    fun endSession() = Unit
    fun generateSessionReflection(sessionId: String) = Unit
    fun dismissCrisisAlert() = Unit
    fun requestBreathingBreak() = Unit
    fun saveMessageAsQuote(messageId: String) = Unit
    fun trashSession(sessionId: String) = Unit
    fun restoreSession(sessionId: String) = Unit
    fun permanentlyDeleteSession(sessionId: String) = Unit
    fun clearTrash() = Unit
}
