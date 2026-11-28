package com.vimalchaudhary07.neurogenai.repository

import androidx.room.withTransaction
import com.vimalchaudhary07.neurogenai.data.room.DatabaseHolder
import com.vimalchaudhary07.neurogenai.data.room.DatabaseManager
import com.vimalchaudhary07.neurogenai.data.room.dao.JournalEntryDao
import com.vimalchaudhary07.neurogenai.data.room.entity.JournalEntry
import com.vimalchaudhary07.neurogenai.data.room.entity.JournalEntryFts
import java.util.UUID
import javax.inject.Inject
import javax.inject.Provider
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.emitAll

@Singleton
class JournalRepository @Inject constructor(
    private val journalEntryDaoProvider: Provider<JournalEntryDao>,
    private val databaseManager: DatabaseManager,
    private val databaseHolder: DatabaseHolder,
) {
    private val journalEntryDao: JournalEntryDao
        get() = journalEntryDaoProvider.get()

    fun observeEntries(): Flow<List<JournalEntry>> = flow {
        databaseManager.awaitInitialized()
        emitAll(journalEntryDao.getAllEntries())
    }

    fun observeExerciseRecords(): Flow<List<JournalEntry>> = flow {
        databaseManager.awaitInitialized()
        emitAll(journalEntryDao.observeExerciseRecords())
    }

    fun searchEntries(query: String): Flow<List<JournalEntry>> = flow {
        databaseManager.awaitInitialized()
        emitAll(journalEntryDao.searchEntries(query.trim()))
    }

    suspend fun saveEntry(content: String, moodScore: Int?): JournalEntry {
        databaseManager.awaitInitialized()
        val cleanContent = content.trim()
        val entry = JournalEntry(
            id = UUID.randomUUID().toString(),
            timestamp = System.currentTimeMillis(),
            content = cleanContent,
            moodScore = moodScore?.coerceIn(MIN_MOOD_SCORE, MAX_MOOD_SCORE),
            aiInsight = buildLocalInsight(cleanContent, moodScore),
        )
        databaseHolder.getDatabase().withTransaction {
            journalEntryDao.insert(entry)
            syncFts(entry)
        }
        return entry
    }

    suspend fun editEntry(entryId: String, content: String, moodScore: Int?): JournalEntry {
        databaseManager.awaitInitialized()
        val clean = content.trim()
        require(clean.isNotEmpty()) { "Journal entry cannot be empty." }
        return databaseHolder.getDatabase().withTransaction {
            val existing = requireNotNull(journalEntryDao.getById(entryId)) { "Entry no longer exists." }
            val score = moodScore?.coerceIn(MIN_MOOD_SCORE, MAX_MOOD_SCORE)
            val updated = existing.copy(content = clean, moodScore = score, aiInsight = buildLocalInsight(clean, score))
            journalEntryDao.update(updated)
            syncFts(updated)
            updated
        }
    }

    suspend fun saveGeneratedInsight(entryId: String, insight: String): JournalEntry {
        databaseManager.awaitInitialized()
        return databaseHolder.getDatabase().withTransaction {
            val entry = requireNotNull(journalEntryDao.getById(entryId)) { "Entry no longer exists." }
            val updated = entry.copy(aiInsight = insight)
            journalEntryDao.update(updated)
            syncFts(updated)
            updated
        }
    }

    suspend fun selectEntry(entryId: String): JournalEntry? {
        databaseManager.awaitInitialized()
        return journalEntryDao.getById(entryId)
    }

    suspend fun deleteEntry(entryId: String) {
        databaseManager.awaitInitialized()
        databaseHolder.getDatabase().withTransaction {
            journalEntryDao.deleteFtsByEntryId(entryId)
            journalEntryDao.deleteById(entryId)
        }
    }

    private suspend fun syncFts(entry: JournalEntry) {
        // Safe to call directly because the parent method saveEntry already calls awaitInitialized()
        val rowId = requireNotNull(journalEntryDao.getRowId(entry.id)) { "Missing journal row." }
        journalEntryDao.insertFts(
            JournalEntryFts(
                rowId = rowId,
                entryId = entry.id,
                content = entry.content,
                aiInsight = entry.aiInsight.orEmpty(),
            )
        )
    }

    private fun buildLocalInsight(content: String, moodScore: Int?): String {
        val lower = content.lowercase()
        val signals = buildList {
            if (STRESS_WORDS.any { lower.contains(it) }) add("stress")
            if (SLEEP_WORDS.any { lower.contains(it) }) add("sleep")
            if (WORK_WORDS.any { lower.contains(it) }) add("work")
            if (RELATIONSHIP_WORDS.any { lower.contains(it) }) add("relationships")
        }

        val moodText = moodScore?.let { score ->
            when (score) {
                in 1..3 -> "Mood score suggests this was a difficult moment."
                in 4..6 -> "Mood score suggests a mixed or neutral moment."
                else -> "Mood score suggests a more positive moment."
            }
        }
        val patternText = if (signals.isEmpty()) {
            "No matching themes in this entry."
        } else {
            "Detected themes: ${signals.joinToString()}."
        }
        return listOfNotNull(moodText, patternText).joinToString(separator = " ")
    }

    private companion object {
        const val MIN_MOOD_SCORE = 1
        const val MAX_MOOD_SCORE = 10
        val STRESS_WORDS = listOf("stress", "anxious", "anxiety", "overwhelmed", "panic")
        val SLEEP_WORDS = listOf("sleep", "tired", "insomnia", "restless", "exhausted")
        val WORK_WORDS = listOf("work", "deadline", "meeting", "office", "manager")
        val RELATIONSHIP_WORDS = listOf("friend", "family", "partner", "relationship", "alone")
    }
}
