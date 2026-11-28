package com.vimalchaudhary07.neurogenai.startup

import android.util.Log
import com.vimalchaudhary07.neurogenai.data.room.DatabaseManager
import com.vimalchaudhary07.neurogenai.data.room.DatabaseState
import com.vimalchaudhary07.neurogenai.repository.AuthRepository
import com.vimalchaudhary07.neurogenai.repository.UserProfileRepository
import com.vimalchaudhary07.neurogenai.security.AppLockManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AppInitializationManager @Inject constructor(
    private val databaseManager: DatabaseManager,
    private val authRepository: AuthRepository,
    private val userProfileRepository: UserProfileRepository,
    private val appLockManager: AppLockManager,
) {
    private val _state = MutableStateFlow<StartupState>(StartupState.Initializing)
    val state: StateFlow<StartupState> = _state.asStateFlow()

    private val startupMutex = Mutex()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun startInitialization() {
        scope.launch {
            startupMutex.withLock {
                if (_state.value is StartupState.Ready) {
                    Log.d("STARTUP_DEBUG", "STARTUP_DEBUG: Already initialized.")
                    return@launch
                }
                executeStartup()
            }
        }
    }

    private suspend fun executeStartup() {
        Log.d("STARTUP_DEBUG", "STARTUP_DEBUG: startupStateChanged to Initializing")
        _state.value = StartupState.Initializing

        // Stage 1: Lightweight Keystore check
        try {
            java.security.KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
            Log.d("STARTUP_DEBUG", "STARTUP_DEBUG: Keystore checked successfully.")
        } catch (e: Exception) {
            Log.e("STARTUP_DEBUG", "STARTUP_DEBUG: Keystore error: ${e.message}")
        }

        // Stage 2: Database initialization
        Log.d("STARTUP_DEBUG", "STARTUP_DEBUG: startupStateChanged to CheckingDatabase")
        _state.value = StartupState.CheckingDatabase

        databaseManager.initialize()

        val dbState = databaseManager.state.first {
            it is DatabaseState.Success || it is DatabaseState.Error
        }

        when (dbState) {
            is DatabaseState.Success -> {
                Log.d("STARTUP_DEBUG", "STARTUP_DEBUG: startupStateChanged to DatabaseReady")
                _state.value = StartupState.DatabaseReady
                proceedToAuth()
            }
            is DatabaseState.Error -> {
                Log.w("STARTUP_DEBUG", "Database unavailable; preserving existing data.")
                _state.value = StartupState.Error("Unable to open the secure database. Existing data has been preserved. Please retry.")
            }
            else -> {}
        }
    }

    private suspend fun proceedToAuth() {
        Log.d("STARTUP_DEBUG", "STARTUP_DEBUG: startupStateChanged to AuthCheck")
        _state.value = StartupState.AuthCheck

        databaseManager.awaitInitialized()

        try {
            authRepository.loadAuthState()
            appLockManager.isBiometricAvailable()
            // getOrCreateProfile uses IGNORE conflict — will not overwrite a restored profile
            userProfileRepository.getOrCreateProfile()
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            _state.value = StartupState.Error("Authentication could not be initialized. Please retry.")
            return
        }

        Log.d("STARTUP_DEBUG", "STARTUP_DEBUG: startupStateChanged to Ready")
        _state.value = StartupState.Ready
    }

    suspend fun resetDatabase(): Boolean = withContext(Dispatchers.IO) {
        startupMutex.withLock {
            _state.value = StartupState.RecoveringDatabase
            try {
                databaseManager.resetDatabase()
                if (databaseManager.state.value !is DatabaseState.Success) {
                    _state.value = StartupState.Error("Database reset failed. Please retry.")
                    return@withLock false
                }
                authRepository.removeAllAuth()
                authRepository.setOnboardingComplete(false)
                executeStartup()
                _state.value is StartupState.Ready
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.value = StartupState.Error("Database reset failed. Please retry.")
                false
            }
        }
    }

    suspend fun retry() = withContext(Dispatchers.IO) {
        startupMutex.withLock {
            Log.d("STARTUP_DEBUG", "STARTUP_DEBUG: Retry triggered.")
            executeStartup()
        }
    }
}
