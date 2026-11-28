package com.vimalchaudhary07.neurogenai.ui.insights

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vimalchaudhary07.neurogenai.ui.theme.*
import com.vimalchaudhary07.neurogenai.interfaces.IMoodViewModel
import com.vimalchaudhary07.neurogenai.ui.util.MockMoodViewModel

@Composable
fun MoodEntryScreen(
    viewModel: IMoodViewModel,
    onBack: () -> Unit,
    onMoodLogged: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(uiState.savedMoodId) {
        if (uiState.savedMoodId != null) {
            Toast.makeText(context, "Mood saved.", Toast.LENGTH_SHORT).show()
            onMoodLogged()
        }
    }
    var moodScore by remember { mutableStateOf(7f) }
    val selectedEmotions = remember { mutableStateListOf<String>() }
    var noteText by remember { mutableStateOf("") }

    val emotions = listOf(
        Pair("😊", "Happy"),
        Pair("😔", "Sad"),
        Pair("😤", "Angry"),
        Pair("😰", "Anxious"),
        Pair("😌", "Calm"),
        Pair("🥺", "Lonely"),
        Pair("😩", "Stressed"),
        Pair("🥳", "Excited")
    )

    val sliderColor = when (moodScore.toInt()) {
        in 1..3 -> CrisisRed
        in 4..5 -> MoodAnxious
        in 6..7 -> MoodCalm
        else -> MoodHappy
    }

    val emojiEndpoint = when (moodScore.toInt()) {
        in 1..3 -> "😭"
        in 4..5 -> "😰"
        in 6..7 -> "😌"
        else -> "😄"
    }

    Box(
        modifier = Modifier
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
        ) {
            // Header Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Go back",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Reflect Today",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                Spacer(modifier = Modifier.height(8.dp))

                // Title
                Text(
                    text = "How are you feeling?",
                    style = MaterialTheme.typography.headlineLarge,
                    fontFamily = MaterialTheme.typography.headlineLarge.fontFamily,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center
                )

                // Emoji and Value Card
                Card(
                    modifier = Modifier
                        .size(120.dp),
                    shape = RoundedCornerShape(32.dp),
                    colors = CardDefaults.cardColors(containerColor = sliderColor.copy(alpha = 0.12f)),
                    border = BorderStroke(1.dp, sliderColor.copy(alpha = 0.2f))
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(text = emojiEndpoint, fontSize = 48.sp)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = moodScore.toInt().toString(),
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = sliderColor
                        )
                    }
                }

                // Slider Card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.onBackground.copy(alpha = 0.08f))
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = "Score Emotional Wellness",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f)
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        
                        Slider(
                            value = moodScore,
                            onValueChange = { moodScore = it },
                            valueRange = 1f..10f,
                            steps = 8,
                            colors = SliderDefaults.colors(
                                thumbColor = sliderColor,
                                activeTrackColor = sliderColor,
                                inactiveTrackColor = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.1f),
                                activeTickColor = Color.Transparent,
                                inactiveTickColor = Color.Transparent
                            )
                        )
                        
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(text = "Struggling 😭", style = MaterialTheme.typography.labelSmall, color = NeutralGray)
                            Text(text = "Thriving 😄", style = MaterialTheme.typography.labelSmall, color = NeutralGray)
                        }
                    }
                }

                // Emotion Grid Card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.onBackground.copy(alpha = 0.08f))
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = "Choose specific emotions",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f)
                        )
                        Spacer(modifier = Modifier.height(16.dp))

                        // Render emotion buttons in rows of 2 (8 items total)
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            val rows = emotions.chunked(2)
                            rows.forEach { rowEmotions ->
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    rowEmotions.forEach { (emoji, label) ->
                                        val isSelected = selectedEmotions.contains(label)
                                        val chipBorderColor = if (isSelected) sliderColor else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.1f)
                                        val chipBgColor = if (isSelected) sliderColor.copy(alpha = 0.1f) else Color.Transparent

                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(14.dp))
                                                .clickable {
                                                    if (isSelected) selectedEmotions.remove(label)
                                                    else selectedEmotions.add(label)
                                                }
                                                .background(chipBgColor)
                                                .border(BorderStroke(1.dp, chipBorderColor), RoundedCornerShape(14.dp))
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(text = emoji, fontSize = 16.sp)
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(
                                                    text = label,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                                    color = if (isSelected) sliderColor else MaterialTheme.colorScheme.onBackground
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Optional Notes Note Card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.onBackground.copy(alpha = 0.08f))
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = "Add details",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        
                        OutlinedTextField(
                            value = noteText,
                            onValueChange = { noteText = it },
                            placeholder = { Text("What's on your mind? (optional)") },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = sliderColor,
                                unfocusedBorderColor = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.1f),
                                focusedContainerColor = Color.Transparent,
                                unfocusedContainerColor = Color.Transparent
                            ),
                            maxLines = 5
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Log Button
                Button(
                    onClick = {
                        viewModel.logMood(moodScore.toInt(), selectedEmotions.toList(), noteText)
                    },
                    enabled = !uiState.isSaving,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(24.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = sliderColor)
                ) {
                    Text(if (uiState.isSaving) "Saving…" else "Log Mood", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
                uiState.errorMessage?.let { Text(it, color = MaterialTheme.colorScheme.error) }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun MoodEntryScreenPreviewLight() {
    NeuroGenTheme(darkTheme = false) {
        MoodEntryScreen(
            viewModel = MockMoodViewModel(),
            onBack = {},
            onMoodLogged = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
fun MoodEntryScreenPreviewDark() {
    NeuroGenTheme(darkTheme = true) {
        MoodEntryScreen(
            viewModel = MockMoodViewModel(),
            onBack = {},
            onMoodLogged = {}
        )
    }
}
