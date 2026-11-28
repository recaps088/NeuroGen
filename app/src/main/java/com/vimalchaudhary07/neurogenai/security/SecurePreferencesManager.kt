package com.vimalchaudhary07.neurogenai.security

import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import dagger.hilt.android.qualifiers.ApplicationContext
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private const val TAG = "SecurePrefs"

/**
 * Single source of truth for all persistent auth preferences.
 * All operations are suspend functions — call from Dispatchers.IO.
 *
 * Stored in DataStore (cleared on uninstall / Clear Data).
 * Defaults: hasPinSet=false, biometricEnabled=false — never true by default.
 */
@Singleton
class SecurePreferencesManager @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) {
    // ── Keys ─────────────────────────────────────────────────────────────────

    private val PIN_HASH_KEY        = stringPreferencesKey("auth_pin_hash")
    private val PIN_FAILURES = intPreferencesKey("auth_pin_failures")
    private val PIN_RETRY_AT = longPreferencesKey("auth_pin_retry_at")
    private val BIOMETRIC_ENABLED   = booleanPreferencesKey("auth_biometric_enabled")
    private val ONBOARDING_COMPLETE = booleanPreferencesKey("onboarding_complete")

    private val AI_MEMORY = booleanPreferencesKey("ai_memory_opt_in")
    private val AI_MOOD = booleanPreferencesKey("ai_mood_opt_in")

    data class AiContextSettings(val memory: Boolean = false, val mood: Boolean = false)
    val aiContextSettings = dataStore.data.map {
        AiContextSettings(it[AI_MEMORY] ?: false, it[AI_MOOD] ?: false)
    }
    suspend fun setAiMemory(enabled: Boolean) {
        dataStore.edit { it[AI_MEMORY] = enabled }
    }
    suspend fun setAiMood(enabled: Boolean) {
        dataStore.edit { it[AI_MOOD] = enabled }
    }

    // ── Onboarding ───────────────────────────────────────────────────────────

    /** Returns true if the user has completed initial profile/model onboarding. */
    suspend fun isOnboardingComplete(): Boolean {
        val result = dataStore.data.map { it[ONBOARDING_COMPLETE] ?: false }.first()
        Log.d(TAG, "isOnboardingComplete=$result")
        return result
    }

    /** Persists onboarding completion status. */
    suspend fun setOnboardingComplete(complete: Boolean) {
        dataStore.edit { it[ONBOARDING_COMPLETE] = complete }
        Log.d(TAG, "onboardingComplete set to $complete")
    }

    // ── PIN ──────────────────────────────────────────────────────────────────

    /** Returns true only if a PIN hash has actually been saved. Never defaults to true. */
    suspend fun hasPinSet(): Boolean {
        val result = dataStore.data.map { it[PIN_HASH_KEY] != null }.first()
        Log.d(TAG, "hasPinSet=$result")
        return result
    }

    /** Validates the entered PIN against the stored hash. Returns false if no PIN set. */
    suspend fun validatePin(enteredPin: String): Boolean {
        var valid = false
        dataStore.edit { prefs ->
            val stored = prefs[PIN_HASH_KEY] ?: return@edit
            val now = System.currentTimeMillis()
            if (now < (prefs[PIN_RETRY_AT] ?: 0L)) return@edit
            valid = PinHasher.verify(enteredPin, stored)
            if (valid) {
                if (PinHasher.isLegacy(stored)) prefs[PIN_HASH_KEY] = PinHasher.hash(enteredPin)
                prefs.remove(PIN_FAILURES)
                prefs.remove(PIN_RETRY_AT)
            } else {
                val failures = ((prefs[PIN_FAILURES] ?: 0) + 1).coerceIn(1, 100)
                prefs[PIN_FAILURES] = failures
                prefs[PIN_RETRY_AT] = now + PinRetryPolicy.delayMillis(failures)
            }
        }
        return valid
    }

    suspend fun savePin(pin: String) {
        val encoded = PinHasher.hash(pin)
        dataStore.edit {
            it[PIN_HASH_KEY] = encoded
            it.remove(PIN_FAILURES)
            it.remove(PIN_RETRY_AT)
        }
    }

    suspend fun clearPin() {
        dataStore.edit {
            it.remove(PIN_HASH_KEY)
            it.remove(PIN_FAILURES)
            it.remove(PIN_RETRY_AT)
        }
    }

    // ── Biometric ────────────────────────────────────────────────────────────

    /** Returns true only if the user explicitly enabled biometric. Never defaults to true. */
    suspend fun getBiometricEnabled(): Boolean {
        val result = dataStore.data.map { it[BIOMETRIC_ENABLED] ?: false }.first()
        Log.d(TAG, "biometricEnabled=$result")
        return result
    }

    /** Persist the biometric enabled flag. */
    suspend fun setBiometricEnabled(enabled: Boolean) {
        dataStore.edit { it[BIOMETRIC_ENABLED] = enabled }
        Log.d(TAG, "biometricEnabled set to $enabled")
    }

    // ── Reset ────────────────────────────────────────────────────────────────

    /** Wipes ALL auth preferences. Used when user removes PIN or auth is corrupted. */
    suspend fun clearAll() {
        dataStore.edit {
            it.remove(PIN_HASH_KEY)
            it.remove(PIN_FAILURES)
            it.remove(PIN_RETRY_AT)
            it.remove(BIOMETRIC_ENABLED)
        }
        Log.d(TAG, "All auth preferences cleared")
    }
}

// ── Crypto ───────────────────────────────────────────────────────────────────

internal fun String.sha256(): String {
    val digest = MessageDigest.getInstance("SHA-256").digest(toByteArray(Charsets.UTF_8))
    return digest.joinToString("") { "%02x".format(it) }
}
