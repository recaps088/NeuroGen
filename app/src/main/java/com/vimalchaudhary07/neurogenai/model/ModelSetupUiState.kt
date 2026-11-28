package com.vimalchaudhary07.neurogenai.model

import com.vimalchaudhary07.neurogenai.llm.LlmModel

// ── Per-model download state ──────────────────────────────────────────────────

/**
 * Download state for a single model.
 * Each model has its own independent state — downloading one doesn't affect others.
 */
sealed class ModelDownloadState {
    /** No download in progress or queued. */
    data object Idle : ModelDownloadState()

    /** Download actively in progress. */
    data class Downloading(
        val percent: Int,
        val downloadedMb: Float,
        val totalMb: Float,
        /** Download speed in MB/s. */
        val speedMbps: Float = 0f,
        /** Estimated seconds remaining. */
        val etaSeconds: Int = 0,
    ) : ModelDownloadState()

    /** File written — verifying size/integrity. */
    data object Verifying : ModelDownloadState()

    /** Download succeeded and file is valid. */
    data object Completed : ModelDownloadState()

    /** Download was explicitly cancelled by the user. */
    data object Cancelled : ModelDownloadState()

    /**
     * Download failed. [reason] is a human-readable message.
     * [httpCode] is set for HTTP errors, null for network/IO errors.
     */
    data class Failed(
        val reason: String,
        val httpCode: Int? = null,
    ) : ModelDownloadState()
}

// Backwards-compat alias used in existing screens
typealias DownloadStateUi = ModelDownloadState

// ── Device profile ────────────────────────────────────────────────────────────

data class DeviceProfileUi(
    val totalRamMb: Int,
    val availableRamMb: Int,
    val cpuCoreCount: Int,
    val freeStorageMb: Int,
    val hardwareName: String,
    val isHighEndChip: Boolean,
    val ramDisplay: String = "${totalRamMb / 1024} GB RAM",
    val tierLabel: String = when {
        totalRamMb >= 12000 -> "Flagship"
        totalRamMb >= 8000  -> "High-End"
        totalRamMb >= 6000  -> "Mid-Range"
        else                -> "Entry-Level"
    },
    val supportedHardware: Boolean = true,
    val freeStorageDisplay: String = "${freeStorageMb / 1024} GB free",
)

// ── Model selection UI ────────────────────────────────────────────────────────

data class ModelSelectionUi(
    val model: LlmModel,
    val isRecommended: Boolean,
    val canRunOnDevice: Boolean,
    val hasEnoughStorage: Boolean,
    val warningMessage: String?,
    val id: String = model.id,
    val displayName: String = model.displayName,
    val developer: String = model.developer,
    val parameterCount: String = model.parameterCount,
    val diskSizeDisplay: String = "%.1f GB".format(model.diskSizeMb / 1024f),
    val ramRequiredDisplay: String = "${model.ramRequiredMb / 1024} GB RAM",
    val tokensPerSecond: String = model.tokensPerSecond,
    val qualityStars: Int = model.qualityRating,
    val personalityScore: String = model.personalityScore,
    val tier: String = model.tier.name,
    val isDownloaded: Boolean = false,
    val recommendationReason: String = model.recommendationReason,
)

// ── Top-level screen state ────────────────────────────────────────────────────

data class ModelSetupUiState(
    val deviceProfile: DeviceProfileUi? = null,
    val modelSelections: List<ModelSelectionUi> = emptyList(),
    val selectedModelId: String? = null,
    /** Per-model download states. Key = modelId. */
    val downloadStates: Map<String, ModelDownloadState> = emptyMap(),
    val activeModelId: String? = null,
    val downloadedModelIds: Set<String> = emptySet(),
    val isLoading: Boolean = true,
    /** Total bytes used by all downloaded models. */
    val totalStorageUsedMb: Long = 0L,
    val isActivating: Boolean = false,
    val activationError: String? = null,
    val isModelReady: Boolean = false,
) {
    /** Convenience: download state for a specific model. */
    fun downloadStateFor(modelId: String): ModelDownloadState =
        downloadStates[modelId] ?: ModelDownloadState.Idle

    /** True if any model is currently downloading. */
    val isAnyDownloadActive: Boolean
        get() = downloadStates.values.any { it is ModelDownloadState.Downloading || it is ModelDownloadState.Verifying }

    /** Convenience: the currently downloading model ID, if any. */
    val activeDownloadModelId: String?
        get() = downloadStates.entries.firstOrNull { it.value is ModelDownloadState.Downloading }?.key

    // Legacy compat for code still using downloadState (single-model)
    val downloadState: ModelDownloadState
        get() = downloadStates[selectedModelId] ?: ModelDownloadState.Idle
}
