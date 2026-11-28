package com.vimalchaudhary07.neurogenai.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vimalchaudhary07.neurogenai.data.room.entity.JournalEntry
import com.vimalchaudhary07.neurogenai.interfaces.IJournalViewModel
import com.vimalchaudhary07.neurogenai.model.JournalEntryUi
import com.vimalchaudhary07.neurogenai.model.JournalUiState
import com.vimalchaudhary07.neurogenai.repository.JournalRepository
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
class JournalViewModel @Inject constructor(
    private val journalRepository: JournalRepository,
    private val insightGenerator: com.vimalchaudhary07.neurogenai.llm.LocalInsightGenerator,
) : ViewModel(), IJournalViewModel {
    private val _uiState = MutableStateFlow(JournalUiState())
    override val uiState: StateFlow<JournalUiState> = _uiState.asStateFlow()

    private var entriesJob: Job? = null

    init {
        loadEntries()
    }

    override fun loadEntries() {
        entriesJob?.cancel()
        entriesJob = viewModelScope.launch {
            journalRepository.observeEntries()
                .catch { throwable ->
                    _uiState.update {
                        it.copy(errorMessage = throwable.message ?: "Unable to load journal entries.")
                    }
                }
                .collect { entries ->
                    val uiEntries = entries.map { it.toUi() }
                    _uiState.update {
                        it.copy(
                            entries = uiEntries,
                            filteredEntries = if (it.searchQuery.isBlank()) uiEntries else it.filteredEntries,
                        )
                    }
                }
        }
    }

    override fun updateDraftContent(content: String) {
        _uiState.update { it.copy(draftContent = content) }
    }

    override fun saveEntry(content: String, moodScore: Int?) {
        if (_uiState.value.isSaving) return
        val cleanContent = content.trim()
        if (cleanContent.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Journal entry cannot be empty.") }
            return
        }

        _uiState.update { it.copy(isSaving = true, errorMessage = null, savedEntryId = null) }
        viewModelScope.launch {
            runCatching { journalRepository.saveEntry(cleanContent, moodScore) }
                .onSuccess { savedEntry ->
                    _uiState.update {
                        it.copy(
                            selectedEntry = savedEntry.toUi(),
                            savedEntryId = savedEntry.id,
                            draftContent = "",
                            isSaving = false,
                        )
                    }
                }
                .onFailure { throwable ->
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            errorMessage = throwable.message ?: "Unable to save journal entry.",
                        )
                    }
                }
        }
    }

    override fun selectEntry(entryId: String) {
        _uiState.update { it.copy(isLoadingEntry = true, selectedEntry = null, errorMessage = null) }
        viewModelScope.launch {
            runCatching { journalRepository.selectEntry(entryId) }
                .onSuccess { entry ->
                    _uiState.update { it.copy(selectedEntry = entry?.toUi(), isLoadingEntry = false, errorMessage = if (entry == null) "Journal entry not found." else null) }
                }
                .onFailure { throwable ->
                    _uiState.update {
                        it.copy(isLoadingEntry = false, errorMessage = "Unable to open journal entry.")
                    }
                }
        }
    }

    override fun searchEntries(query: String) {
        entriesJob?.cancel()
        val cleanQuery = query.trim()
        _uiState.update { it.copy(searchQuery = cleanQuery, isSearching = cleanQuery.isNotBlank()) }
        if (cleanQuery.isBlank()) {
            loadEntries()
            return
        }

        entriesJob = viewModelScope.launch {
            journalRepository.searchEntries(cleanQuery)
                .catch { throwable ->
                    _uiState.update {
                        it.copy(
                            isSearching = false,
                            errorMessage = throwable.message ?: "Unable to search journal entries.",
                        )
                    }
                }
                .collect { entries ->
                    _uiState.update {
                        it.copy(
                            filteredEntries = entries.map { entry -> entry.toUi() },
                            isSearching = false,
                        )
                    }
                }
        }
    }

    override fun clearSearch() {
        _uiState.update {
            it.copy(searchQuery = "", filteredEntries = it.entries, isSearching = false)
        }
        loadEntries()
    }

    override fun deleteEntry(entryId: String) {
        if (_uiState.value.isSaving || _uiState.value.isGeneratingReflection) return
        _uiState.update { it.copy(isSaving = true, errorMessage = null, deletedEntryId = null) }
        viewModelScope.launch {
            runCatching { journalRepository.deleteEntry(entryId) }
                .onSuccess { _uiState.update { it.copy(isSaving = false, deletedEntryId = entryId) } }
                .onFailure { throwable ->
                    _uiState.update {
                        it.copy(isSaving = false, errorMessage = throwable.message ?: "Unable to delete journal entry.")
                    }
                }
        }
    }

    override fun editEntry(entryId: String, content: String, moodScore: Int?) {
        if (_uiState.value.isSaving || _uiState.value.isGeneratingReflection || content.isBlank()) return
        _uiState.update { it.copy(isSaving = true, errorMessage = null) }
        viewModelScope.launch {
            try {
                val updated = journalRepository.editEntry(entryId, content, moodScore)
                _uiState.update { it.copy(selectedEntry = updated.toUi(), editRevision = it.editRevision + 1) }
            } catch (e: kotlinx.coroutines.CancellationException) { throw e }
            catch (_: Exception) { _uiState.update { it.copy(errorMessage = "Could not save your changes. Try again.") } }
            finally { _uiState.update { it.copy(isSaving = false) } }
        }
    }

    override fun generateReflection(entryId: String) {
        if (_uiState.value.isGeneratingReflection || _uiState.value.isSaving) return
        _uiState.update { it.copy(isGeneratingReflection = true, errorMessage = null) }
        viewModelScope.launch {
            try {
                val entry = requireNotNull(journalRepository.selectEntry(entryId))
                val insight = insightGenerator.generate(listOf(entry.content), com.vimalchaudhary07.neurogenai.llm.InsightKind.JOURNAL)
                val updated = journalRepository.saveGeneratedInsight(entryId, insight)
                _uiState.update { it.copy(selectedEntry = updated.toUi()) }
            } catch (e: kotlinx.coroutines.CancellationException) { throw e }
            catch (_: Exception) {
                _uiState.update { it.copy(errorMessage = "Reflection unavailable. Check model activation, safety limits or try again when the AI is idle.") }
            } finally { _uiState.update { it.copy(isGeneratingReflection = false) } }
        }
    }

    override fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    private fun JournalEntry.toUi(): JournalEntryUi =
        JournalEntryUi(
            id = id,
            timestamp = timestamp,
            content = content,
            moodScore = moodScore,
            aiInsight = aiInsight,
        )
}
