package com.vimalchaudhary07.neurogenai.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vimalchaudhary07.neurogenai.data.room.entity.ChatMessage
import com.vimalchaudhary07.neurogenai.data.room.entity.ChatSession
import com.vimalchaudhary07.neurogenai.domain.CrisisDetector
import com.vimalchaudhary07.neurogenai.domain.CrisisResponseProvider
import com.vimalchaudhary07.neurogenai.interfaces.IChatViewModel
import com.vimalchaudhary07.neurogenai.llm.PromptBuilder
import com.vimalchaudhary07.neurogenai.model.ChatMessageRoleUi
import com.vimalchaudhary07.neurogenai.model.ChatMessageUi
import com.vimalchaudhary07.neurogenai.model.ChatSessionUi
import com.vimalchaudhary07.neurogenai.model.ChatUiState
import com.vimalchaudhary07.neurogenai.model.UiMessage
import com.vimalchaudhary07.neurogenai.model.VoiceUiState
import com.vimalchaudhary07.neurogenai.repository.ChatRepository
import com.vimalchaudhary07.neurogenai.repository.UserProfileRepository
import com.vimalchaudhary07.neurogenai.speech.SpeechToTextEngine
import com.vimalchaudhary07.neurogenai.speech.TextToSpeechEngine
import com.vimalchaudhary07.neurogenai.llm.ModelDownloadManager
import java.io.File
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.LocalDateTime
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class ChatViewModel @Inject constructor(
    private val chatRepository: ChatRepository,
    private val userProfileRepository: UserProfileRepository,
    private val speechEngine: SpeechToTextEngine,
    private val textToSpeechEngine: TextToSpeechEngine,
    private val modelDownloadManager: ModelDownloadManager,
    private val insightGenerator: com.vimalchaudhary07.neurogenai.llm.LocalInsightGenerator,
    private val contextPreferences: com.vimalchaudhary07.neurogenai.security.SecurePreferencesManager,
    private val moodRepository: com.vimalchaudhary07.neurogenai.repository.MoodRepository,
    @param:ApplicationContext private val context: Context,
) : ViewModel(), IChatViewModel {
    private val _uiState = MutableStateFlow(ChatUiState())
    override val uiState: StateFlow<ChatUiState> = _uiState.asStateFlow()

    private val _voiceState = MutableStateFlow(VoiceUiState())
    override val voiceState: StateFlow<VoiceUiState> = _voiceState.asStateFlow()

    private var messageObserverJob: Job? = null
    private var sessionTimerJob: Job? = null
    private var generationJob: Job? = null
    private var sessionsObserverJob: Job? = null
    private var sessionOpenJob: Job? = null

    init {
        observeVoiceState()
        viewModelScope.launch {
            textToSpeechEngine.state.collect { state ->
                _uiState.update { it.copy(isSpeaking = state.isSpeaking,
                    errorMessage = state.errorMessage ?: it.errorMessage) }
            }
        }
        observeSessions()
    }

    override fun startNewSession() {
        if (sessionOpenJob?.isActive == true || _uiState.value.activeSessionId != null || _uiState.value.isFinalizingSession) return
        sessionOpenJob = viewModelScope.launch {
            try {
                openSession(chatRepository.startSession(), emptyList())
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(errorMessage = "Could not start a session.") }
            }
        }
    }

    override fun selectSession(sessionId: String) {
        if (sessionOpenJob?.isActive == true || _uiState.value.isFinalizingSession || _uiState.value.activeSessionId == sessionId) return
        sessionOpenJob = viewModelScope.launch {
            try {
                val session = requireNotNull(chatRepository.getSession(sessionId))
                openSession(session, chatRepository.getMessagesOnce(sessionId))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(errorMessage = "Could not open this session.") }
            }
        }
    }

    private fun openSession(session: ChatSession, messages: List<ChatMessage>) {
        messageObserverJob?.cancel()
        _uiState.update {
            it.copy(
                activeSessionId = session.id,
                sessionId = session.id,
                messages = messages.map { message -> message.toChatMessageUi() },
                uiMessages = messages.map { message -> message.toUiMessage() },
                inputText = "",
                sessionSummary = "",
                isSessionActive = true,
                sessionDurationSeconds = 0,
                breathingBreakAvailable = false,
                crisisDetected = false,
                sessionSaveError = null,
                reflectionError = null,
                isGeneratingReflection = false,
                error = null,
                errorMessage = null,
            )
        }
        observeMessages(session.id)
        startSessionTimer()
    }

    override fun updateInput(text: String) {
        _uiState.update { it.copy(inputText = text) }
    }

    override fun sendMessage() {
        sendMessage(_uiState.value.inputText)
    }

    override fun sendMessage(text: String) {
        val content = text.trim()
        if (content.length > 1800) {
            _uiState.update { it.copy(errorMessage = "Please keep each message to 1,800 characters or fewer.") }
            return
        }
        if (content.isEmpty() || generationJob?.isActive == true || _uiState.value.activeSessionId == null || _uiState.value.isFinalizingSession) return
        generationJob = viewModelScope.launch {
            val sessionId = _uiState.value.activeSessionId ?: return@launch
            try {

            if (CrisisDetector.detect(content)) {
                insertMessage(sessionId, ROLE_USER, content)
                insertMessage(sessionId, ROLE_ASSISTANT, CrisisResponseProvider.message)
                _uiState.update {
                    it.copy(
                        inputText = "",
                        crisisDetected = true,
                        isGenerating = false,
                        isStreaming = false,
                        streamingText = "",
                    )
                }
                return@launch
            }

            insertMessage(sessionId, ROLE_USER, content)
            _uiState.update {
                it.copy(
                    inputText = "",
                    isGenerating = true,
                    isStreaming = true,
                    streamingText = "",
                    error = null,
                    errorMessage = null,
                )
            }

            var activeModelId = userProfileRepository.getOrCreateProfile().activeModelId
            if (activeModelId.isBlank() || !modelDownloadManager.isModelDownloaded(activeModelId)) {
                val firstDownloaded = com.vimalchaudhary07.neurogenai.llm.MODEL_CATALOGUE.firstOrNull {
                    modelDownloadManager.isModelDownloaded(it.id)
                }
                if (firstDownloaded != null) {
                    activeModelId = firstDownloaded.id
                }
            }

            if (activeModelId.isBlank() || !modelDownloadManager.isModelDownloaded(activeModelId)) {
                _uiState.update {
                    it.copy(
                        isGenerating = false,
                        isStreaming = false,
                        error = "No active AI model is downloaded. Please download a model from Settings.",
                        errorMessage = "No active AI model is downloaded. Please download a model from Settings."
                    )
                }
                return@launch
            }

            if (!chatRepository.isLlmReady(activeModelId)) {
                _uiState.update {
                    it.copy(
                        isGenerating = true,
                        isStreaming = false,
                        streamingText = "",
                        error = "Initializing local AI model...",
                        errorMessage = "Initializing local AI model..."
                    )
                }
                try {
                    chatRepository.initializeLlm(activeModelId)
                    userProfileRepository.setActiveModel(activeModelId)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    _uiState.update {
                        it.copy(
                            isGenerating = false,
                            isStreaming = false,
                            error = "Failed to initialize AI model: ${e.localizedMessage}",
                            errorMessage = "Failed to initialize AI model: ${e.localizedMessage}"
                        )
                    }
                    return@launch
                }
                _uiState.update {
                    it.copy(
                        isStreaming = true,
                        error = null,
                        errorMessage = null
                    )
                }
            }

            val prompt = buildPrompt(sessionId)
            val fullResponse = StringBuilder()
            chatRepository.generateResponse(prompt).collect { token ->
                fullResponse.append(token)
                _uiState.update { it.copy(streamingText = fullResponse.toString()) }
            }
            if (fullResponse.isNotBlank()) {
                insertMessage(sessionId, ROLE_ASSISTANT, fullResponse.toString())
            } else {
                _uiState.update { it.copy(errorMessage = "The local model returned no response. Try again.") }
            }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiState.update { it.copy(errorMessage = "Unable to complete the response. If the model is busy, try again shortly.") }
            } finally {
                _uiState.update { it.copy(isGenerating = false, isStreaming = false, streamingText = "") }
            }
        }
    }

    override fun stopGeneration() {
        generationJob?.cancel()
        _uiState.update { it.copy(isGenerating = false, isStreaming = false, streamingText = "") }
    }

    override fun startVoiceInput() {
        speechEngine.startListening()
    }

    override fun stopVoiceInput() {
        speechEngine.stopListening()
    }

    override fun endSession() {
        val state = _uiState.value
        if (state.isFinalizingSession) return
        val sessionId = state.activeSessionId ?: state.sessionId.takeIf { state.sessionSaveError != null } ?: return
        sessionTimerJob?.cancel()
        speechEngine.cancelListening()
        stopSpeaking()
        stopGeneration()
        _uiState.update {
            it.copy(activeSessionId = null, isSessionActive = false, isFinalizingSession = true,
                sessionSaveError = null, isVoiceListening = false, waveformAmplitude = 0f)
        }
        viewModelScope.launch {
            try {
                generationJob?.join()
                val summary = buildSessionSummary(sessionId)
                val firstCompletion = chatRepository.endSession(sessionId, summary)
                if (firstCompletion) userProfileRepository.recordSessionEnded()
                _uiState.update { it.copy(sessionSummary = summary, isFinalizingSession = false) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(isFinalizingSession = false, sessionSaveError = "Could not finish saving the session. Try again.") }
            }
        }
    }

    override fun generateSessionReflection(sessionId: String) {
        val state = _uiState.value
        if (state.isGeneratingReflection || state.isFinalizingSession || state.sessionSaveError != null ||
            state.sessionId != sessionId || state.activeSessionId != null) return
        _uiState.update { it.copy(isGeneratingReflection = true, reflectionError = null) }
        viewModelScope.launch {
            try {
                val records = chatRepository.getMessagesOnce(sessionId).filter { it.role == ROLE_USER }.map { it.content }
                val result = insightGenerator.generate(records, com.vimalchaudhary07.neurogenai.llm.InsightKind.SESSION)
                chatRepository.saveGeneratedRecap(sessionId, result)
                _uiState.update { it.copy(sessionSummary = result) }
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) {
                _uiState.update { it.copy(reflectionError = "Reflection unavailable. Check model activation, safety limits or try again when the AI is idle.") }
            } finally { _uiState.update { it.copy(isGeneratingReflection = false) } }
        }
    }

    override fun dismissCrisisAlert() {
        _uiState.update { it.copy(crisisDetected = false) }
    }

    override fun requestBreathingBreak() {
        _uiState.update { it.copy(breathingBreakAvailable = true) }
    }

    override fun saveMessageAsQuote(messageId: String) {
        viewModelScope.launch {
            chatRepository.setMessageSavedQuote(messageId, true)
        }
        _uiState.update {
            it.copy(
                messages = it.messages.map { message ->
                    if (message.id == messageId) message.copy(isSavedQuote = true) else message
                },
                uiMessages = it.uiMessages.map { message ->
                    if (message.id == messageId) message.copy(isSavedQuote = true) else message
                },
            )
        }
    }

    override fun speakMessage(messageId: String) {
        val message = _uiState.value.messages.firstOrNull { it.id == messageId } ?: return
        textToSpeechEngine.speak(message.content)
    }

    override fun stopSpeaking() {
        textToSpeechEngine.stop()
        _uiState.update { it.copy(isSpeaking = false) }
    }

    private suspend fun ensureSessionId(): String {
        _uiState.value.activeSessionId?.let { return it }
        val session = chatRepository.startSession()
        _uiState.update {
            it.copy(
                activeSessionId = session.id,
                sessionId = session.id,
                sessions = listOf(session.toUi()) + it.sessions,
                isSessionActive = true,
            )
        }
        observeMessages(session.id)
        startSessionTimer()
        return session.id
    }

    private fun observeMessages(sessionId: String) {
        messageObserverJob?.cancel()
        messageObserverJob = viewModelScope.launch {
            chatRepository.getMessages(sessionId).collect { messages ->
                _uiState.update {
                    it.copy(
                        messages = messages.map { message -> message.toChatMessageUi() },
                        uiMessages = messages.map { message -> message.toUiMessage() },
                    )
                }
            }
        }
    }

    private suspend fun insertMessage(sessionId: String, role: String, content: String) {
        chatRepository.insertMessage(
            ChatMessage(
                id = UUID.randomUUID().toString(),
                sessionId = sessionId,
                role = role,
                content = content,
                timestamp = System.currentTimeMillis(),
                isSavedQuote = false,
            ),
        )
    }

    private suspend fun buildPrompt(sessionId: String): String {
        val profile = userProfileRepository.getOrCreateProfile()
        val consent = contextPreferences.aiContextSettings.first()
        val recaps = if (consent.memory) chatRepository.getRecentRecaps(sessionId) else emptyList()
        val moodContext = if (consent.mood) moodRepository.latestMood()?.let {
            val date = java.time.Instant.ofEpochMilli(it.timestamp).atZone(java.time.ZoneId.systemDefault()).toLocalDate()
            "Recorded $date: self-reported mood ${it.score}/10; emotions: ${it.emotion.take(100)}"
        }.orEmpty() else ""
        return PromptBuilder.build(
            systemPrompt = loadSystemPrompt(),
            userName = profile.name,
            sessionNumber = profile.sessionCount + 1,
            firstSessionDate = userProfileRepository.formatFirstSessionDate(profile),
            messages = chatRepository.getMessagesOnce(sessionId).map { it.toUiMessage() },
            timeContext = LocalDateTime.now().toString(),
            tone = profile.tonePreference,
            supportStyle = profile.therapyStyle,
            memoryRecaps = recaps,
            moodContext = moodContext,
        )
    }

    private fun loadSystemPrompt(): String =
        context.assets.open(SYSTEM_PROMPT_ASSET).bufferedReader().use { it.readText() }

    private suspend fun buildSessionSummary(sessionId: String): String {
        val messages = chatRepository.getMessagesOnce(sessionId)
            .filter { it.role == ROLE_USER || it.role == ROLE_ASSISTANT }
        if (messages.isEmpty()) {
            return "No messages were exchanged in this session."
        }

        val userMessages = messages.filter { it.role == ROLE_USER }
        val assistantMessages = messages.filter { it.role == ROLE_ASSISTANT }
        val firstConcern = userMessages.firstOrNull()?.content?.take(MAX_SUMMARY_SNIPPET_LENGTH)
        val latestConcern = userMessages.lastOrNull()?.content?.take(MAX_SUMMARY_SNIPPET_LENGTH)
        val quoteCount = messages.count { it.isSavedQuote }
        return buildString {
            append("Session included ${userMessages.size} user messages and ${assistantMessages.size} NeuroGen responses.")
            if (!firstConcern.isNullOrBlank()) {
                append(" Opening concern: \"")
                append(firstConcern)
                append("\".")
            }
            if (!latestConcern.isNullOrBlank() && latestConcern != firstConcern) {
                append(" Later focus: \"")
                append(latestConcern)
                append("\".")
            }
            if (quoteCount > 0) {
                append(" Saved key moments: ")
                append(quoteCount)
                append(".")
            }
        }
    }

    private fun startSessionTimer() {
        sessionTimerJob?.cancel()
        sessionTimerJob = viewModelScope.launch {
            while (true) {
                delay(ONE_SECOND_MS)
                _uiState.update {
                    val nextDuration = it.sessionDurationSeconds + 1
                    it.copy(
                        sessionDurationSeconds = nextDuration,
                        breathingBreakAvailable = it.breathingBreakAvailable ||
                            nextDuration >= BREATHING_BREAK_SECONDS,
                    )
                }
            }
        }
    }

    private fun observeVoiceState() {
        viewModelScope.launch {
            speechEngine.state.collect { state ->
                when (state) {
                    SpeechToTextEngine.SttState.Idle -> {
                        _voiceState.value = VoiceUiState()
                        _uiState.update { it.copy(isVoiceListening = false, waveformAmplitude = 0f) }
                    }
                    SpeechToTextEngine.SttState.Listening -> {
                        _voiceState.value = VoiceUiState(isListening = true)
                        _uiState.update { it.copy(isVoiceListening = true) }
                    }
                    is SpeechToTextEngine.SttState.PartialResult -> {
                        _voiceState.value = VoiceUiState(
                            isListening = true,
                            partialTranscript = state.text,
                            amplitude = state.amplitude,
                        )
                        _uiState.update {
                            it.copy(
                                isVoiceListening = true,
                                inputText = state.text,
                                waveformAmplitude = state.amplitude,
                            )
                        }
                    }
                    is SpeechToTextEngine.SttState.FinalResult -> {
                        _voiceState.value = VoiceUiState(partialTranscript = state.text, isFinal = true)
                        _uiState.update {
                            it.copy(isVoiceListening = false, inputText = state.text, waveformAmplitude = 0f)
                        }
                    }
                    is SpeechToTextEngine.SttState.Error -> {
                        _voiceState.value = VoiceUiState(errorMessage = state.message)
                        _uiState.update {
                            it.copy(
                                isVoiceListening = false,
                                waveformAmplitude = 0f,
                                error = state.message,
                                errorMessage = state.message,
                            )
                        }
                    }
                }
            }
        }
    }

    private fun observeSessions() {
        sessionsObserverJob?.cancel()
        sessionsObserverJob = viewModelScope.launch {
            launch {
                chatRepository.getSessions().collect { sessions ->
                    _uiState.update { state ->
                        state.copy(sessions = sessions.map { it.toUi() })
                    }
                }
            }
            launch {
                chatRepository.getTrashedSessions().collect { trashed ->
                    _uiState.update { state ->
                        state.copy(trashedSessions = trashed.map { it.toUi() })
                    }
                }
            }
        }
    }

    override fun refresh() {
        observeSessions()
        _uiState.value.activeSessionId?.let { observeMessages(it) }
    }

    override fun trashSession(sessionId: String) {
        viewModelScope.launch {
            chatRepository.trashSession(sessionId)
        }
    }

    override fun restoreSession(sessionId: String) {
        viewModelScope.launch {
            chatRepository.restoreSession(sessionId)
        }
    }

    override fun permanentlyDeleteSession(sessionId: String) {
        viewModelScope.launch {
            chatRepository.permanentlyDeleteSession(sessionId)
        }
    }

    override fun clearTrash() {
        viewModelScope.launch {
            chatRepository.clearTrash()
        }
    }

    private fun ChatSession.toUi(): ChatSessionUi =
        ChatSessionUi(
            id = id,
            title = summaryText ?: "Session",
            updatedAtEpochMillis = endTime ?: startTime,
        )

    private fun ChatMessage.toChatMessageUi(): ChatMessageUi =
        ChatMessageUi(
            id = id,
            sessionId = sessionId,
            role = when (role) {
                ROLE_USER -> ChatMessageRoleUi.USER
                ROLE_ASSISTANT -> ChatMessageRoleUi.ASSISTANT
                else -> ChatMessageRoleUi.SYSTEM
            },
            content = content,
            createdAtEpochMillis = timestamp,
            isSavedQuote = isSavedQuote,
        )

    private fun ChatMessage.toUiMessage(): UiMessage =
        UiMessage(
            id = id,
            role = role,
            content = content,
            timestamp = timestamp,
            isSavedQuote = isSavedQuote,
        )

    private companion object {
        const val ROLE_USER = "user"
        const val ROLE_ASSISTANT = "assistant"
        const val SYSTEM_PROMPT_ASSET = "system_prompt.txt"
        const val ONE_SECOND_MS = 1_000L
        const val BREATHING_BREAK_SECONDS = 15 * 60
        const val MAX_SUMMARY_SNIPPET_LENGTH = 120
    }
}
