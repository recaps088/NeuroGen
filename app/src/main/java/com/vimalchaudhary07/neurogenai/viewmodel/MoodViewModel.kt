package com.vimalchaudhary07.neurogenai.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vimalchaudhary07.neurogenai.data.room.entity.MoodEntry
import com.vimalchaudhary07.neurogenai.interfaces.IMoodViewModel
import com.vimalchaudhary07.neurogenai.model.MoodEntryUi
import com.vimalchaudhary07.neurogenai.model.MoodUiState
import com.vimalchaudhary07.neurogenai.repository.MoodRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class MoodViewModel @Inject constructor(
    private val moodRepository: MoodRepository,
) : ViewModel(), IMoodViewModel {
    private val _uiState = MutableStateFlow(MoodUiState(isLoading = true))
    override val uiState: StateFlow<MoodUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null

    init {
        loadMoodEntries()
    }

    override fun loadMoodEntries() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            moodRepository.observeMoodState()
                .catch { throwable ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = throwable.message ?: "Unable to load mood entries.",
                        )
                    }
                }
                .collect { analytics ->
                    _uiState.update { current -> current.copy(
                        entries = analytics.entries.map { it.toUi() },
                        weeklyEntries = analytics.weeklyEntries.map { it.toUi() },
                        monthlyEntries = analytics.monthlyEntries.map { it.toUi() },
                        weeklyScores = analytics.weeklyScores,
                        monthlyHeatmap = analytics.monthlyHeatmap,
                        moodStreak = analytics.moodStreak,
                        weeklyInsight = analytics.weeklyInsight,
                        isLoading = false,
                    ) }
                }
        }
    }

    override fun logMood(score: Int, emotions: List<String>, note: String?) {
        if (_uiState.value.isSaving) return
        _uiState.update { it.copy(isSaving = true, savedMoodId = null, errorMessage = null) }
        viewModelScope.launch {
            try {
                val id = moodRepository.logMood(score, emotions, note)
                _uiState.update { it.copy(isSaving = false, savedMoodId = id) }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiState.update { it.copy(isSaving = false, errorMessage = "Unable to save mood entry.") }
            }
        }
    }

    override fun deleteMoodEntry(entryId: String) {
        viewModelScope.launch {
            runCatching { moodRepository.deleteMoodEntry(entryId) }
                .onFailure { throwable ->
                    _uiState.update {
                        it.copy(errorMessage = throwable.message ?: "Unable to delete mood entry.")
                    }
                }
        }
    }

    override fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    private fun MoodEntry.toUi(): MoodEntryUi =
        MoodEntryUi(
            id = id,
            timestamp = timestamp,
            score = score,
            emotions = emotion.split(",").map { it.trim() }.filter { it.isNotBlank() },
            note = note,
        )
}
