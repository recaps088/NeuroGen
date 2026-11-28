package com.vimalchaudhary07.neurogenai.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vimalchaudhary07.neurogenai.notifications.ReminderScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

@HiltViewModel
class ReminderViewModel @Inject constructor(private val scheduler: ReminderScheduler) : ViewModel() {
    data class UiState(val settings: ReminderScheduler.Settings, val saving: Boolean = false, val message: String? = null)
    private val _state = MutableStateFlow(UiState(scheduler.settings()))
    val state = _state.asStateFlow()

    fun save(enabled: Boolean, hour: Int, minute: Int) {
        if (_state.value.saving) return
        _state.value = _state.value.copy(saving = true, message = null)
        viewModelScope.launch {
            try {
                scheduler.configure(enabled, hour, minute)
                _state.value = UiState(scheduler.settings(), message = if (enabled) "Daily reminder scheduled." else "Daily reminder disabled.")
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) { _state.value = UiState(scheduler.settings(), message = "Unable to update reminder. Check notification permission and try again.") }
        }
    }
}
