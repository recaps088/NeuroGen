package com.vimalchaudhary07.neurogenai.interfaces

import com.vimalchaudhary07.neurogenai.model.MoodUiState
import kotlinx.coroutines.flow.StateFlow

interface IMoodViewModel {
    val uiState: StateFlow<MoodUiState>
    val moodUiState: StateFlow<MoodUiState>
        get() = uiState

    fun loadMoodEntries()
    fun logMood(score: Int, emotions: List<String>, note: String? = null)
    fun deleteMoodEntry(entryId: String) = Unit
    fun clearError() = Unit
    fun generateWeeklyReflection() = Unit
}
