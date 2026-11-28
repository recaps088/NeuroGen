package com.vimalchaudhary07.neurogenai.interfaces

import com.vimalchaudhary07.neurogenai.model.ModelSetupUiState
import kotlinx.coroutines.flow.StateFlow

interface IModelSetupViewModel {
    val uiState: StateFlow<ModelSetupUiState>

    fun loadDeviceProfile()
    fun selectModel(modelId: String)

    // ── Download lifecycle ─────────────────────────────────────────────────────
    fun startDownload(modelId: String? = null)
    fun cancelDownload(modelId: String? = null)
    fun importModel(uri: android.net.Uri, modelId: String? = null)

    // ── Model management ───────────────────────────────────────────────────────
    fun setActiveModel(modelId: String)
    fun deleteModel(modelId: String)
    fun deleteAllModels()
    fun refreshDownloadedModels()
}
