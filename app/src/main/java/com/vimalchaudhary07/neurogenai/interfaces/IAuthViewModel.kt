package com.vimalchaudhary07.neurogenai.interfaces

import android.net.Uri
import com.vimalchaudhary07.neurogenai.model.AuthUiState
import kotlinx.coroutines.flow.StateFlow

interface IAuthViewModel {
    val uiState: StateFlow<AuthUiState>
    val authUiState: StateFlow<AuthUiState>
        get() = uiState

    val startupState: StateFlow<com.vimalchaudhary07.neurogenai.startup.StartupState>
        get() = kotlinx.coroutines.flow.MutableStateFlow(com.vimalchaudhary07.neurogenai.startup.StartupState.Ready)

    // ── Lock / Unlock ─────────────────────────────────────────────────────────
    fun unlock()
    fun lock()
    fun onBiometricResult(success: Boolean) {
        if (success) unlock() else Unit
    }

    // ── PIN ───────────────────────────────────────────────────────────────────
    fun submitPin(pin: String) = Unit
    fun setupPin(pin: String) = Unit
    fun removePin() = Unit
    suspend fun changeOrRemovePin(currentPin: String, replacement: String?): Boolean = false

    // ── Biometric ─────────────────────────────────────────────────────────────
    fun checkBiometricStatus() = Unit
    fun setupBiometric(enabled: Boolean) = Unit
    fun enableBiometric() = Unit
    fun disableBiometric() = Unit

    // ── Profile ───────────────────────────────────────────────────────────────
    fun setupProfile(name: String, tonePreference: String) = Unit
    fun updateDetailedProfile(
        age: Int?,
        gender: String?,
        goals: List<String>,
        conditions: List<String>,
        therapyStyle: String,
    ) = Unit
    fun connectWearable(wearableId: String?) = Unit

    // ── Onboarding ────────────────────────────────────────────────────────────
    fun completeOnboarding() = Unit

    // ── Recovery & Settings ───────────────────────────────────────────────────
    suspend fun factoryResetRequiresPin(): Boolean = error("Authentication unavailable")
    suspend fun performAuthenticatedFactoryReset(confirmation: String, pin: String, deviceAuthenticated: Boolean):
        com.vimalchaudhary07.neurogenai.security.FactoryResetResult =
        com.vimalchaudhary07.neurogenai.security.FactoryResetResult.DENIED
    fun retryDatabase() = Unit
    fun triggerEmergencyRecovery() = Unit
}
