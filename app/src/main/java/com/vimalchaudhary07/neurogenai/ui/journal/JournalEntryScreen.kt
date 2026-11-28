package com.vimalchaudhary07.neurogenai.ui.journal

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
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
import com.vimalchaudhary07.neurogenai.interfaces.IJournalViewModel
import com.vimalchaudhary07.neurogenai.ui.theme.*
import com.vimalchaudhary07.neurogenai.ui.util.MockJournalViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JournalEntryScreen(
    viewModel: IJournalViewModel,
    chatViewModel: IChatViewModel,
    entryId: String,
    onBack: () -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val voiceState by chatViewModel.voiceState.collectAsStateWithLifecycle()
    
    val isNew = entryId == "new"
    
    // Load entry if viewing an existing one
    LaunchedEffect(entryId) {
        if (isNew) {
            viewModel.updateDraftContent("")
        } else {
            viewModel.selectEntry(entryId)
        }
    }

    var moodScore by remember { mutableStateOf(7f) }
    var useMoodScore by remember { mutableStateOf(false) }

    val permissionLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) chatViewModel.startVoiceInput()
        else Toast.makeText(context, "Microphone permission is required.", Toast.LENGTH_SHORT).show()
    }
    // Commit only the final transcript; partial updates are not separate journal text.
    LaunchedEffect(voiceState.isFinal, voiceState.partialTranscript) {
        if (isNew && voiceState.isFinal && voiceState.partialTranscript.isNotBlank()) {
            val current = uiState.draftContent
            viewModel.updateDraftContent(listOf(current, voiceState.partialTranscript)
                .filter { it.isNotBlank() }.joinToString(" "))
        }
    }
    LaunchedEffect(uiState.savedEntryId) {
        if (isNew && uiState.savedEntryId != null) {
            Toast.makeText(context, "Journal entry saved offline.", Toast.LENGTH_SHORT).show()
            onSave()
        }
    }
    LaunchedEffect(uiState.deletedEntryId) {
        if (uiState.deletedEntryId == entryId) onBack()
    }
    LaunchedEffect(uiState.errorMessage, voiceState.errorMessage) {
        (uiState.errorMessage ?: voiceState.errorMessage)?.let {
            Toast.makeText(context, it, Toast.LENGTH_LONG).show()
        }
    }
    var confirmDelete by remember { mutableStateOf(false) }
    var showEdit by remember { mutableStateOf(false) }
    var editText by remember { mutableStateOf("") }
    var editMood by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(uiState.editRevision) {
        if (uiState.editRevision > 0 && showEdit) {
            showEdit = false
            editText = ""
            Toast.makeText(context, "Journal changes saved.", Toast.LENGTH_SHORT).show()
        }
    }
    if (showEdit) {
        AlertDialog(
            onDismissRequest = { if (!uiState.isSaving) { showEdit = false; editText = "" } },
            title = { Text("Edit journal entry") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(value = editText, onValueChange = { editText = it }, label = { Text("Journal text") },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 120.dp), enabled = !uiState.isSaving)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Attach mood score", Modifier.weight(1f))
                        Switch(checked = editMood != null, enabled = !uiState.isSaving,
                            onCheckedChange = { editMood = if (it) 5 else null })
                    }
                    editMood?.let { score ->
                        Text("Mood: $score / 10")
                        Slider(value = score.toFloat(), onValueChange = { editMood = it.toInt() }, valueRange = 1f..10f,
                            steps = 8, enabled = !uiState.isSaving)
                    }
                    Text("Saving changes replaces any previous AI reflection with a rule-based insight.", style = MaterialTheme.typography.bodySmall)
                    uiState.errorMessage?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                }
            },
            confirmButton = { TextButton(enabled = !uiState.isSaving && editText.isNotBlank(),
                onClick = { viewModel.editEntry(entryId, editText, editMood) }) {
                Text(if (uiState.isSaving) "Saving…" else "Save changes")
            } },
            dismissButton = { TextButton(enabled = !uiState.isSaving, onClick = { showEdit = false; editText = "" }) { Text("Cancel") } }
        )
    }
    if (confirmDelete) {
        AlertDialog(onDismissRequest = { confirmDelete = false },
            title = { Text("Delete this journal entry?") },
            text = { Text("This cannot be undone.") },
            confirmButton = { TextButton(onClick = {
                confirmDelete = false
                viewModel.deleteEntry(entryId)
            }) { Text("Delete") } },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } })
    }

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

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (isNew) "New Journal Entry" else "Journal Details",
                        fontWeight = FontWeight.Bold,
                        fontFamily = MaterialTheme.typography.titleMedium.fontFamily
                    )
                },
                navigationIcon = {
                    IconButton(onClick = {
                        if (voiceState.isListening) chatViewModel.stopVoiceInput()
                        onBack()
                    }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                actions = {
                    if (isNew) {
                        IconButton(
                            onClick = {
                                if (uiState.draftContent.isBlank()) {
                                    Toast.makeText(context, "Journal entry cannot be empty.", Toast.LENGTH_SHORT).show()
                                    return@IconButton
                                }
                                viewModel.saveEntry(
                                    content = uiState.draftContent,
                                    moodScore = if (useMoodScore) moodScore.toInt() else null
                                )
                            },
                            enabled = uiState.draftContent.isNotBlank() && !uiState.isSaving && !voiceState.isListening
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Save",
                                tint = if (uiState.draftContent.isNotBlank()) MaterialTheme.colorScheme.primary else NeutralGray
                            )
                        }
                    } else {
                        IconButton(enabled = !uiState.isSaving && !uiState.isGeneratingReflection && uiState.selectedEntry != null, onClick = {
                            uiState.selectedEntry?.let { editText = it.content; editMood = it.moodScore; showEdit = true }
                        }) { Icon(Icons.Rounded.Edit, contentDescription = "Edit journal") }
                        IconButton(onClick = { confirmDelete = true }, enabled = !uiState.isSaving && !uiState.isGeneratingReflection) {
                            Icon(
                                imageVector = Icons.Rounded.Delete,
                                contentDescription = "Delete",
                                tint = CrisisRed
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        },
        modifier = modifier.fillMaxSize()
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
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
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                if (isNew) {
                    // Title info
                    Text(
                        text = "Write freely. All thoughts remain secure, local, and encrypted.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = NeutralGray
                    )

                    // Draft Input Card
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.onBackground.copy(alpha = 0.08f))
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            OutlinedTextField(
                                value = uiState.draftContent,
                                onValueChange = { viewModel.updateDraftContent(it) },
                                placeholder = { Text("What is on your mind today? Write or tap the mic to speak...") },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 200.dp),
                                shape = RoundedCornerShape(16.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                                    unfocusedBorderColor = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.1f),
                                    focusedContainerColor = Color.Transparent,
                                    unfocusedContainerColor = Color.Transparent
                                )
                            )
                            
                            Spacer(modifier = Modifier.height(12.dp))
                            
                            // Voice Dictation Controls
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (voiceState.isListening) {
                                    Text(
                                        text = "Listening offline...",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = CrisisRed,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(end = 8.dp)
                                    )
                                    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
                                    val scale by infiniteTransition.animateFloat(
                                        initialValue = 0.8f,
                                        targetValue = 1.3f,
                                        animationSpec = infiniteRepeatable(
                                            animation = tween(600, easing = LinearEasing),
                                            repeatMode = RepeatMode.Reverse
                                        ),
                                        label = "mic_scale"
                                    )
                                    FloatingActionButton(
                                        onClick = { chatViewModel.stopVoiceInput() },
                                        shape = CircleShape,
                                        containerColor = CrisisRed,
                                        contentColor = Color.White,
                                        modifier = Modifier
                                            .size(44.dp)
                                            .align(Alignment.CenterVertically)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.MicOff,
                                            contentDescription = "Stop voice input",
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                } else {
                                    FloatingActionButton(
                                        onClick = {
                                            if (androidx.core.content.ContextCompat.checkSelfPermission(context,
                                                android.Manifest.permission.RECORD_AUDIO) == android.content.pm.PackageManager.PERMISSION_GRANTED) {
                                                chatViewModel.startVoiceInput()
                                            } else permissionLauncher.launch(android.Manifest.permission.RECORD_AUDIO)
                                        },
                                        shape = CircleShape,
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = Color.White,
                                        modifier = Modifier.size(44.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Mic,
                                            contentDescription = "Dictate thoughts",
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Optional Mood Attachment
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.onBackground.copy(alpha = 0.08f))
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Attach Mood Score?",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Switch(
                                    checked = useMoodScore,
                                    onCheckedChange = { useMoodScore = it }
                                )
                            }
                            
                            AnimatedVisibility(visible = useMoodScore) {
                                Column(modifier = Modifier.padding(top = 16.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(text = "😭", fontSize = 20.sp)
                                        Text(
                                            text = "$emojiEndpoint Score: ${moodScore.toInt()}",
                                            style = MaterialTheme.typography.bodyLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = sliderColor
                                        )
                                        Text(text = "😄", fontSize = 20.sp)
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Slider(
                                        value = moodScore,
                                        onValueChange = { moodScore = it },
                                        valueRange = 1f..10f,
                                        steps = 8,
                                        colors = SliderDefaults.colors(
                                            thumbColor = sliderColor,
                                            activeTrackColor = sliderColor,
                                            inactiveTrackColor = sliderColor.copy(alpha = 0.24f)
                                        )
                                    )
                                }
                            }
                        }
                    }
                } else {
                    // Viewing an existing entry
                    val entry = uiState.selectedEntry
                    if (entry != null) {
                        val dateStr = remember(entry.timestamp) {
                            val sdf = SimpleDateFormat("EEEE, MMMM dd, yyyy • hh:mm a", Locale.getDefault())
                            sdf.format(Date(entry.timestamp))
                        }
                        
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = dateStr,
                                style = MaterialTheme.typography.labelMedium,
                                color = NeutralGray,
                                fontWeight = FontWeight.SemiBold
                            )
                            
                            if (entry.moodScore != null) {
                                val moodColor = getMoodColorForScore(entry.moodScore)
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(moodColor.copy(alpha = 0.15f))
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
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

                        // Content
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(24.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.onBackground.copy(alpha = 0.08f))
                        ) {
                            Text(
                                text = entry.content,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onBackground,
                                lineHeight = 24.sp,
                                modifier = Modifier.padding(20.dp)
                            )
                        }

                        OutlinedButton(
                            onClick = { viewModel.generateReflection(entry.id) },
                            enabled = !uiState.isGeneratingReflection && !uiState.isSaving,
                            modifier = Modifier.fillMaxWidth()
                        ) { Text(if (uiState.isGeneratingReflection) "Generating on device…" else "Generate local AI reflection") }
                        Text("Optional. Uses this saved journal entry on your device and saves the reflection with it.", style = MaterialTheme.typography.bodySmall)
                        // Insight card
                        if (!entry.aiInsight.isNullOrBlank()) {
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
                                            text = if (entry.aiInsight.startsWith("AI-generated reflection")) "Local AI reflection" else "Journal insight (rule-based)",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = entry.aiInsight,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onBackground,
                                        lineHeight = 22.sp
                                    )
                                }
                            }
                        }
                    } else {
                        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            if (uiState.isLoadingEntry) CircularProgressIndicator()
                            else Text(uiState.errorMessage ?: "Journal entry not found.")
                        }
                    }
                }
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

private class MockChatViewModelVoice : IChatViewModel {
    override val uiState = MutableStateFlow(com.vimalchaudhary07.neurogenai.model.ChatUiState())
    override fun startNewSession() {}
    override fun selectSession(sessionId: String) {}
    override fun updateInput(text: String) {}
    override fun sendMessage() {}
    override fun stopGeneration() {}
}

@Preview(showBackground = true)
@Composable
fun JournalEntryScreenPreviewLight() {
    NeuroGenTheme(darkTheme = false) {
        JournalEntryScreen(
            viewModel = MockJournalViewModel(),
            chatViewModel = MockChatViewModelVoice(),
            entryId = "new",
            onBack = {},
            onSave = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
fun JournalEntryScreenPreviewDark() {
    NeuroGenTheme(darkTheme = true) {
        JournalEntryScreen(
            viewModel = MockJournalViewModel(),
            chatViewModel = MockChatViewModelVoice(),
            entryId = "1",
            onBack = {},
            onSave = {}
        )
    }
}
