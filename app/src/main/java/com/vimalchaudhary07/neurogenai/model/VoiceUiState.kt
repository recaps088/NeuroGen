package com.vimalchaudhary07.neurogenai.model

data class VoiceUiState(
    val isListening: Boolean = false,
    val partialTranscript: String = "",
    val amplitude: Float = 0f,
    val isFinal: Boolean = false,
    val errorMessage: String? = null,
)
