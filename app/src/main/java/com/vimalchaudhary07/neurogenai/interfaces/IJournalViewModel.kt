package com.vimalchaudhary07.neurogenai.interfaces

import com.vimalchaudhary07.neurogenai.model.JournalUiState
import kotlinx.coroutines.flow.StateFlow

interface IJournalViewModel {
    val uiState: StateFlow<JournalUiState>
    val journalUiState: StateFlow<JournalUiState>
        get() = uiState

    fun loadEntries()
    fun updateDraftContent(content: String)
    fun saveEntry(content: String, moodScore: Int? = null)
    fun selectEntry(entryId: String)
    fun searchEntries(query: String)
    fun clearSearch()
    fun deleteEntry(entryId: String) = Unit
    fun clearError() = Unit
    fun generateReflection(entryId: String) = Unit
    fun editEntry(entryId: String, content: String, moodScore: Int?) = Unit
}
