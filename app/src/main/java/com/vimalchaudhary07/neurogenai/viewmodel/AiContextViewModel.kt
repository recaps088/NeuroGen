package com.vimalchaudhary07.neurogenai.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vimalchaudhary07.neurogenai.security.SecurePreferencesManager
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class AiContextViewModel @Inject constructor(private val preferences: SecurePreferencesManager) : ViewModel() {
    val settings = preferences.aiContextSettings.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000),
        SecurePreferencesManager.AiContextSettings())
    private val _error = MutableStateFlow<String?>(null)
    val error = _error.asStateFlow()
    fun setMemory(value: Boolean) = update { preferences.setAiMemory(value) }
    fun setMood(value: Boolean) = update { preferences.setAiMood(value) }
    private fun update(action: suspend () -> Unit) {
        viewModelScope.launch {
            try { action(); _error.value = null }
            catch (e: CancellationException) { throw e }
            catch (_: Exception) { _error.value = "Unable to save preference." }
        }
    }
}
