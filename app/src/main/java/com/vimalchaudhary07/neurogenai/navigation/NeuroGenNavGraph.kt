package com.vimalchaudhary07.neurogenai.navigation

import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.hilt.navigation.compose.hiltViewModel
import com.vimalchaudhary07.neurogenai.interfaces.IAuthViewModel
import com.vimalchaudhary07.neurogenai.viewmodel.ChatViewModel
import com.vimalchaudhary07.neurogenai.viewmodel.JournalViewModel
import com.vimalchaudhary07.neurogenai.viewmodel.ModelSetupViewModel
import com.vimalchaudhary07.neurogenai.viewmodel.MoodViewModel
import com.vimalchaudhary07.neurogenai.viewmodel.WearableViewModel
import com.vimalchaudhary07.neurogenai.ui.chat.ActiveChatScreen
import com.vimalchaudhary07.neurogenai.ui.chat.SessionSummaryScreen
import com.vimalchaudhary07.neurogenai.ui.chat.TrashSessionsScreen
import com.vimalchaudhary07.neurogenai.ui.home.MainScaffold
import com.vimalchaudhary07.neurogenai.ui.insights.MoodEntryScreen
import com.vimalchaudhary07.neurogenai.ui.journal.JournalEntryScreen
import com.vimalchaudhary07.neurogenai.ui.onboarding.ModelSelectionScreen
import com.vimalchaudhary07.neurogenai.ui.onboarding.PrivacyPledgeScreen
import com.vimalchaudhary07.neurogenai.ui.onboarding.SecuritySetupScreen
import com.vimalchaudhary07.neurogenai.ui.onboarding.SetupProfileScreen
import com.vimalchaudhary07.neurogenai.ui.onboarding.WelcomeScreen
import com.vimalchaudhary07.neurogenai.ui.splash.SplashScreen
import com.vimalchaudhary07.neurogenai.ui.system.BiometricLockScreen
import com.vimalchaudhary07.neurogenai.ui.settings.ModelManagementScreen
import com.vimalchaudhary07.neurogenai.ui.settings.SecurityScreen

@Composable
fun NeuroGenNavGraph(
    authViewModel: IAuthViewModel,
    modifier: Modifier = Modifier,
) {
    val navController = rememberNavController()

    val authState by authViewModel.uiState.collectAsState()
    val configuredName = authState.userName.ifBlank { "there" }
    val userConditions = authState.userConditions

    // Centralized Navigation Force-Purge on DB Reset:
    // If onboarding complete turns to false, immediately pop the entire backstack
    // and drop the user back to the welcome onboarding screen.
    LaunchedEffect(authState.isSetupComplete, authState.isStateLoaded) {
        if (authState.isSetupComplete == false && authState.isStateLoaded) {
            Log.d("STARTUP_DEBUG", "STARTUP_DEBUG: navigationTriggered to welcome onboarding")
            navController.navigate("welcome") {
                popUpTo(0) { inclusive = true }
            }
        }
    }



    NavHost(
        navController = navController,
        startDestination = "splash",
        modifier = modifier,
    ) {
        composable("splash") {
            val startupState by authViewModel.startupState.collectAsState()
            SplashScreen(
                startupState = startupState,
                isStateLoaded = authState.isStateLoaded,
                onSplashComplete = {
                    val state = authViewModel.authUiState.value

                    Log.d("AUTH_DEBUG", buildString {
                        append("isStateLoaded=${state.isStateLoaded} | ")
                        append("isSetupComplete=${state.isSetupComplete} | ")
                        append("hasPinSet=${state.hasPinSet} | ")
                        append("isLocked=${state.isLocked}")
                    })

                    when {
                        // RC4/RC5 FIX: If state not loaded yet, do NOT navigate anywhere.
                        // Routing to 'welcome' as a "safe default" was treating restored sessions
                        // as fresh installs and destroying imported data.
                        // In practice this branch should never fire because SplashScreen only
                        // calls onSplashComplete() when StartupState.Ready — which means
                        // AuthViewModel has already set isStateLoaded=true.
                        !state.isStateLoaded -> {
                            Log.w("AUTH_DEBUG", "State not loaded after splash — staying on splash (should not happen)")
                            // Do nothing — stay on splash. The StartupCoordinator will
                            // emit Ready again once state is truly loaded.
                        }

                        // Onboarding incomplete → show welcome/setup flow
                        !state.isSetupComplete -> {
                            navController.navigate("welcome") {
                                popUpTo("splash") { inclusive = true }
                            }
                        }

                        // Setup complete, no PIN → go directly to home
                        !state.hasPinSet || !state.isLocked -> {
                            navController.navigate("home") {
                                popUpTo("splash") { inclusive = true }
                            }
                        }

                        // Setup complete + PIN set → show lock screen
                        else -> {
                            navController.navigate("lock") {
                                popUpTo("splash") { inclusive = true }
                            }
                        }
                    }
                },
                onRetry = { authViewModel.retryDatabase() }
            )
        }

        composable("lock") {
            BiometricLockScreen(
                viewModel = authViewModel,
                userName = configuredName,
                onUnlocked = {
                    navController.navigate("home") {
                        popUpTo("lock") { inclusive = true }
                    }
                },
            )
        }

        composable("welcome") {
            WelcomeScreen(
                onBeginClicked = { navController.navigate("privacy_pledge") },
            )
        }

        composable("privacy_pledge") {
            PrivacyPledgeScreen(
                onBack = { navController.popBackStack() },
                onPledgeAccepted = { navController.navigate("setup_profile") },
            )
        }

        composable("setup_profile") {
            SetupProfileScreen(
                onProfileSetupComplete = { name, tone ->
                    authViewModel.setupProfile(name, tone)
                    navController.navigate("security_setup")
                },
            )
        }

        composable("security_setup") {
            SecuritySetupScreen(
                onSecuritySetupComplete = { pin, useBiometric ->
                    if (pin != null) authViewModel.setupPin(pin)
                    authViewModel.setupBiometric(useBiometric)
                    navController.navigate("model_selection")
                },
            )
        }

        composable("model_selection") {
            val modelSetupViewModel: ModelSetupViewModel = hiltViewModel()
            ModelSelectionScreen(
                viewModel = modelSetupViewModel,
                onSetupComplete = {
                    authViewModel.completeOnboarding()
                    navController.navigate("home") {
                        popUpTo("welcome") { inclusive = true }
                    }
                },
            )
        }

        composable("home") {
            val exerciseViewModel: com.vimalchaudhary07.neurogenai.viewmodel.ExerciseViewModel = hiltViewModel()
            val exerciseHistory = exerciseViewModel.history.collectAsState().value
            MainScaffold(
                chatViewModel = hiltViewModel<ChatViewModel>(),
                authViewModel = authViewModel,
                moodViewModel = hiltViewModel<MoodViewModel>(),
                journalViewModel = hiltViewModel<JournalViewModel>(),
                wearableViewModel = hiltViewModel<WearableViewModel>(),
                userName = configuredName,
                moodScore = 5,
                userConditions = userConditions,
                onStartChat = { navController.navigate("active_chat") { launchSingleTop = true } },
                onSessionSelected = { navController.navigate("active_chat") },
                onAddMoodClick = { navController.navigate("mood_entry") },
                onAddJournalEntry = { navController.navigate("journal_entry/new") },
                onSelectJournalEntry = { entryId -> navController.navigate("journal_entry/$entryId") },
                onNavigateToModelManagement = { navController.navigate("model_management") },
                onNavigateToSecurity = { navController.navigate("security_settings") },
                onNavigateToTrash = { navController.navigate("trash_bin") },
                onSaveExerciseRecord = exerciseViewModel::saveRecord,
                exerciseHistory = exerciseHistory,
                onRetryExerciseHistory = exerciseViewModel::reloadHistory,
                onNavigateToAiSettings = { navController.navigate("ai_context_settings") },
                onNavigateToReminders = { navController.navigate("reminder_settings") },
            )
        }

        composable("active_chat") { entry ->
            val homeEntry = remember(entry) { navController.getBackStackEntry("home") }
            val chatViewModel: ChatViewModel = hiltViewModel(homeEntry)
            val finish: () -> Unit = {
                val completedId = chatViewModel.uiState.value.activeSessionId
                if (completedId != null) {
                    chatViewModel.endSession()
                    navController.navigate("session_summary/$completedId") {
                        popUpTo("active_chat") { inclusive = true }
                        launchSingleTop = true
                    }
                } else {
                    navController.popBackStack()
                }
            }
            BackHandler(onBack = finish)
            ActiveChatScreen(viewModel = chatViewModel, onBack = finish)
        }

        composable("session_summary/{sessionId}") { backStackEntry ->
            val sessionId = backStackEntry.arguments?.getString("sessionId").orEmpty()
            val homeEntry = remember(backStackEntry) { navController.getBackStackEntry("home") }
            val chatViewModel: ChatViewModel = hiltViewModel(homeEntry)
            SessionSummaryScreen(
                viewModel = chatViewModel,
                sessionId = sessionId,
                onSaveSession = { navController.popBackStack("home", inclusive = false) },
                onViewTranscript = {},
            )
        }

        composable("trash_bin") {
            val chatViewModel: ChatViewModel = hiltViewModel()
            TrashSessionsScreen(
                viewModel = chatViewModel,
                onBack = { navController.popBackStack() }
            )
        }

        composable("mood_entry") {
            val moodViewModel: MoodViewModel = hiltViewModel()
            MoodEntryScreen(
                viewModel = moodViewModel,
                onBack = { navController.popBackStack() },
                onMoodLogged = {
                    navController.navigate("home") {
                        popUpTo("home") { inclusive = true }
                    }
                },
            )
        }

        composable("journal_entry/{entryId}") { backStackEntry ->
            val entryId = backStackEntry.arguments?.getString("entryId").orEmpty()
            val journalViewModel: JournalViewModel = hiltViewModel()
            val chatViewModel: ChatViewModel = hiltViewModel()
            JournalEntryScreen(
                viewModel = journalViewModel,
                chatViewModel = chatViewModel,
                entryId = entryId,
                onBack = { navController.popBackStack() },
                onSave = {
                    navController.navigate("home") {
                        popUpTo("home") { inclusive = true }
                    }
                },
            )
        }

        composable("model_management") {
            val modelSetupViewModel: ModelSetupViewModel = hiltViewModel()
            ModelManagementScreen(
                viewModel = modelSetupViewModel,
                onBack = { navController.popBackStack() },
            )
        }

        composable("security_settings") {
            SecurityScreen(
                viewModel = authViewModel,
                onBack = { navController.popBackStack() },
                onBackup = { navController.navigate("backup_settings") },
            )
        }
        composable("reminder_settings") {
            val vm: com.vimalchaudhary07.neurogenai.viewmodel.ReminderViewModel = hiltViewModel()
            com.vimalchaudhary07.neurogenai.ui.settings.ReminderScreen(vm) { navController.popBackStack() }
        }
        composable("ai_context_settings") {
            val vm: com.vimalchaudhary07.neurogenai.viewmodel.AiContextViewModel = hiltViewModel()
            com.vimalchaudhary07.neurogenai.ui.settings.AiContextScreen(vm) { navController.popBackStack() }
        }
        composable("backup_settings") {
            val backupViewModel: com.vimalchaudhary07.neurogenai.viewmodel.BackupViewModel = hiltViewModel()
            com.vimalchaudhary07.neurogenai.ui.settings.BackupScreen(backupViewModel) {
                navController.popBackStack()
            }
        }
    }
}
