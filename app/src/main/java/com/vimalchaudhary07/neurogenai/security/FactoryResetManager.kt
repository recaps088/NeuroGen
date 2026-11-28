package com.vimalchaudhary07.neurogenai.security

import android.app.ActivityManager
import android.app.KeyguardManager
import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

enum class FactoryResetResult { REQUESTED, DENIED, FAILED }

@Singleton
class FactoryResetManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val preferences: SecurePreferencesManager,
) {
    private val mutex = Mutex()

    suspend fun requiresPin(): Boolean = withContext(Dispatchers.IO) { preferences.hasPinSet() }

    // Called only by the internal UI after a successful fresh Android credential result.
    // Read app PIN requirements independently of the database or the displayed auth state.
    suspend fun reset(confirmation: String, pin: String, deviceAuthenticated: Boolean): FactoryResetResult =
        withContext(Dispatchers.IO) {
            mutex.withLock {
                try {
                    val secure = context.getSystemService(KeyguardManager::class.java)?.isDeviceSecure == true
                    if (!deviceAuthenticated || !secure || confirmation != FactoryResetPolicy.CONFIRMATION) {
                        return@withLock FactoryResetResult.DENIED
                    }
                    val pinConfigured = preferences.hasPinSet()
                    val verified = pinConfigured && preferences.validatePin(pin)
                    if (!FactoryResetPolicy.permits(confirmation, deviceAuthenticated, secure, pinConfigured, verified)) {
                        return@withLock FactoryResetResult.DENIED
                    }
                    // Delegate to Android's package-data clear operation. This does not require
                    // opening SQLCipher, does not race an in-process Room reopen, and terminates
                    // the app. Includes app-owned preferences, models, DB sidecars and keys.
                    val manager = context.getSystemService(ActivityManager::class.java)
                        ?: return@withLock FactoryResetResult.FAILED
                    if (manager.clearApplicationUserData()) FactoryResetResult.REQUESTED
                    else FactoryResetResult.FAILED
                } catch (e: CancellationException) { throw e }
                catch (_: Exception) { FactoryResetResult.FAILED }
            }
        }
}
