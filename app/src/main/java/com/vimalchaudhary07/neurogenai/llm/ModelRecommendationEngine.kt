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
            supportedHardware = android.os.Process.is64Bit() && Build.SUPPORTED_ABIS.contains("arm64-v8a"),
        )
    }

    fun getRecommendedModelId(device: DeviceProfileUi): String? = ModelFitPolicy.recommend(device)
    fun buildModelSelections(device: DeviceProfileUi): List<ModelSelectionUi> = getModelSelections(device)
    fun getModelSelections(device: DeviceProfileUi): List<ModelSelectionUi> {
        val recommendedId = getRecommendedModelId(device)
        return MODEL_CATALOGUE.sortedBy { it.qualityRating }.map { model ->
            ModelSelectionUi(model, model.id == recommendedId,
                ModelFitPolicy.canRun(model, device), ModelFitPolicy.hasSpace(model, device),
                ModelFitPolicy.warning(model, device))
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
