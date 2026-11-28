package com.vimalchaudhary07.neurogenai.repository

import com.vimalchaudhary07.neurogenai.data.room.DatabaseManager
import com.vimalchaudhary07.neurogenai.data.room.dao.ChatMessageDao
import com.vimalchaudhary07.neurogenai.data.room.dao.ChatSessionDao
import com.vimalchaudhary07.neurogenai.data.room.entity.ChatMessage
import com.vimalchaudhary07.neurogenai.data.room.entity.ChatSession
import com.vimalchaudhary07.neurogenai.llm.MediaPipeLlmEngine
import java.util.UUID
import javax.inject.Inject
import javax.inject.Provider
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.emitAll

@Singleton
class ChatRepository @Inject constructor(
    private val chatSessionDaoProvider: Provider<ChatSessionDao>,
    private val chatMessageDaoProvider: Provider<ChatMessageDao>,
    private val llmEngine: MediaPipeLlmEngine,
    private val databaseManager: DatabaseManager,
) {
    private val chatSessionDao: ChatSessionDao
        get() = chatSessionDaoProvider.get()
    private val chatMessageDao: ChatMessageDao
        get() = chatMessageDaoProvider.get()
    suspend fun startSession(): ChatSession {
        databaseManager.awaitInitialized()
        val now = System.currentTimeMillis()
        val session = ChatSession(
            id = UUID.randomUUID().toString(),
            startTime = now,
        )
        chatSessionDao.insert(session)
        return session
    }

    suspend fun saveGeneratedRecap(sessionId: String, recap: String) {
        databaseManager.awaitInitialized()
        check(chatSessionDao.updateCompletedSummary(sessionId, recap) == 1) { "Session is unavailable." }
    }

    suspend fun getRecentRecaps(currentId: String): List<String> {
        databaseManager.awaitInitialized()
        return chatSessionDao.getRecentRecaps(currentId)
    }

    suspend fun getSession(sessionId: String): ChatSession? {
        databaseManager.awaitInitialized()
        return chatSessionDao.getSessionById(sessionId)
    }

    suspend fun endSession(sessionId: String, summary: String): Boolean {
        databaseManager.awaitInitialized()
        val session = requireNotNull(chatSessionDao.getSessionById(sessionId)) { "Session no longer exists." }
        chatSessionDao.update(
            session.copy(
                endTime = System.currentTimeMillis(),
                summaryText = summary,
                messageCount = chatMessageDao.countMessages(sessionId),
            ),
        )
        return session.endTime == null
    }

    fun getSessions(): Flow<List<ChatSession>> = flow {
        databaseManager.awaitInitialized()
        emitAll(chatSessionDao.getAllSessions())
    }

    fun getTrashedSessions(): Flow<List<ChatSession>> = flow {
        databaseManager.awaitInitialized()
        emitAll(chatSessionDao.getTrashedSessions())
    }

    suspend fun trashSession(sessionId: String) {
        databaseManager.awaitInitialized()
        chatSessionDao.updateTrashed(sessionId, true)
    }

    suspend fun restoreSession(sessionId: String) {
        databaseManager.awaitInitialized()
        chatSessionDao.updateTrashed(sessionId, false)
    }

    suspend fun permanentlyDeleteSession(sessionId: String) {
        databaseManager.awaitInitialized()
        chatSessionDao.deleteSessionPermanently(sessionId)
    }

    suspend fun clearTrash() {
        databaseManager.awaitInitialized()
        chatSessionDao.clearTrash()
    }

    fun getMessages(sessionId: String): Flow<List<ChatMessage>> = flow {
        databaseManager.awaitInitialized()
        emitAll(chatMessageDao.getMessagesBySession(sessionId))
    }

    suspend fun insertMessage(message: ChatMessage) {
        databaseManager.awaitInitialized()
        chatMessageDao.insert(message)
    }

    suspend fun getMessagesOnce(sessionId: String): List<ChatMessage> {
        databaseManager.awaitInitialized()
        return chatMessageDao.getMessagesBySessionOnce(sessionId)
    }

    suspend fun setMessageSavedQuote(messageId: String, isSavedQuote: Boolean) {
        databaseManager.awaitInitialized()
        chatMessageDao.updateSavedQuote(messageId, isSavedQuote)
    }

    fun isLlmReady(modelId: String? = null): Boolean =
        if (modelId == null) llmEngine.isReady.value else llmEngine.isReadyFor(modelId)

    suspend fun initializeLlm(modelId: String) = llmEngine.initialize(modelId)

    fun generateResponse(prompt: String): Flow<String> = llmEngine.generateStream(prompt)

    fun cancelGeneration() = llmEngine.cancel()
}
