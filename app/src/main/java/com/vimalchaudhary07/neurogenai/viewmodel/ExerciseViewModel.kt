package com.vimalchaudhary07.neurogenai.viewmodel

import androidx.lifecycle.ViewModel
import com.vimalchaudhary07.neurogenai.repository.JournalRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class ExerciseViewModel @Inject constructor(private val journalRepository: JournalRepository) : ViewModel() {
    /** Only called after an explicit save action. Records are stored in the encrypted journal. */
    suspend fun saveRecord(content: String) {
        require(content.isNotBlank())
        journalRepository.saveEntry(content, null)
    }
}
