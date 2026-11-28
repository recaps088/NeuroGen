package com.vimalchaudhary07.neurogenai.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vimalchaudhary07.neurogenai.interfaces.IWearableViewModel
import com.vimalchaudhary07.neurogenai.model.WearableBrand
import com.vimalchaudhary07.neurogenai.model.WearableUiState
import com.vimalchaudhary07.neurogenai.repository.UserProfileRepository
import com.vimalchaudhary07.neurogenai.wearable.WearableRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class WearableViewModel @Inject constructor(
    private val wearableRepository: WearableRepository,
    private val userProfileRepository: UserProfileRepository,
) : ViewModel(), IWearableViewModel {
    private val _uiState = MutableStateFlow(WearableUiState())
    override val uiState: StateFlow<WearableUiState> = _uiState.asStateFlow()
    private var refreshJob: Job? = null

    init {
        checkAvailability()
        viewModelScope.launch {
            try {
                val saved = userProfileRepository.getOrCreateProfile().connectedWearable
                val brand = WearableBrand.entries.firstOrNull { it.id == saved }
                if (brand != null && wearableRepository.grantedPermissions().isNotEmpty()) {
                    _uiState.update { it.copy(connectedBrand = brand, hasPermission = true) }
                    refreshData()
                }
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) { _uiState.update { it.copy(errorMessage = "Unable to restore wearable connection.") } }
        }
    }

    override fun checkAvailability() {
        _uiState.update { it.copy(isAvailable = wearableRepository.isAvailable()) }
    }

    override fun connectBrand(brand: WearableBrand) {
        if (_uiState.value.isConnecting) return
        _uiState.update { it.copy(isConnecting = true, errorMessage = null) }
        viewModelScope.launch {
            try {
                val granted = wearableRepository.grantedPermissions()
                if (granted.isEmpty()) {
                    _uiState.update { it.copy(hasPermission = false, connectedBrand = null,
                        errorMessage = "Health Connect access was not granted.") }
                    return@launch
                }
                userProfileRepository.updateConnectedWearable(brand.id)
                _uiState.update { it.copy(hasPermission = true, connectedBrand = brand) }
                refreshData()
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) {
                _uiState.update { it.copy(hasPermission = false, connectedBrand = null, errorMessage = "Could not connect to Health Connect.") }
            } finally { _uiState.update { it.copy(isConnecting = false) } }
        }
    }

    override fun disconnect() {
        refreshJob?.cancel()
        _uiState.value = WearableUiState(isAvailable = wearableRepository.isAvailable())
        viewModelScope.launch {
            try {
                userProfileRepository.updateConnectedWearable(null)
                wearableRepository.revokePermissions()
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) {
                _uiState.update { it.copy(errorMessage = "Disconnected in NeuroGen. Check Health Connect to revoke any remaining permissions.") }
            }
        }
    }

    override fun refreshData() {
        if (_uiState.value.connectedBrand == null || refreshJob?.isActive == true) return
        refreshJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                wearableRepository.observeWearableData().collect { snapshot ->
                    _uiState.update { it.copy(heartRateBpm = snapshot.heartRateBpm,
                        stepCount = snapshot.stepCount, spO2Percent = snapshot.spO2Percent,
                        sleepHours = snapshot.sleepHours, hrvRmssd = snapshot.hrvRmssd,
                        lastSyncTime = System.currentTimeMillis(), hasPermission = true, isLoading = false) }
                }
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) {
                _uiState.update { WearableUiState(isAvailable = wearableRepository.isAvailable(),
                    errorMessage = "Health data is unavailable or permission was revoked. Reconnect to refresh.") }
            } finally { _uiState.update { it.copy(isLoading = false) } }
        }
    }
}
