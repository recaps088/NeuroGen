package com.vimalchaudhary07.neurogenai.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vimalchaudhary07.neurogenai.security.BackupManager
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

@HiltViewModel
class BackupViewModel @Inject constructor(private val backupManager: BackupManager) : ViewModel() {
    data class UiState(val busy: Boolean = false, val message: String? = null, val error: String? = null)
    private val _state = MutableStateFlow(UiState())
    val state = _state.asStateFlow()

    fun export(uri: Uri, password: CharArray) = runBackup(password, false) { backupManager.exportTo(uri, password) }
    fun restore(uri: Uri, password: CharArray) = runBackup(password, true) { backupManager.restoreFrom(uri, password) }

    private fun runBackup(password: CharArray, restore: Boolean, operation: suspend () -> Int) {
        if (_state.value.busy) { password.fill('\u0000'); return }
        _state.value = UiState(busy = true)
        viewModelScope.launch {
            try {
                val count = operation()
                _state.value = UiState(message = if (restore)
                    "Restored $count records. Restart NeuroGen to reload your profile and history."
                    else "Encrypted backup saved ($count records). Keep your passphrase safe.")
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _state.value = UiState(error = if (restore)
                    "Restore failed. Check the passphrase and backup file. No replacement was committed."
                    else "Backup could not be saved. Check available storage and the destination.")
            } finally { password.fill('\u0000') }
        }
    }
}
