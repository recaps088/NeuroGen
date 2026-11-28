package com.vimalchaudhary07.neurogenai.data.room.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.vimalchaudhary07.neurogenai.data.room.entity.ChatSession
import kotlinx.coroutines.flow.Flow

@Dao
interface ChatSessionDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(session: ChatSession)

    @Update
    suspend fun update(session: ChatSession)

    @Query("SELECT * FROM chat_session WHERE isTrashed = 0 ORDER BY startTime DESC")
    fun getAllSessions(): Flow<List<ChatSession>>

    @Query("SELECT * FROM chat_session WHERE isTrashed = 1 ORDER BY startTime DESC")
    fun getTrashedSessions(): Flow<List<ChatSession>>

    @Query("UPDATE chat_session SET isTrashed = :isTrashed WHERE id = :id")
    suspend fun updateTrashed(id: String, isTrashed: Boolean)

    @Query("DELETE FROM chat_session WHERE id = :id")
    suspend fun deleteSessionPermanently(id: String)

    @Query("DELETE FROM chat_session WHERE isTrashed = 1")
    suspend fun clearTrash()

    @Query("SELECT * FROM chat_session WHERE id = :id LIMIT 1")
    suspend fun getSessionById(id: String): ChatSession?

    @Query("UPDATE chat_session SET summaryText = :summary WHERE id = :id AND isTrashed = 0 AND endTime IS NOT NULL")
    suspend fun updateCompletedSummary(id: String, summary: String): Int

    @Query("SELECT summaryText FROM chat_session WHERE isTrashed = 0 AND endTime IS NOT NULL AND summaryText IS NOT NULL AND id != :currentId ORDER BY endTime DESC LIMIT 3")
    suspend fun getRecentRecaps(currentId: String): List<String>

    @Query("SELECT * FROM chat_session")
    suspend fun getAllSessionsOnce(): List<ChatSession>
}
