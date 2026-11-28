package com.vimalchaudhary07.neurogenai.ui.chat

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import android.content.pm.PackageManager
import android.Manifest
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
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
import com.vimalchaudhary07.neurogenai.interfaces.IChatViewModel
import com.vimalchaudhary07.neurogenai.model.ChatMessageRoleUi
import com.vimalchaudhary07.neurogenai.model.ChatMessageUi
import com.vimalchaudhary07.neurogenai.model.ChatUiState
import com.vimalchaudhary07.neurogenai.model.VoiceUiState
import com.vimalchaudhary07.neurogenai.ui.theme.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

@Composable
fun ActiveChatScreen(
    viewModel: IChatViewModel,
    onBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val voiceUiState by viewModel.voiceState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            viewModel.startVoiceInput()
        } else {
            Toast.makeText(context, "Microphone permission is required for voice input.", Toast.LENGTH_SHORT).show()
        }
    }
    var showCrisisResources by remember { mutableStateOf(false) }
    if (showCrisisResources) {
        com.vimalchaudhary07.neurogenai.ui.safety.CrisisResourcesDialog { showCrisisResources = false }
    }
    val listState = rememberLazyListState()
    var dismissedBreathingBreak by remember { mutableStateOf(false) }
    var showBreathingGuide by remember { mutableStateOf(false) }
    if (showBreathingGuide) com.vimalchaudhary07.neurogenai.ui.exercises.GentleBreathingDialog { showBreathingGuide = false; dismissedBreathingBreak = true }
    var speakingMessageId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(uiState.isSpeaking) {
        if (!uiState.isSpeaking) {
            speakingMessageId = null
        }
    }

    // Auto scroll to bottom when new messages arrive
    LaunchedEffect(uiState.messages.size, uiState.isGenerating, uiState.streamingText) {
        if (uiState.messages.isNotEmpty()) {
            listState.animateScrollToItem(uiState.messages.size - 1)
        }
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
                        imageVector = Icons.Rounded.ArrowBack,
                        contentDescription = "Go back",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "NeuroGen",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(MoodCalm)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Offline AI Secure Space",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f)
                        )
                    }
                }

                // Heart rate and Session Duration Timer
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (uiState.wearableData?.isConnected == true) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Favorite,
                                contentDescription = null,
                                tint = CrisisRed,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "${uiState.wearableData?.heartRateBpm ?: 72} BPM",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }

                    Text(
                        text = formatDuration(uiState.sessionDurationSeconds),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                // Call helplines explicitly from chat if needed
                IconButton(onClick = {
                    showCrisisResources = true
                }) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = "Crisis Helplines",
                        tint = MaterialTheme.colorScheme.secondary
                    )
                }
            }

            // Crisis Banner Overlay
            AnimatedVisibility(
                visible = uiState.crisisDetected,
                enter = slideInVertically() + fadeIn(),
                exit = slideOutVertically() + fadeOut()
            ) {
                CrisisWarningBanner()
            }

            // Soft Teal Breathing Break Banner
            AnimatedVisibility(
                visible = uiState.breathingBreakAvailable && !dismissedBreathingBreak,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    colors = CardDefaults.cardColors(containerColor = NeuroGenTealContainer),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, NeuroGenTeal.copy(alpha = 0.2f))
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "🌬️ You've been talking for 15 minutes. Take a breath?",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TextButton(onClick = {
                                showBreathingGuide = true
                            }) {
                                Text("Start", color = NeuroGenTeal, fontWeight = FontWeight.Bold)
                            }
                            IconButton(onClick = { dismissedBreathingBreak = true }) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Dismiss",
                                    tint = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f)
                                )
                            }
                        }
                    }
                }
            }

            uiState.errorMessage?.let { message ->
                Text(message, color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp))
            }

            // Chat Messages List
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(uiState.messages, key = { it.id }) { message ->
                    val isMessageSpeaking = uiState.isSpeaking && speakingMessageId == message.id
                    MessageBubble(
                        message = message,
                        onSaveQuote = { viewModel.saveMessageAsQuote(message.id) },
                        isSpeaking = isMessageSpeaking,
                        onSpeakClick = {
                            if (isMessageSpeaking) {
                                viewModel.stopSpeaking()
                                speakingMessageId = null
                            } else {
                                viewModel.speakMessage(message.id)
                                speakingMessageId = message.id
                            }
                        }
                    )
                }

                // Animated Streaming/Typing indicator
                if (uiState.isGenerating) {
                    item {
                        if (uiState.streamingText.isNotEmpty()) {
                            MessageBubble(
                                message = ChatMessageUi(
                                    id = "streaming",
                                    sessionId = uiState.sessionId,
                                    role = ChatMessageRoleUi.ASSISTANT,
                                    content = uiState.streamingText,
                                    createdAtEpochMillis = System.currentTimeMillis()
                                ),
                                onSaveQuote = {}
                            )
                        } else {
                            TypingIndicator()
                        }
                    }
                }
            }

            // Quick Expression Chips
            val quickChips = listOf("I feel overwhelmed", "Need a breathing break", "Help me reframe this", "Just want to vent")
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                quickChips.forEach { chipText ->
                    Card(
                        modifier = Modifier.clickable {
                            viewModel.updateInput(chipText)
                            viewModel.sendMessage()
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
                        )
                    ) {
                        Text(
                            text = chipText,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            // Chat Input Area
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = uiState.inputText,
                    onValueChange = { viewModel.updateInput(it) },
                    placeholder = { Text("Say something...") },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.15f),
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface
                    ),
                    maxLines = 4
                )

                Spacer(modifier = Modifier.width(10.dp))

                // Microphone voice record FAB or Send Button
                if (uiState.inputText.isBlank() && !uiState.isGenerating) {
                    FloatingActionButton(
                        onClick = {
                            val recordAudioPermission = Manifest.permission.RECORD_AUDIO
                            val hasPermission = ContextCompat.checkSelfPermission(
                                context,
                                recordAudioPermission
                            ) == PackageManager.PERMISSION_GRANTED
                            if (hasPermission) {
                                viewModel.startVoiceInput()
                            } else {
                                permissionLauncher.launch(recordAudioPermission)
                            }
                        },
                        shape = CircleShape,
                        containerColor = MaterialTheme.colorScheme.secondary,
                        contentColor = Color.White,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Mic,
                            contentDescription = "Voice Input",
                            modifier = Modifier.size(20.dp)
                        )
                    }
                } else if (uiState.isGenerating) {
                    FloatingActionButton(
                        onClick = { viewModel.stopGeneration() },
                        shape = CircleShape,
                        containerColor = CrisisRed,
                        contentColor = Color.White,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Stop,
                            contentDescription = "Stop Generation",
                            modifier = Modifier.size(20.dp)
                        )
                    }
                } else {
                    FloatingActionButton(
                        onClick = { viewModel.sendMessage() },
                        shape = CircleShape,
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = Color.White,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Send,
                            contentDescription = "Send Message",
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        // Voice Waveform overlay showing animated waveforms and transcripts
        if (uiState.isVoiceListening || voiceUiState.isListening) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.85f)),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(32.dp)
                ) {
                    Text(
                        text = "Listening...",
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    
                    Spacer(modifier = Modifier.height(32.dp))
                    
                    // Waveform Animation Row
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.height(80.dp)
                    ) {
                        val infiniteTransition = rememberInfiniteTransition(label = "waveform")
                        val amplitudes = listOf(0.3f, 0.7f, 0.5f, 0.9f, 0.6f, 0.8f, 0.4f)
                        amplitudes.forEachIndexed { idx, baseAmp ->
                            val scale by infiniteTransition.animateFloat(
                                initialValue = 0.2f,
                                targetValue = baseAmp,
                                animationSpec = infiniteRepeatable(
                                    animation = tween(400 + idx * 50, easing = EaseInOutSine),
                                    repeatMode = RepeatMode.Reverse
                                ),
                                label = "wave_$idx"
                            )
                            Box(
                                modifier = Modifier
                                    .width(6.dp)
                                    .fillMaxHeight(scale)
                                    .clip(CircleShape)
                                    .background(NeuroGenTeal)
                            )
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(32.dp))
                    
                    // Partial Transcript text
                    Text(
                        text = voiceUiState.partialTranscript.ifBlank { "Speak to NeuroGen..." },
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color.White.copy(alpha = 0.8f),
                        textAlign = TextAlign.Center,
                        lineHeight = 22.sp
                    )
                    
                    Spacer(modifier = Modifier.height(48.dp))
                    
                    // Tap to stop button
                    Button(
                        onClick = { viewModel.stopVoiceInput() },
                        colors = ButtonDefaults.buttonColors(containerColor = CrisisRed),
                        shape = CircleShape
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MicOff,
                            contentDescription = "Stop listening",
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Tap to Stop", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun CrisisWarningBanner() {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        colors = CardDefaults.cardColors(containerColor = CrisisRed),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = Icons.Rounded.Warning,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(24.dp)
            )
            
            Spacer(modifier = Modifier.width(12.dp))
            
            Column {
                Text(
                    text = "You are not alone",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "If you're feeling overwhelmed, please know help is always here. We've prepared offline helpline numbers for you. Tap the info button above to access them.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.9f),
                    lineHeight = 18.sp
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MessageBubble(
    message: ChatMessageUi,
    onSaveQuote: (String) -> Unit,
    isSpeaking: Boolean = false,
    onSpeakClick: () -> Unit = {}
) {
    val context = LocalContext.current
    val isUser = message.role == ChatMessageRoleUi.USER
    var showOptions by remember { mutableStateOf(false) }
    
    val bubbleColor = if (isUser) {
        Color.White
    } else {
        if (androidx.compose.foundation.isSystemInDarkTheme()) {
            MaterialTheme.colorScheme.surface
        } else {
            NeuroGenPurpleContainer
        }
    }

    val bubbleShape = if (isUser) {
        RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 16.dp, bottomEnd = 2.dp)
    } else {
        RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 2.dp, bottomEnd = 16.dp)
    }

    val alignment = if (isUser) Alignment.CenterEnd else Alignment.CenterStart
    val horizontalPadding = if (isUser) PaddingValues(start = 48.dp) else PaddingValues(end = 48.dp)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontalPadding),
        contentAlignment = alignment
    ) {
        Card(
            modifier = Modifier
                .combinedClickable(
                    onLongClick = { showOptions = true },
                    onClick = {}
                ),
            shape = bubbleShape,
            colors = CardDefaults.cardColors(containerColor = bubbleColor),
            border = if (isUser) BorderStroke(1.dp, MaterialTheme.colorScheme.onBackground.copy(alpha = 0.08f)) else null,
            elevation = CardDefaults.cardElevation(if (isUser) 1.dp else 0.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = message.content,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    lineHeight = 22.sp
                )
                if (!isUser && message.id != "streaming") {
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onSpeakClick,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = if (isSpeaking) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                                contentDescription = if (isSpeaking) "Stop reading" else "Read message aloud",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        // Long press dialog options
        if (showOptions) {
            AlertDialog(
                onDismissRequest = { showOptions = false },
                title = { Text("Message Actions") },
                text = { Text("Choose an action for this message bubble.") },
                confirmButton = {
                    TextButton(onClick = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        val clip = ClipData.newPlainText("Copied Quote", message.content)
                        clipboard.setPrimaryClip(clip)
                        Toast.makeText(context, "Copied to clipboard", Toast.LENGTH_SHORT).show()
                        showOptions = false
                    }) {
                        Text("Copy Text")
                    }
                },
                dismissButton = {
                    TextButton(onClick = {
                        onSaveQuote(message.id)
                        Toast.makeText(context, "Saved as key quote", Toast.LENGTH_SHORT).show()
                        showOptions = false
                    }) {
                        Text("Save Quote")
                    }
                }
            )
        }
    }
}

@Composable
fun TypingIndicator() {
    val transition = rememberInfiniteTransition(label = "typing")
    val dotCount = 3
    val animValues = List(dotCount) { index ->
        transition.animateFloat(
            initialValue = 0.2f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(600, easing = EaseInOutSine, delayMillis = index * 150),
                repeatMode = RepeatMode.Reverse
            ),
            label = "dot_$index"
        )
    }

    Row(
        modifier = Modifier
            .padding(12.dp)
            .background(
                if (androidx.compose.foundation.isSystemInDarkTheme()) MaterialTheme.colorScheme.surface 
                else NeuroGenPurpleContainer, 
                RoundedCornerShape(12.dp)
            )
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(dotCount) { index ->
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(
                        MaterialTheme.colorScheme.primary.copy(alpha = animValues[index].value)
                    )
            )
        }
    }
}

private fun formatDuration(seconds: Int): String {
    val h = seconds / 3600
    val m = (seconds % 3600) / 60
    val s = seconds % 60
    return if (h > 0) {
        String.format("%02d:%02d:%02d", h, m, s)
    } else {
        String.format("%02d:%02d", m, s)
    }
}

// Mock interface viewmodel for Preview compiler stability
private class MockActiveChatViewModel : IChatViewModel {
    private val _uiState = MutableStateFlow(ChatUiState(
        messages = listOf(
            ChatMessageUi("1", "session", ChatMessageRoleUi.ASSISTANT, "Hello! I am NeuroGen, your offline AI companion. How can I help you today?", System.currentTimeMillis() - 1000 * 60),
            ChatMessageUi("2", "session", ChatMessageRoleUi.USER, "I've been feeling extremely stressed about work lately.", System.currentTimeMillis())
        ),
        isGenerating = true,
        crisisDetected = false,
        sessionDurationSeconds = 754,
        wearableData = com.vimalchaudhary07.neurogenai.model.WearableUiData(isConnected = true, heartRateBpm = 82),
        breathingBreakAvailable = true
    ))
    override val uiState: StateFlow<ChatUiState> = _uiState
    override val voiceState: StateFlow<VoiceUiState> = MutableStateFlow(VoiceUiState(isListening = false, partialTranscript = ""))
    override fun startNewSession() {}
    override fun selectSession(sessionId: String) {}
    override fun updateInput(text: String) {}
    override fun sendMessage() {}
    override fun stopGeneration() {}
}

@Preview(showBackground = true)
@Composable
fun ActiveChatScreenPreviewLight() {
    NeuroGenTheme(darkTheme = false) {
        ActiveChatScreen(
            viewModel = MockActiveChatViewModel(),
            onBack = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
fun ActiveChatScreenPreviewDark() {
    NeuroGenTheme(darkTheme = true) {
        ActiveChatScreen(
            viewModel = MockActiveChatViewModel(),
            onBack = {}
        )
    }
}
