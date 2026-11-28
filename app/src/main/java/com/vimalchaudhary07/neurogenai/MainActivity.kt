package com.vimalchaudhary07.neurogenai

import android.os.Bundle
import android.os.SystemClock
import android.view.WindowManager
import androidx.fragment.app.FragmentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import com.vimalchaudhary07.neurogenai.startup.StartupState
import com.vimalchaudhary07.neurogenai.navigation.NeuroGenNavGraph
import com.vimalchaudhary07.neurogenai.ui.system.DatabaseRecoveryScreen
import com.vimalchaudhary07.neurogenai.ui.system.BiometricLockScreen
import com.vimalchaudhary07.neurogenai.ui.splash.SplashScreen
import com.vimalchaudhary07.neurogenai.ui.theme.NeuroGenTheme
import com.vimalchaudhary07.neurogenai.viewmodel.AuthViewModel
import com.vimalchaudhary07.neurogenai.speech.SpeechToTextEngine
import com.vimalchaudhary07.neurogenai.speech.TextToSpeechEngine
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : FragmentActivity() {
    private val authViewModel: AuthViewModel by viewModels()
    @Inject lateinit var speechToText: SpeechToTextEngine
    @Inject lateinit var textToSpeech: TextToSpeechEngine
    private var backgroundSince: Long? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Do not expose private app content in screenshots or the recents preview.
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        enableEdgeToEdge()
        setContent {
            NeuroGenTheme {
                val startupState by authViewModel.startupState.collectAsState()
                val auth by authViewModel.uiState.collectAsState()
                when {
                    startupState is StartupState.Error -> {
                        val state = startupState as StartupState.Error
                        val dbState by authViewModel.databaseState.collectAsState()
                        val errorType = (dbState as? com.vimalchaudhary07.neurogenai.data.room.DatabaseState.Error)?.errorType
                            ?: com.vimalchaudhary07.neurogenai.data.room.DatabaseErrorType.UNKNOWN
                        var showFactoryReset by remember { mutableStateOf(false) }
                        if (showFactoryReset) com.vimalchaudhary07.neurogenai.ui.settings.FactoryResetDialog(authViewModel) { showFactoryReset = false }
                        DatabaseRecoveryScreen(
                            errorMessage = state.message,
                            errorType = errorType,
                            onReset = { showFactoryReset = true },
                            onRetry = { authViewModel.retryDatabase() },
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    startupState !is StartupState.Ready || !auth.isStateLoaded -> {
                        SplashScreen(startupState = startupState, isStateLoaded = auth.isStateLoaded,
                            onSplashComplete = {}, onRetry = { authViewModel.retryDatabase() })
                    }
                    auth.hasPinSet && auth.isLocked -> {
                        // The private navigation graph is not composed while locked.
                        BiometricLockScreen(viewModel = authViewModel, userName = "there", onUnlocked = {})
                    }
                    else -> NeuroGenNavGraph(authViewModel = authViewModel, modifier = Modifier.fillMaxSize())
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        val since = backgroundSince
        backgroundSince = null
        if (since != null && SystemClock.elapsedRealtime() - since >= AUTO_LOCK_MILLIS &&
            authViewModel.uiState.value.hasPinSet) {
            authViewModel.lock()
        }
    }

    override fun onStop() {
        if (!isChangingConfigurations) {
            backgroundSince = SystemClock.elapsedRealtime()
            speechToText.cancelListening()
            textToSpeech.stop()
        }
        super.onStop()
    }

    private companion object {
        const val AUTO_LOCK_MILLIS = 60_000L
    }
}
