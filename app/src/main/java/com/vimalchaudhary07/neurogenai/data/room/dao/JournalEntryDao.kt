package com.vimalchaudhary07.neurogenai.data.room.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.vimalchaudhary07.neurogenai.data.room.entity.JournalEntry
import com.vimalchaudhary07.neurogenai.data.room.entity.JournalEntryFts
import kotlinx.coroutines.flow.Flow

@Dao
interface JournalEntryDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: JournalEntry)

    @Update
    suspend fun update(entry: JournalEntry)

    @Query("SELECT * FROM journal_entry ORDER BY timestamp DESC")
    fun getAllEntries(): Flow<List<JournalEntry>>

    @Query("SELECT * FROM journal_entry WHERE content LIKE 'Exercise completed: %' ORDER BY timestamp DESC")
    fun observeExerciseRecords(): Flow<List<JournalEntry>>

    @Query("SELECT * FROM journal_entry WHERE id = :entryId LIMIT 1")
    suspend fun getById(entryId: String): JournalEntry?

    @Query("DELETE FROM journal_entry WHERE id = :entryId")
    suspend fun deleteById(entryId: String)

    @Query(
        """
        SELECT journal_entry.* FROM journal_entry
        INNER JOIN journal_entry_fts ON journal_entry.id = journal_entry_fts.entryId
        WHERE journal_entry_fts MATCH :query
        ORDER BY journal_entry.timestamp DESC
        """
    )
    fun searchEntries(query: String): Flow<List<JournalEntry>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFts(entry: JournalEntryFts)

    @Query("DELETE FROM journal_entry_fts WHERE entryId = :entryId")
    suspend fun deleteFtsByEntryId(entryId: String)

    @Query("SELECT rowid FROM journal_entry WHERE id = :entryId LIMIT 1")
    suspend fun getRowId(entryId: String): Int?

    @Query("SELECT * FROM journal_entry")
    suspend fun getAllEntriesOnce(): List<JournalEntry>
}
