package com.vimalchaudhary07.neurogenai.model

data class ChatUiState(
    val activeSessionId: String? = null,
    val sessionId: String = activeSessionId.orEmpty(),
    val sessions: List<ChatSessionUi> = emptyList(),
    val messages: List<ChatMessageUi> = emptyList(),
    val uiMessages: List<UiMessage> = emptyList(),
    val inputText: String = "",
    val isGenerating: Boolean = false,
    val isStreaming: Boolean = isGenerating,
    val streamingText: String = "",
    val sessionSummary: String = "",
    val isVoiceListening: Boolean = false,
    val isSpeaking: Boolean = false,
    val waveformAmplitude: Float = 0f,
    val crisisDetected: Boolean = false,
    val sessionDurationSeconds: Int = 0,
    val wearableData: WearableUiData? = null,
    val breathingBreakAvailable: Boolean = false,
    val error: String? = null,
    val isSessionActive: Boolean = activeSessionId != null,
    val errorMessage: String? = null,
    val trashedSessions: List<ChatSessionUi> = emptyList(),
    val isFinalizingSession: Boolean = false,
    val sessionSaveError: String? = null,
    val isGeneratingReflection: Boolean = false,
    val reflectionError: String? = null,
)

data class ChatSessionUi(
    val id: String,
    val title: String,
    val updatedAtEpochMillis: Long,
)

data class ChatMessageUi(
    val id: String,
    val sessionId: String,
    val role: ChatMessageRoleUi,
    val content: String,
    val createdAtEpochMillis: Long,
    val isCrisisFlagged: Boolean = false,
    val isSavedQuote: Boolean = false,
)

enum class ChatMessageRoleUi { USER, ASSISTANT, SYSTEM }

data class UiMessage(
    val id: String,
    val role: String,
    val content: String,
    val timestamp: Long,
    val isSavedQuote: Boolean = false,
)

data class WearableUiData(
    val isConnected: Boolean = false,
    val heartRateBpm: Int? = null,
    val stressScore: Int? = null,
    val lastSyncTime: Long = 0L,
)
