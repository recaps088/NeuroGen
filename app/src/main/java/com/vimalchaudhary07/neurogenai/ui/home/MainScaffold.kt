package com.vimalchaudhary07.neurogenai.ui.home

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.vimalchaudhary07.neurogenai.interfaces.IAuthViewModel
import com.vimalchaudhary07.neurogenai.interfaces.IChatViewModel
import com.vimalchaudhary07.neurogenai.interfaces.IJournalViewModel
import com.vimalchaudhary07.neurogenai.interfaces.IMoodViewModel
import com.vimalchaudhary07.neurogenai.interfaces.IWearableViewModel
import com.vimalchaudhary07.neurogenai.ui.chat.SessionHomeScreen
import com.vimalchaudhary07.neurogenai.ui.exercises.ExerciseLibraryScreen
import com.vimalchaudhary07.neurogenai.ui.insights.MoodDashboardScreen
import com.vimalchaudhary07.neurogenai.ui.profile.ProfileScreen

@Composable
fun MainScaffold(
    chatViewModel: IChatViewModel,
    authViewModel: IAuthViewModel,
    moodViewModel: IMoodViewModel,
    journalViewModel: IJournalViewModel,
    wearableViewModel: IWearableViewModel,
    userName: String = "there",
    moodScore: Int = 5,
    userConditions: List<String> = emptyList(),
    onStartChat: () -> Unit,
    onSessionSelected: (sessionId: String) -> Unit,
    onAddMoodClick: () -> Unit,
    onAddJournalEntry: () -> Unit,
    onSelectJournalEntry: (String) -> Unit,
    onNavigateToModelManagement: () -> Unit = {},
    onNavigateToSecurity: () -> Unit = {},
    onNavigateToTrash: () -> Unit = {},
    modifier: Modifier = Modifier,
    onSaveExerciseRecord: (suspend (String) -> Unit)? = null,
    onNavigateToAiSettings: () -> Unit = {},
    onNavigateToReminders: () -> Unit = {},
    exerciseHistory: com.vimalchaudhary07.neurogenai.viewmodel.ExerciseViewModel.HistoryState? = null,
    onRetryExerciseHistory: () -> Unit = {},
) {
    val navController = rememberNavController()
    val wearableState by wearableViewModel.uiState.collectAsStateWithLifecycle()
    val moodState by moodViewModel.uiState.collectAsStateWithLifecycle()
    val latestMood = moodState.entries.maxByOrNull { it.timestamp }

    val navigationItems = listOf(
        NavigationItem("chat_home", "Talk", Icons.Rounded.ChatBubbleOutline),
        NavigationItem("insights", "Insights", Icons.Rounded.Insights),
        NavigationItem("exercises", "Exercises", Icons.Rounded.FavoriteBorder),
        NavigationItem("me", "Me", Icons.Rounded.PersonOutline),
    )

    Scaffold(
        bottomBar = {
            // surfaceContainer gives Material3 a slightly elevated tonal tint on light theme,
            // making the nav bar visually distinct from the page background.
            // The old NeuroGenSurface (0xFFF3EFF8) was near-white and blended in.
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                tonalElevation = 4.dp,
            ) {
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentDestination = navBackStackEntry?.destination

                navigationItems.forEach { item ->
                    val isSelected = currentDestination?.hierarchy?.any { it.route == item.route } == true
                    NavigationBarItem(
                        selected = isSelected,
                        onClick = {
                            navController.navigate(item.route) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = item.label,
                                modifier = Modifier.size(22.dp),
                            )
                        },
                        label = { Text(text = item.label) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                            // Full opacity — onSurfaceVariant already has appropriate contrast.
                            // Previously 0.7f alpha made unselected icons/labels nearly invisible.
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        ),
                    )
                }
            }
        },
        modifier = modifier,
    ) { paddingValues ->
        NavHost(
            navController = navController,
            startDestination = "chat_home",
            modifier = Modifier.padding(paddingValues),
        ) {
            composable("chat_home") {
                SessionHomeScreen(
                    viewModel = chatViewModel,
                    userName = userName,
                    onStartChat = onStartChat,
                    onSessionSelected = onSessionSelected,
                    wearableHeartRate = wearableState.heartRateBpm.takeIf { wearableState.hasPermission },
                )
            }

            composable("insights") {
                MoodDashboardScreen(
                    viewModel = moodViewModel,
                    journalViewModel = journalViewModel,
                    onAddMoodClick = onAddMoodClick,
                    onAddJournalEntry = onAddJournalEntry,
                    onSelectJournalEntry = onSelectJournalEntry,
                )
            }

            composable("exercises") {
                ExerciseLibraryScreen(
                    currentMoodScore = latestMood?.score ?: moodScore,
                    currentEmotions = latestMood?.emotions.orEmpty(),
                    userConditions = userConditions,
                    onSaveRecord = onSaveExerciseRecord,
                    history = exerciseHistory,
                    onOpenRecord = onSelectJournalEntry,
                    onRetryHistory = onRetryExerciseHistory,
                )
            }

            composable("me") {
                ProfileScreen(
                    authViewModel = authViewModel,
                    wearableViewModel = wearableViewModel,
                    onNavigateToModelManagement = onNavigateToModelManagement,
                    onNavigateToSecurity = onNavigateToSecurity,
                    onNavigateToTrash = onNavigateToTrash,
                    onNavigateToAiSettings = onNavigateToAiSettings,
                    onNavigateToReminders = onNavigateToReminders,
                )
            }
        }
    }
}

private data class NavigationItem(
    val route: String,
    val label: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
)
