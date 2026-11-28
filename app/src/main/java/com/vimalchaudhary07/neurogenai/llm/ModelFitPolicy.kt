package com.vimalchaudhary07.neurogenai.llm

import com.vimalchaudhary07.neurogenai.model.DeviceProfileUi

internal object ModelFitPolicy {
    const val STORAGE_RESERVE_MB = 512
    fun canRun(model: LlmModel, device: DeviceProfileUi): Boolean =
        device.supportedHardware && device.totalRamMb >= model.ramRequiredMb &&
            device.availableRamMb >= model.availableRamRequiredMb
    fun hasSpace(model: LlmModel, device: DeviceProfileUi): Boolean =
        device.freeStorageMb.toLong() >= model.maxDownloadBytes / (1024 * 1024) + STORAGE_RESERVE_MB + 1
    fun recommend(device: DeviceProfileUi): String? =
        MODEL_CATALOGUE.filter { it.directDownload && canRun(it, device) && hasSpace(it, device) }
            .maxByOrNull { it.qualityRating }?.id
    fun warning(model: LlmModel, device: DeviceProfileUi): String? = when {
        !device.supportedHardware -> "Requires a 64-bit ARM Android device."
        device.totalRamMb < model.ramRequiredMb -> "Estimated RAM requirement exceeds your phone's RAM."
        device.availableRamMb < model.availableRamRequiredMb -> "Not enough available RAM. Close other apps and refresh."
        !hasSpace(model, device) -> "Not enough free storage including installation reserve."
        else -> null
    }
}
