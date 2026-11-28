package com.vimalchaudhary07.neurogenai.model

data class MoodUiState(
    val entries: List<MoodEntryUi> = emptyList(),
    val weeklyEntries: List<MoodEntryUi> = emptyList(),
    val monthlyEntries: List<MoodEntryUi> = emptyList(),
    val weeklyScores: List<Float> = emptyList(),
    val monthlyHeatmap: List<Int> = emptyList(),
    val moodStreak: Int = 0,
    val weeklyInsight: String = "",
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val isSaving: Boolean = false,
    val savedMoodId: String? = null,
    val weeklyReflection: String? = null,
    val isGeneratingReflection: Boolean = false,
    val reflectionError: String? = null,
)

data class MoodEntryUi(
    val id: String,
    val timestamp: Long,
    val score: Int,
    val emotions: List<String> = emptyList(),
    val note: String? = null,
)
