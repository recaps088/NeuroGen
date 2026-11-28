package com.vimalchaudhary07.neurogenai.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vimalchaudhary07.neurogenai.data.room.entity.JournalEntry
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import com.vimalchaudhary07.neurogenai.repository.JournalRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class ExerciseViewModel @Inject constructor(private val journalRepository: JournalRepository) : ViewModel() {
    data class HistoryState(val records: List<JournalEntry> = emptyList(), val loading: Boolean = true, val error: String? = null)
    private val _history = MutableStateFlow(HistoryState())
    val history = _history.asStateFlow()
    private var historyJob: Job? = null
    init { reloadHistory() }
    fun reloadHistory() {
        historyJob?.cancel()
        _history.value = HistoryState()
        historyJob = viewModelScope.launch {
            journalRepository.observeExerciseRecords()
                .catch { _history.value = HistoryState(loading = false, error = "Unable to load saved exercises.") }
                .collect { _history.value = HistoryState(records = it, loading = false) }
        }
    }

    /** Only called after an explicit save action. Records are stored in the encrypted journal. */
    suspend fun saveRecord(content: String) {
        require(content.isNotBlank())
        journalRepository.saveEntry(content, null)
    }
}
