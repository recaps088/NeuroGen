package com.vimalchaudhary07.neurogenai.ui.chat

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vimalchaudhary07.neurogenai.interfaces.IChatViewModel
import com.vimalchaudhary07.neurogenai.model.ChatUiState
import com.vimalchaudhary07.neurogenai.ui.theme.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

@Composable
fun SessionSummaryScreen(
    viewModel: IChatViewModel,
    sessionId: String,
    onSaveSession: () -> Unit,
    onViewTranscript: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    
    val savedQuotes = remember(uiState.messages) {
        uiState.messages.filter { it.isSavedQuote }
    }
    
    val durationMinutes = remember(uiState.sessionDurationSeconds) {
        val mins = uiState.sessionDurationSeconds / 60
        mins
    }

    var showTranscriptDialog by remember { mutableStateOf(false) }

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
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp)
                .safeDrawingPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp),
            contentPadding = PaddingValues(bottom = 32.dp)
        ) {
            item {
                Spacer(modifier = Modifier.height(16.dp))
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = NeuroGenTeal,
                    modifier = Modifier.size(64.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = if (uiState.isFinalizingSession) "Saving session…" else if (uiState.sessionSaveError != null) "Session not finalized" else "Session recap",
                    style = MaterialTheme.typography.displayMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = if (durationMinutes == 0) "Less than a minute in this visit." else "You talked for $durationMinutes minutes in this visit.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = NeutralGray,
                    textAlign = TextAlign.Center
                )
            }

            // Summary Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = NeuroGenPurpleContainer.copy(alpha = 0.4f)
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text(
                            text = if (uiState.sessionSummary.startsWith("AI-generated reflection")) "Local AI reflection" else "Conversation recap (rule-based)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = uiState.sessionSaveError ?: uiState.sessionSummary.ifBlank {
                                if (uiState.isFinalizingSession) "Saving your conversation…" else "No recap is available."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            lineHeight = 22.sp
                        )
                    }
                }
            }

            item {
                OutlinedButton(
                    onClick = { viewModel.generateSessionReflection(sessionId) },
                    enabled = !uiState.isFinalizingSession && !uiState.isGeneratingReflection && uiState.sessionSaveError == null,
                    modifier = Modifier.fillMaxWidth()
                ) { Text(if (uiState.isGeneratingReflection) "Generating on device…" else "Generate local AI reflection") }
                Text("Optional. Uses recent user messages on this device and saves the result with your conversation.", style = MaterialTheme.typography.bodySmall)
                uiState.reflectionError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }

            // Key Quotes / Moments Section
            if (savedQuotes.isNotEmpty()) {
                item {
                    Text(
                        text = "Key Moments Saved",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Start
                    )
                }
                
                items(savedQuotes) { quote ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.onBackground.copy(alpha = 0.08f))
                    ) {
                        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.Top) {
                            Icon(
                                imageVector = Icons.Rounded.FormatQuote,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = quote.content,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                                fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                                lineHeight = 20.sp
                            )
                        }
                    }
                }
            }

            // CTAs
            item {
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = {
                        if (uiState.sessionSaveError != null) viewModel.endSession() else onSaveSession()
                    },
                    enabled = !uiState.isFinalizingSession && !uiState.isGeneratingReflection,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp)
                ) {
                    Text(if (uiState.sessionSaveError != null) "Retry saving" else "Done", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }

                Spacer(modifier = Modifier.height(6.dp))

                TextButton(onClick = { showTranscriptDialog = true }) {
                    Text("View Full Transcript", color = NeutralGray)
                }
            }
        }

        if (showTranscriptDialog) {
            AlertDialog(
                onDismissRequest = { showTranscriptDialog = false },
                title = {
                    Text(
                        text = "Full Session Transcript",
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                },
                text = {
                    Box(modifier = Modifier.fillMaxWidth().heightIn(max = 400.dp)) {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(uiState.messages) { msg ->
                                val isAssistant = msg.role == com.vimalchaudhary07.neurogenai.model.ChatMessageRoleUi.ASSISTANT
                                val roleLabel = if (isAssistant) "NeuroGen" else "You"
                                val bubbleColor = if (isAssistant) {
                                    if (androidx.compose.foundation.isSystemInDarkTheme()) {
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                    } else {
                                        NeuroGenPurpleContainer.copy(alpha = 0.4f)
                                    }
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f)
                                }
                                
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = CardDefaults.cardColors(containerColor = bubbleColor)
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text(
                                            text = roleLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isAssistant) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = msg.content,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onBackground
                                        )
                                    }
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showTranscriptDialog = false }) {
                        Text("Close")
                    }
                }
            )
        }
    }
}

// Mock viewmodel for Previews
private class MockChatViewModelSummary : IChatViewModel {
    private val _uiState = MutableStateFlow(ChatUiState(
        messages = listOf(
            com.vimalchaudhary07.neurogenai.model.ChatMessageUi("1", "session", com.vimalchaudhary07.neurogenai.model.ChatMessageRoleUi.USER, "I've been feeling extremely stressed about work lately.", System.currentTimeMillis(), isSavedQuote = true)
        ),
        sessionDurationSeconds = 1440
    ))
    override val uiState: StateFlow<ChatUiState> = _uiState
    override fun startNewSession() {}
    override fun selectSession(sessionId: String) {}
    override fun updateInput(text: String) {}
    override fun sendMessage() {}
    override fun stopGeneration() {}
}

@Preview(showBackground = true)
@Composable
fun SessionSummaryScreenPreviewLight() {
    NeuroGenTheme(darkTheme = false) {
        SessionSummaryScreen(
            viewModel = MockChatViewModelSummary(),
            sessionId = "session_id",
            onSaveSession = {},
            onViewTranscript = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
fun SessionSummaryScreenPreviewDark() {
    NeuroGenTheme(darkTheme = true) {
        SessionSummaryScreen(
            viewModel = MockChatViewModelSummary(),
            sessionId = "session_id",
            onSaveSession = {},
            onViewTranscript = {}
        )
    }
}
