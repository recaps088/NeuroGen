package com.vimalchaudhary07.neurogenai.repository

import com.vimalchaudhary07.neurogenai.data.room.DatabaseManager
import com.vimalchaudhary07.neurogenai.data.room.dao.MoodEntryDao
import com.vimalchaudhary07.neurogenai.data.room.entity.MoodEntry
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import javax.inject.Inject
import javax.inject.Provider
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.map

@Singleton
class MoodRepository @Inject constructor(
    private val moodEntryDaoProvider: Provider<MoodEntryDao>,
    private val userProfileRepository: UserProfileRepository,
    private val databaseManager: DatabaseManager,
) {
    private val moodEntryDao: MoodEntryDao
        get() = moodEntryDaoProvider.get()
    fun observeMoodState(now: Long = System.currentTimeMillis()): Flow<MoodAnalytics> = flow {
        databaseManager.awaitInitialized()
        emitAll(
            moodEntryDao.observeAll().map { entries ->
                buildAnalytics(entries, now)
            }
        )
    }

    suspend fun latestMood(): MoodEntry? {
        databaseManager.awaitInitialized()
        return moodEntryDao.getLatest()
    }

    suspend fun logMood(score: Int, emotions: List<String>, note: String?): String {
        databaseManager.awaitInitialized()
        val entry = MoodEntry(
            id = java.util.UUID.randomUUID().toString(),
            timestamp = System.currentTimeMillis(),
            score = score.coerceIn(MIN_SCORE, MAX_SCORE),
            emotion = emotions.joinToString(separator = EMOTION_SEPARATOR) { it.trim() }
                .ifBlank { "Unspecified" },
            note = note?.trim()?.ifBlank { null },
        )
        moodEntryDao.insert(entry)
        userProfileRepository.updateMoodStreak(calculateStreak(moodEntryDao.getAll()))
        return entry.id
    }

    suspend fun deleteMoodEntry(entryId: String) {
        databaseManager.awaitInitialized()
        moodEntryDao.deleteById(entryId)
        userProfileRepository.updateMoodStreak(calculateStreak(moodEntryDao.getAll()))
    }

    private fun buildAnalytics(entries: List<MoodEntry>, now: Long): MoodAnalytics {
        val zone = ZoneId.systemDefault()
        val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        val weekStart = today.minusDays((today.dayOfWeek.value - 1).toLong())
        val monthRange = monthGridRange(now)

        val byDate = entries.groupBy { Instant.ofEpochMilli(it.timestamp).atZone(zone).toLocalDate() }
        val weeklyEntries = (0 until DAYS_PER_WEEK)
            .map { weekStart.plusDays(it.toLong()) }
            .flatMap { date -> byDate[date].orEmpty() }
        val weeklyScores = (0 until DAYS_PER_WEEK).map { offset ->
            val dayEntries = byDate[weekStart.plusDays(offset.toLong())].orEmpty()
            dayEntries.averageScore()
        }

        val monthlyHeatmap = (0 until MONTH_HEATMAP_DAYS).map { offset ->
            val day = monthRange.startDate.plusDays(offset.toLong())
            byDate[day].orEmpty().averageScore().toInt()
        }
        val monthlyEntries = entries.filter { entry ->
            entry.timestamp in monthRange.startMillis..monthRange.endMillis
        }

        return MoodAnalytics(
            entries = entries.sortedByDescending { it.timestamp },
            weeklyEntries = weeklyEntries.sortedByDescending { it.timestamp },
            monthlyEntries = monthlyEntries.sortedByDescending { it.timestamp },
            weeklyScores = weeklyScores,
            monthlyHeatmap = monthlyHeatmap,
            moodStreak = calculateStreak(entries, today),
            weeklyInsight = buildWeeklyInsight(weeklyScores, weeklyEntries),
        )
    }

    private fun List<MoodEntry>.averageScore(): Float {
        if (isEmpty()) return 0f
        return sumOf { it.score }.toFloat() / size
    }

    private fun calculateStreak(entries: List<MoodEntry>, today: LocalDate = LocalDate.now()): Int {
        val loggedDates = entries
            .map { Instant.ofEpochMilli(it.timestamp).atZone(ZoneId.systemDefault()).toLocalDate() }
            .toSet()
        if (loggedDates.isEmpty()) return 0

        var date = today
        if (date !in loggedDates) {
            date = date.minusDays(1)
            if (date !in loggedDates) return 0
        }

        var streak = 0
        while (date in loggedDates) {
            streak += 1
            date = date.minusDays(1)
        }
        return streak
    }

    private fun buildWeeklyInsight(weeklyScores: List<Float>, weeklyEntries: List<MoodEntry>): String {
        val scoredDays = weeklyScores.filter { it > 0f }
        if (scoredDays.isEmpty()) {
            return "No mood entries logged this week yet."
        }

        val average = scoredDays.average()
        val frequentEmotion = weeklyEntries
            .flatMap { it.emotion.split(EMOTION_SEPARATOR) }
            .map { it.trim() }
            .filter { it.isNotBlank() && it != "Unspecified" }
            .groupingBy { it }
            .eachCount()
            .maxByOrNull { it.value }
            ?.key

        val trend = when {
            scoredDays.size < 2 -> "Keep logging daily to reveal a clearer trend."
            scoredDays.last() > scoredDays.first() -> "Your most recent recorded daily average is higher than your first this week."
            scoredDays.last() < scoredDays.first() -> "Your most recent recorded daily average is lower than your first this week."
            else -> "Your mood trend is steady this week."
        }
        val emotionText = frequentEmotion?.let { " Most frequent emotion: $it." }.orEmpty()
        return "Weekly average mood is ${"%.1f".format(average)}/10. $trend$emotionText"
    }

    private fun monthGridRange(now: Long): MonthGridRange {
        val zone = ZoneId.systemDefault()
        val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        val monthStart = today.withDayOfMonth(1)
        val gridStart = monthStart.minusDays((monthStart.dayOfWeek.value - 1).toLong())
        val gridEnd = gridStart.plusDays(MONTH_HEATMAP_DAYS.toLong() - 1)
        return MonthGridRange(
            startDate = gridStart,
            startMillis = gridStart.atStartOfDay(zone).toInstant().toEpochMilli(),
            endMillis = gridEnd.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli() - 1,
        )
    }

    data class MoodAnalytics(
        val entries: List<MoodEntry>,
        val weeklyEntries: List<MoodEntry>,
        val monthlyEntries: List<MoodEntry>,
        val weeklyScores: List<Float>,
        val monthlyHeatmap: List<Int>,
        val moodStreak: Int,
        val weeklyInsight: String,
    )

    private data class MonthGridRange(
        val startDate: LocalDate,
        val startMillis: Long,
        val endMillis: Long,
    )

    private companion object {
        const val MIN_SCORE = 1
        const val MAX_SCORE = 10
        const val DAYS_PER_WEEK = 7
        const val MONTH_HEATMAP_DAYS = 42
        const val EMOTION_SEPARATOR = ","
    }
}
