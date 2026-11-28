package com.vimalchaudhary07.neurogenai.data.room.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.vimalchaudhary07.neurogenai.data.room.entity.MoodEntry
import kotlinx.coroutines.flow.Flow

@Dao
interface MoodEntryDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: MoodEntry)

    @Delete
    suspend fun delete(entry: MoodEntry)

    @Query("DELETE FROM mood_entry WHERE id = :entryId")
    suspend fun deleteById(entryId: String)

    @Query("SELECT * FROM mood_entry ORDER BY timestamp DESC")
    fun observeAll(): Flow<List<MoodEntry>>

    @Query("SELECT * FROM mood_entry ORDER BY timestamp DESC LIMIT 1")
    suspend fun getLatest(): MoodEntry?

    @Query("SELECT * FROM mood_entry ORDER BY timestamp DESC")
    suspend fun getAll(): List<MoodEntry>

    @Query("SELECT * FROM mood_entry WHERE timestamp BETWEEN :startTime AND :endTime ORDER BY timestamp DESC")
    suspend fun getMoodEntriesForWeek(startTime: Long, endTime: Long): List<MoodEntry>

    @Query("SELECT * FROM mood_entry WHERE timestamp BETWEEN :startTime AND :endTime ORDER BY timestamp DESC")
    suspend fun getMoodEntriesForMonth(startTime: Long, endTime: Long): List<MoodEntry>

    @Query("SELECT * FROM mood_entry WHERE timestamp BETWEEN :startTime AND :endTime ORDER BY timestamp DESC")
    fun observeMoodEntriesBetween(startTime: Long, endTime: Long): Flow<List<MoodEntry>>
}
