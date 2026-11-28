package com.vimalchaudhary07.neurogenai.wearable

import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.Record
import androidx.health.connect.client.records.*
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.reflect.KClass
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

@Singleton
class WearableRepository @Inject constructor(
    @param:ApplicationContext private val context: Context,
) {
    companion object {
        val READ_PERMISSIONS = setOf(
            HealthPermission.getReadPermission(HeartRateRecord::class),
            HealthPermission.getReadPermission(HeartRateVariabilityRmssdRecord::class),
            HealthPermission.getReadPermission(StepsRecord::class),
            HealthPermission.getReadPermission(SleepSessionRecord::class),
            HealthPermission.getReadPermission(OxygenSaturationRecord::class),
        )
    }

    fun isAvailable(): Boolean = try {
        HealthConnectClient.getSdkStatus(context) == HealthConnectClient.SDK_AVAILABLE
    } catch (_: Exception) { false }

    private fun client(): HealthConnectClient? =
        if (isAvailable()) HealthConnectClient.getOrCreate(context) else null

    suspend fun grantedPermissions(): Set<String> =
        client()?.permissionController?.getGrantedPermissions().orEmpty().intersect(READ_PERMISSIONS)

    suspend fun revokePermissions() {
        client()?.permissionController?.revokeAllPermissions()
    }

    private suspend fun <T : Record> records(
        client: HealthConnectClient, type: KClass<T>, start: Instant, end: Instant
    ): List<T> {
        val result = mutableListOf<T>()
        var token: String? = null
        do {
            val response = client.readRecords(ReadRecordsRequest(
                recordType = type, timeRangeFilter = TimeRangeFilter.between(start, end),
                pageToken = token,
            ))
            result.addAll(response.records)
            token = response.pageToken
        } while (token != null)
        return result
    }

    fun observeWearableData(): Flow<WearableSnapshot> = flow {
        val c = client() ?: throw IllegalStateException("Health Connect is unavailable.")
        val granted = c.permissionController.getGrantedPermissions().intersect(READ_PERMISSIONS)
        if (granted.isEmpty()) throw SecurityException("Grant Health Connect read access first.")
        val now = Instant.now()
        val localToday = LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant()
        suspend fun <T> permitted(permission: String, action: suspend () -> T): T? {
            if (permission !in granted) return null
            return try { action() } catch (e: CancellationException) { throw e }
            catch (_: SecurityException) { null }
            catch (_: Exception) { null }
        }
        val heartRate = permitted(HealthPermission.getReadPermission(HeartRateRecord::class)) {
            records(c, HeartRateRecord::class, now.minus(1, ChronoUnit.HOURS), now)
                .flatMap { it.samples }.maxByOrNull { it.time }?.beatsPerMinute?.toInt()
        }
        val hrv = permitted(HealthPermission.getReadPermission(HeartRateVariabilityRmssdRecord::class)) {
            records(c, HeartRateVariabilityRmssdRecord::class, now.minus(24, ChronoUnit.HOURS), now)
                .maxByOrNull { it.time }?.heartRateVariabilityMillis?.toFloat()
        }
        val steps = permitted(HealthPermission.getReadPermission(StepsRecord::class)) {
            c.aggregate(AggregateRequest(
                metrics = setOf(StepsRecord.COUNT_TOTAL),
                timeRangeFilter = TimeRangeFilter.between(localToday, now),
            ))[StepsRecord.COUNT_TOTAL]?.coerceAtMost(Int.MAX_VALUE.toLong())?.toInt()
        }
        val spO2 = permitted(HealthPermission.getReadPermission(OxygenSaturationRecord::class)) {
            records(c, OxygenSaturationRecord::class, now.minus(6, ChronoUnit.HOURS), now)
                .maxByOrNull { it.time }?.percentage?.value?.toFloat()
        }
        val sleep = permitted(HealthPermission.getReadPermission(SleepSessionRecord::class)) {
            val overnightStart = LocalDate.now().minusDays(1).atTime(18, 0)
                .atZone(ZoneId.systemDefault()).toInstant()
            records(c, SleepSessionRecord::class, overnightStart, now)
                .maxByOrNull { it.endTime }?.let {
                    java.time.Duration.between(it.startTime, it.endTime).toMillis() / 3_600_000f
                }
        }
        // Recheck permissions after reading, since the OS can revoke them at any time.
        val current = c.permissionController.getGrantedPermissions().intersect(READ_PERMISSIONS)
        if (current != granted) throw SecurityException("Health permissions changed. Refresh to continue.")
        emit(WearableSnapshot(heartRateBpm = heartRate, stepCount = steps, spO2Percent = spO2,
            sleepHours = sleep, hrvRmssd = hrv, isConnected = true))
    }
}

data class WearableSnapshot(
    val heartRateBpm: Int? = null,
    val stepCount: Int? = null,
    val spO2Percent: Float? = null,
    val sleepHours: Float? = null,
    val hrvRmssd: Float? = null,
    val stressScore: Int? = null,
    val isConnected: Boolean = false,
)
