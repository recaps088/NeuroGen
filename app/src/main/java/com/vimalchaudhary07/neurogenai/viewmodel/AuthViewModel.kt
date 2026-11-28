package com.vimalchaudhary07.neurogenai.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vimalchaudhary07.neurogenai.interfaces.IAuthViewModel
import com.vimalchaudhary07.neurogenai.model.AuthUiState
import com.vimalchaudhary07.neurogenai.data.room.DatabaseManager
import com.vimalchaudhary07.neurogenai.data.room.DatabaseState
import com.vimalchaudhary07.neurogenai.startup.StartupCoordinator
import com.vimalchaudhary07.neurogenai.startup.StartupState
import com.vimalchaudhary07.neurogenai.repository.AuthRepository
import com.vimalchaudhary07.neurogenai.repository.UserProfileRepository
import com.vimalchaudhary07.neurogenai.security.AppLockManager
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val TAG = "AuthViewModel"

@HiltViewModel
class AuthViewModel @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val authRepository: AuthRepository,
    private val appLockManager: AppLockManager,
    private val userProfileRepository: UserProfileRepository,
    private val databaseManager: DatabaseManager,
    private val startupCoordinator: StartupCoordinator,
) : ViewModel(), IAuthViewModel {

    private val _uiState = MutableStateFlow(AuthUiState())
    override val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    val databaseState: StateFlow<DatabaseState> = databaseManager.state
    override val startupState: StateFlow<StartupState> = startupCoordinator.state

    init {
        // Start the unified startup sequence through StartupCoordinator
        startupCoordinator.start()

        // Sync AuthUiState once the central state machine reaches Ready status
        viewModelScope.launch {
            startupCoordinator.state.collect { state ->
                when (state) {
                    is StartupState.Ready -> {
                        // DB, Keystore and Auth are healthy! Load final parameters
                        viewModelScope.launch(Dispatchers.IO) {
                            val authResult = authRepository.loadAuthState()
                            val biometricAvailable = appLockManager.isBiometricAvailable()
                            val profile = try { userProfileRepository.getOrCreateProfile() } catch (e: Exception) { null }

                            _uiState.value = _uiState.value.copy(
                                isStateLoaded = true,
                                hasPinSet = authResult.hasPinSet,
                                biometricEnabled = authResult.biometricEnabled,
                                biometricAvailable = biometricAvailable,
                                isLocked = authResult.hasPinSet,
                                isSetupComplete = authResult.onboardingComplete,
                                userName = profile?.name ?: "",
                                tonePreference = profile?.tonePreference ?: "warm",
                                userAge = profile?.age,
                                userGender = profile?.gender,
                                userGoals = profile?.goals?.split("|")?.filter { it.isNotBlank() } ?: emptyList(),
                                userConditions = profile?.conditions?.split("|")?.filter { it.isNotBlank() } ?: emptyList(),
                                therapyStyle = profile?.therapyStyle ?: "supportive",
                                isProfileComplete = !profile?.name.isNullOrBlank() && profile?.age != null,
                            )
                        }
                    }
                    else -> {}
                }
            }
        }
    }

    // ── Security & Recovery Section ───────────────────────────────────────────




    override fun resetDatabase() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isStateLoaded = false) // Trigger overlay loader
            val success = startupCoordinator.resetDatabase()
            if (success) {
                _uiState.value = _uiState.value.copy(
                    isSetupComplete = false,
                    hasPinSet = false,
                    biometricEnabled = false,
                    isStateLoaded = true,
                )
            }
            withContext(Dispatchers.Main) {
                if (success) {
                    android.widget.Toast.makeText(context, "Database reset completed successfully.", android.widget.Toast.LENGTH_SHORT).show()
                } else {
                    android.widget.Toast.makeText(context, "Failed to reset database.", android.widget.Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    override fun retryDatabase() {
        viewModelScope.launch {
            startupCoordinator.retry()
        }
    }

    override fun triggerEmergencyRecovery() {
        viewModelScope.launch {
            databaseManager.triggerEmergencyRecoveryForTesting()
        }
    }

    // ── Lock / Unlock ─────────────────────────────────────────────────────────

    override fun unlock() {
        appLockManager.unlock()
        _uiState.value = _uiState.value.copy(
            isLocked = false,
            isAuthenticating = false,
            pinError = false,
        )
        Log.d(TAG, "App unlocked")
    }

    override fun lock() {
        appLockManager.lock()
        _uiState.value = _uiState.value.copy(isLocked = true)
        Log.d(TAG, "App locked")
    }

    override fun onBiometricResult(success: Boolean) {
        if (success) unlock()
        else _uiState.value = _uiState.value.copy(isAuthenticating = false)
    }

    // ── PIN ───────────────────────────────────────────────────────────────────

    override fun submitPin(pin: String) {
        if (_uiState.value.isAuthenticating) return
        _uiState.value = _uiState.value.copy(pinError = false, isAuthenticating = true)
        viewModelScope.launch {
            try {
                val valid = withContext(Dispatchers.IO) { authRepository.validatePin(pin) }
                if (valid) unlock()
                else _uiState.value = _uiState.value.copy(pinError = true, isAuthenticating = false)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiState.value = _uiState.value.copy(pinError = true, isAuthenticating = false)
            }
        }
    }

    override fun setupPin(pin: String) {
        if (_uiState.value.hasPinSet) return
        viewModelScope.launch(Dispatchers.IO) {
            if (authRepository.loadAuthState().hasPinSet) return@launch
            authRepository.savePin(pin)
            _uiState.value = _uiState.value.copy(
                hasPinSet = true,
                pinError = false,
                isLocked = false, // Just set up — don't lock immediately
            )
            Log.d(TAG, "PIN setup complete")
        }
    }

    /**
     * Removes all authentication.
     * After this, the app opens directly without any auth prompt.
     */
    // The old no-credential path is intentionally disabled.
    override fun removePin() = Unit

    override suspend fun changeOrRemovePin(currentPin: String, replacement: String?): Boolean {
        if (_uiState.value.isLocked || !_uiState.value.hasPinSet) return false
        if (replacement != null && !com.vimalchaudhary07.neurogenai.security.PinHasher.isValidPin(replacement)) return false
        return withContext(Dispatchers.IO) {
            try {
                if (!authRepository.validatePin(currentPin)) return@withContext false
                if (replacement == null) {
                    authRepository.removeAllAuth()
                    _uiState.value = _uiState.value.copy(hasPinSet = false, biometricEnabled = false, pinError = false)
                } else {
                    authRepository.savePin(replacement)
                    _uiState.value = _uiState.value.copy(pinError = false)
                }
                true
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (_: Exception) { false }
        }
    }

    // ── Biometric ─────────────────────────────────────────────────────────────

    override fun checkBiometricStatus() {
        _uiState.value = _uiState.value.copy(
            biometricAvailable = appLockManager.isBiometricAvailable(),
        )
    }

    /** Called from SecuritySetupScreen after PIN is set. */
    override fun setupBiometric(enabled: Boolean) {
        if (enabled) enableBiometric() else disableBiometric()
    }

    /** Enables biometric — creates keystore key and saves flag. */
    override fun enableBiometric() {
        viewModelScope.launch(Dispatchers.IO) {
            authRepository.enableBiometric()
            _uiState.value = _uiState.value.copy(biometricEnabled = true)
            Log.d(TAG, "Biometric enabled by user")
        }
    }

    /** Disables biometric — deletes keystore key and clears flag. */
    override fun disableBiometric() {
        viewModelScope.launch(Dispatchers.IO) {
            authRepository.disableBiometric()
            _uiState.value = _uiState.value.copy(biometricEnabled = false)
            Log.d(TAG, "Biometric disabled by user")
        }
    }

    // ── Profile ───────────────────────────────────────────────────────────────

    override fun setupProfile(name: String, tonePreference: String) {
        viewModelScope.launch(Dispatchers.IO) {
            userProfileRepository.updateProfileBasics(name, tonePreference)
            _uiState.value = _uiState.value.copy(
                userName = name.trim(),
                tonePreference = tonePreference,
                errorMessage = null,
            )
        }
    }

    override fun updateDetailedProfile(
        age: Int?,
        gender: String?,
        goals: List<String>,
        conditions: List<String>,
        therapyStyle: String,
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            userProfileRepository.updateDetailedProfile(
                age = age,
                gender = gender,
                goals = goals,
                conditions = conditions,
                therapyStyle = therapyStyle
            )
            _uiState.value = _uiState.value.copy(
                userAge = age,
                userGender = gender,
                userGoals = goals,
                userConditions = conditions,
                therapyStyle = therapyStyle,
                isProfileComplete = _uiState.value.userName.isNotBlank() && age != null,
            )
        }
    }

    override fun connectWearable(wearableId: String?) {
        viewModelScope.launch(Dispatchers.IO) {
            userProfileRepository.updateConnectedWearable(wearableId)
            _uiState.value = _uiState.value.copy(connectedWearable = wearableId)
        }
    }

    override fun completeOnboarding() {
        viewModelScope.launch(Dispatchers.IO) {
            authRepository.setOnboardingComplete(true)
            _uiState.value = _uiState.value.copy(isSetupComplete = true)
            Log.d(TAG, "Onboarding complete saved")
        }
    }
}
