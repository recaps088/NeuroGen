package com.vimalchaudhary07.neurogenai.llm

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import com.vimalchaudhary07.neurogenai.model.DeviceProfileUi
import com.vimalchaudhary07.neurogenai.model.ModelSelectionUi
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToInt

@Singleton
class ModelRecommendationEngine @Inject constructor(
    @param:ApplicationContext private val context: Context,
) {
    fun getDeviceProfile(): DeviceProfileUi {
        val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memoryInfo = ActivityManager.MemoryInfo()
        activityManager.getMemoryInfo(memoryInfo)
        val freeStorageMb = File(context.filesDir.absolutePath).usableSpace / BYTES_PER_MB

        return DeviceProfileUi(
            totalRamMb = (memoryInfo.totalMem / BYTES_PER_MB).toInt(),
            availableRamMb = (memoryInfo.availMem / BYTES_PER_MB).toInt(),
            cpuCoreCount = Runtime.getRuntime().availableProcessors(),
            freeStorageMb = freeStorageMb.toInt(),
            hardwareName = listOfNotNull(
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) Build.SOC_MODEL else null,
                Build.HARDWARE,
            )
                .distinct()
                .joinToString(separator = " / ")
                .ifBlank { "Unknown" },
            isHighEndChip = isHighEndChip(),
        )
    }

    fun getRecommendedModelId(device: DeviceProfileUi): String =
        MODEL_CATALOGUE.first().id

    fun buildModelSelections(device: DeviceProfileUi): List<ModelSelectionUi> = getModelSelections(device)

    fun getModelSelections(device: DeviceProfileUi): List<ModelSelectionUi> {
        val recommendedId = getRecommendedModelId(device)
        val softRamLimitMb = (device.totalRamMb * 0.85).roundToInt()

        return MODEL_CATALOGUE
            .sortedWith(compareByDescending<LlmModel> { it.qualityRating }.thenBy { it.diskSizeMb })
            .map { model ->
                ModelSelectionUi(
                    model = model,
                    isRecommended = model.id == recommendedId,
                    canRunOnDevice = model.ramRequiredMb <= softRamLimitMb,
                    hasEnoughStorage = model.diskSizeMb <= device.freeStorageMb,
                    warningMessage = when {
                        model.ramRequiredMb > softRamLimitMb ->
                            "Needs ${model.ramRequiredMb / 1024}GB RAM, your device has ${device.totalRamMb / 1024}GB. May run slowly."
                        model.diskSizeMb > device.freeStorageMb ->
                            "Needs ${model.diskSizeMb / 1024}GB storage. You have ${device.freeStorageMb / 1024}GB free."
                        else -> null
                    },
                )
            }
    }

    private fun isHighEndChip(): Boolean {
        val socModel = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) Build.SOC_MODEL else null
        val haystack = listOfNotNull(socModel, Build.HARDWARE, Build.BOARD)
            .joinToString(separator = " ")
            .lowercase()
        return HIGH_END_CHIP_MARKERS.any { marker -> haystack.contains(marker) }
    }

    private companion object {
        const val BYTES_PER_MB = 1024L * 1024L
        val HIGH_END_CHIP_MARKERS = listOf(
            "sm8",
            "snapdragon 8",
            "tensor",
            "dimensity 9",
            "exynos 24",
        )
    }
}
