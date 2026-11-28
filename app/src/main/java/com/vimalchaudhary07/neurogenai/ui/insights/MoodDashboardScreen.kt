package com.vimalchaudhary07.neurogenai.ui.insights

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vimalchaudhary07.neurogenai.interfaces.IJournalViewModel
import com.vimalchaudhary07.neurogenai.interfaces.IMoodViewModel
import com.vimalchaudhary07.neurogenai.model.JournalEntryUi
import com.vimalchaudhary07.neurogenai.model.JournalUiState
import com.vimalchaudhary07.neurogenai.model.MoodUiState
import com.vimalchaudhary07.neurogenai.ui.theme.*
import com.vimalchaudhary07.neurogenai.ui.util.MockJournalViewModel
import com.vimalchaudhary07.neurogenai.ui.util.MockMoodViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun MoodDashboardScreen(
    viewModel: IMoodViewModel,
    journalViewModel: IJournalViewModel,
    onAddMoodClick: () -> Unit,
    onAddJournalEntry: () -> Unit,
    onSelectJournalEntry: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val journalState by journalViewModel.uiState.collectAsStateWithLifecycle()
    var selectedSubTab by remember { mutableStateOf(0) } // 0 = Mood Trends, 1 = Daily Journal

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.surface
                    )
                )
            )
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp)
                .safeDrawingPadding(),
            verticalArrangement = Arrangement.spacedBy(20.dp),
            contentPadding = PaddingValues(bottom = 100.dp) // padding for FAB
        ) {
            item {
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Your Mood Story",
                    style = MaterialTheme.typography.displayMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Reflecting on your offline emotional patterns.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = NeutralGray
                )
            }

            // Secondary sliding sub-tabs
            item {
                TabRow(
                    selectedTabIndex = selectedSubTab,
                    containerColor = Color.Transparent,
                    contentColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Tab(
                        selected = selectedSubTab == 0,
                        onClick = { selectedSubTab = 0 },
                        text = { Text("Mood Trends", fontWeight = FontWeight.Bold, fontSize = 15.sp) }
                    )
                    Tab(
                        selected = selectedSubTab == 1,
                        onClick = { selectedSubTab = 1 },
                        text = { Text("Daily Journal", fontWeight = FontWeight.Bold, fontSize = 15.sp) }
                    )
                }
            }

            if (selectedSubTab == 0) {
                // Tab 0: Mood Trends
                // Streak Card
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary),
                        elevation = CardDefaults.cardElevation(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(20.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.25f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.LocalFireDepartment,
                                    contentDescription = "Streak",
                                    tint = GoldBadge,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(16.dp))
                            Column {
                                Text(
                                    text = "${uiState.moodStreak} Days in a Row",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Text(
                                    text = "You're building an incredible reflection habit!",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.8f)
                                )
                            }
                        }
                    }
                }

                // Weekly Mood Bar Chart
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.onBackground.copy(alpha = 0.08f))
                    ) {
                        Column(modifier = Modifier.padding(20.dp)) {
                            Text(
                                text = "Weekly Trends",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Spacer(modifier = Modifier.height(24.dp))

                            // Custom Weekly Bar Chart
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(160.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Bottom
                            ) {
                                val weekDays = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
                                val weeklyScores = uiState.weeklyScores
                                repeat(7) { idx ->
                                    val score = weeklyScores.getOrNull(idx) ?: 0f
                                    val targetHeight = (score / 10f).coerceIn(0f, 1f)
                                    val animatedHeight by animateFloatAsState(
                                        targetValue = targetHeight,
                                        animationSpec = tween(1000),
                                        label = "bar_height"
                                    )
                                    
                                    val barColor = getMoodColorForScore(score.toInt())

                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            text = score.toInt().toString(),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = barColor
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Box(
                                            modifier = Modifier
                                                .width(18.dp)
                                                .fillMaxHeight(animatedHeight)
                                                .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                                                .background(
                                                    Brush.verticalGradient(
                                                        colors = listOf(barColor, barColor.copy(alpha = 0.3f))
                                                    )
                                                )
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            text = weekDays[idx],
                                            style = MaterialTheme.typography.labelSmall,
                                            color = NeutralGray
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Monthly Heatmap Card
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.onBackground.copy(alpha = 0.08f))
                    ) {
                        Column(modifier = Modifier.padding(20.dp)) {
                            Text(
                                text = "Monthly Consistency",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Spacer(modifier = Modifier.height(18.dp))

                            // Grid containing 5 weeks x 7 days heatmap cells
                            Column(
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                repeat(6) { weekIndex ->
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        repeat(7) { dayIndex ->
                                            val idx = weekIndex * 7 + dayIndex
                                            val score = uiState.monthlyHeatmap.getOrNull(idx) ?: 0
                                            val cellColor = if (score == 0) {
                                                if (androidx.compose.foundation.isSystemInDarkTheme()) {
                                                    Color(0xFF2C2C35)
                                                } else {
                                                    Color(0xFFE5E5EA)
                                                }
                                            } else {
                                                getMoodColorForScore(score).copy(alpha = 0.15f + (score / 10f) * 0.85f)
                                            }

                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .aspectRatio(1f)
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(cellColor)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // AI Insights Card
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = NeuroGenPurpleContainer.copy(alpha = 0.4f)),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))
                    ) {
                        Column(modifier = Modifier.padding(20.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Weekly mood insight (rule-based)",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = uiState.weeklyInsight.ifBlank { "No entries recorded yet. Log your mood to see a summary of your recorded scores." },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                                lineHeight = 22.sp
                            )
                            Spacer(Modifier.height(12.dp))
                            OutlinedButton(onClick = viewModel::generateWeeklyReflection,
                                enabled = uiState.weeklyEntries.isNotEmpty() && !uiState.isGeneratingReflection,
                                modifier = Modifier.fillMaxWidth()) {
                                Text(if (uiState.isGeneratingReflection) "Generating on device…" else "Generate local AI mood reflection")
                            }
                            Text("Uses only this week's recorded scores and emotion labels, not private notes. The reflection is not saved.", style = MaterialTheme.typography.bodySmall)
                            uiState.weeklyReflection?.let { Text(it, modifier = Modifier.padding(top = 8.dp)) }
                            uiState.reflectionError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                        }
                    }
                }
            } else {
                // Tab 1: Daily Journal List
                item {
                    // Offline search bar
                    OutlinedTextField(
                        value = journalState.searchQuery,
                        onValueChange = { journalViewModel.searchEntries(it) },
                        placeholder = { Text("Search your thoughts...") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.1f),
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface
                        ),
                        trailingIcon = {
                            if (journalState.searchQuery.isNotEmpty()) {
                                IconButton(onClick = { journalViewModel.clearSearch() }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Clear search"
                                    )
                                }
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = "Search icon"
                                )
                            }
                        },
                        singleLine = true
                    )
                }

                if (journalState.filteredEntries.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (journalState.searchQuery.isEmpty()) {
                                    "Your thoughts are a safe space.\nTap the '+' button to write your first journal entry."
                                } else {
                                    "No entries matched your search.\nTry another keyword."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = NeutralGray,
                                textAlign = TextAlign.Center,
                                lineHeight = 20.sp
                            )
                        }
                    }
                } else {
                    items(journalState.filteredEntries, key = { it.id }) { entry ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectJournalEntry(entry.id) },
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.onBackground.copy(alpha = 0.08f)),
                            elevation = CardDefaults.cardElevation(1.dp)
                        ) {
                            Column(modifier = Modifier.padding(18.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val dateStr = remember(entry.timestamp) {
                                        val sdf = SimpleDateFormat("MMM dd, yyyy • hh:mm a", Locale.getDefault())
                                        sdf.format(Date(entry.timestamp))
                                    }
                                    Text(
                                        text = dateStr,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = NeutralGray,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    if (entry.moodScore != null) {
                                        val moodColor = getMoodColorForScore(entry.moodScore)
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(moodColor.copy(alpha = 0.15f))
                                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                        ) {
                                            Text(
                                                text = "Mood: ${entry.moodScore}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = moodColor,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = entry.content,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis,
                                    lineHeight = 20.sp
                                )
                                if (!entry.aiInsight.isNullOrBlank()) {
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(NeuroGenPurpleContainer.copy(alpha = 0.25f))
                                            .padding(10.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Rounded.AutoAwesome,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = entry.aiInsight,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.primary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Floating Action Button
        FloatingActionButton(
            onClick = {
                if (selectedSubTab == 0) onAddMoodClick() else onAddJournalEntry()
            },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(bottom = 24.dp, end = 24.dp),
            shape = CircleShape,
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = Color.White
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = if (selectedSubTab == 0) "Log Mood" else "Add Journal",
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (selectedSubTab == 0) "Add Mood" else "New Entry",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

private fun getMoodColorForScore(score: Int): Color {
    return when (score) {
        in 1..3 -> MoodSad
        in 4..5 -> MoodAnxious
        in 6..7 -> MoodCalm
        else -> MoodHappy
    }
}

@Preview(showBackground = true)
@Composable
fun MoodDashboardScreenPreviewLight() {
    NeuroGenTheme(darkTheme = false) {
        MoodDashboardScreen(
            viewModel = MockMoodViewModel(),
            journalViewModel = MockJournalViewModel(),
            onAddMoodClick = {},
            onAddJournalEntry = {},
            onSelectJournalEntry = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
fun MoodDashboardScreenPreviewDark() {
    NeuroGenTheme(darkTheme = true) {
        MoodDashboardScreen(
            viewModel = MockMoodViewModel(),
            journalViewModel = MockJournalViewModel(),
            onAddMoodClick = {},
            onAddJournalEntry = {},
            onSelectJournalEntry = {}
        )
    }
}
