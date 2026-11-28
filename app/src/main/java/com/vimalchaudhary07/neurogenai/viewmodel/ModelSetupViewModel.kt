package com.vimalchaudhary07.neurogenai.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.vimalchaudhary07.neurogenai.interfaces.IModelSetupViewModel
import com.vimalchaudhary07.neurogenai.llm.MODEL_CATALOGUE
import com.vimalchaudhary07.neurogenai.llm.MediaPipeLlmEngine
import com.vimalchaudhary07.neurogenai.llm.ModelDownloadManager
import com.vimalchaudhary07.neurogenai.llm.ModelRecommendationEngine
import com.vimalchaudhary07.neurogenai.model.ModelDownloadState
import com.vimalchaudhary07.neurogenai.model.ModelSetupUiState
import com.vimalchaudhary07.neurogenai.repository.UserProfileRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val TAG = "ModelSetupViewModel"

@HiltViewModel
class ModelSetupViewModel @Inject constructor(
    private val recommendationEngine: ModelRecommendationEngine,
    private val modelDownloadManager: ModelDownloadManager,
    private val llmEngine: MediaPipeLlmEngine,
    private val userProfileRepository: UserProfileRepository,
) : ViewModel(), IModelSetupViewModel {

    private val _uiState = MutableStateFlow(ModelSetupUiState())
    override val uiState: StateFlow<ModelSetupUiState> = _uiState.asStateFlow()

    /** Per-model download jobs — keyed by modelId. */
    private val downloadJobs = mutableMapOf<String, Job>()

    init {
        viewModelScope.launch {
            loadDeviceProfileInternal()
            _uiState.value.activeModelId?.let { setActiveModel(it) }
        }
        viewModelScope.launch {
            modelDownloadManager.downloadStates.collect { statesMap ->
                val downloaded = withContext(Dispatchers.IO) {
                    MODEL_CATALOGUE.filter { modelDownloadManager.isModelDownloaded(it) }.map { it.id }.toSet()
                }
                _uiState.update { current ->
                    current.copy(
                        downloadStates = statesMap,
                        downloadedModelIds = downloaded,
                        modelSelections = current.modelSelections.map { it.copy(isDownloaded = it.id in downloaded) },
                        totalStorageUsedMb = modelDownloadManager.totalStorageUsedMb(),
                    )
                }
            }
        }
    }

    // ── Device profile ────────────────────────────────────────────────────────

    override fun loadDeviceProfile() {
        viewModelScope.launch { loadDeviceProfileInternal() }
    }

    private suspend fun loadDeviceProfileInternal() = withContext(Dispatchers.IO) {
        val deviceProfile = recommendationEngine.getDeviceProfile()
        val selections = recommendationEngine.buildModelSelections(deviceProfile).map { selection ->
            selection.copy(isDownloaded = modelDownloadManager.isModelDownloaded(selection.model))
        }.filter { it.model.directDownload || it.isDownloaded }

        // Load persisted active model from profile
        val activeModelId = try {
            userProfileRepository.getOrCreateProfile()?.activeModelId?.takeIf { it.isNotBlank() }
        } catch (e: Exception) { null }

        // All model IDs that have a physical file on disk
        val downloadedIds = selections
            .filter { it.isDownloaded }
            .map { it.id }
            .toSet()

        _uiState.update { current ->
            current.copy(
                deviceProfile = deviceProfile,
                modelSelections = selections,
                selectedModelId = current.selectedModelId?.takeIf { id -> selections.any { it.id == id } } ?: selections.firstOrNull { it.isRecommended }?.id,
                activeModelId = current.activeModelId ?: activeModelId?.takeIf { it in downloadedIds },
                downloadedModelIds = downloadedIds,
                isLoading = false,
                totalStorageUsedMb = modelDownloadManager.totalStorageUsedMb(),
            )
        }

        Log.d(TAG, "MODEL_DEBUG: deviceProfile loaded | downloadedModels=$downloadedIds | activeModel=$activeModelId")
    }

    // ── Model selection ───────────────────────────────────────────────────────

    override fun selectModel(modelId: String) {
        _uiState.update { it.copy(selectedModelId = modelId) }
        Log.d(TAG, "MODEL_DEBUG: selectedModel=$modelId")
    }

    // ── Download ──────────────────────────────────────────────────────────────

    /**
     * Starts a download for [modelId] (or the current selectedModelId if null).
     * Only one download per model at a time. Does not limit concurrent downloads
     * across different models (per requirements).
     */
    override fun startDownload(modelId: String?) {
        val targetId = modelId ?: _uiState.value.selectedModelId ?: return
        val model = MODEL_CATALOGUE.firstOrNull { it.id == targetId } ?: return

        if (downloadJobs.values.any { it.isActive } || _uiState.value.isAnyDownloadActive || _uiState.value.isActivating) return
        val fresh = recommendationEngine.getDeviceProfile()
        val eligibility = recommendationEngine.getModelSelections(fresh).firstOrNull { it.id == targetId } ?: return
        if (!model.directDownload || !eligibility.canRunOnDevice || !eligibility.hasEnoughStorage) {
            _uiState.update { it.copy(activationError = eligibility.warningMessage ?: "Model unavailable for in-app download.") }
            loadDeviceProfile()
            return
        }
        _uiState.update { it.copy(activationError = null, selectedModelId = targetId) }

        // Don't start if already downloading this specific model
        val currentState = _uiState.value.downloadStateFor(targetId)
        if (currentState is ModelDownloadState.Downloading) {
            Log.w(TAG, "MODEL_DEBUG: Already downloading $targetId — ignoring duplicate request")
            return
        }

        // Don't re-download if already complete
        if (currentState is ModelDownloadState.Completed || modelDownloadManager.isModelDownloaded(model)) {
            Log.d(TAG, "MODEL_DEBUG: $targetId already downloaded — skipping")
            return
        }

        // Cancel any existing job for this model (e.g. retry after failure)
        downloadJobs[targetId]?.cancel()

        Log.d(TAG, "MODEL_DEBUG: downloadStarted | modelId=$targetId")

        downloadJobs[targetId] = viewModelScope.launch {
            try {
                modelDownloadManager.downloadModel(model)
                if (modelDownloadManager.isModelDownloaded(model) && _uiState.value.activeModelId == null) setActiveModel(targetId)
            } catch (e: CancellationException) {
                // Swallow — download manager already set state to Cancelled
                Log.d(TAG, "MODEL_DEBUG: downloadCancelled (job cancelled) | modelId=$targetId")
            } catch (e: Exception) {
                Log.e(TAG, "MODEL_DEBUG: download error | modelId=$targetId | ${e.message}")
            } finally {
                downloadJobs.remove(targetId)
                loadDeviceProfile()
            }
        }
    }

    /**
     * Cancels download for [modelId] (or current selectedModelId if null).
     * Stops: coroutine job + OkHttp TCP call + removes partial file.
     */
    override fun cancelDownload(modelId: String?) {
        val targetId = modelId ?: _uiState.value.selectedModelId ?: return
        Log.d(TAG, "MODEL_DEBUG: cancelDownload requested | modelId=$targetId")

        // 1. Cancel the OkHttp call via ModelDownloadManager
        modelDownloadManager.cancelDownload(targetId)
        // 2. Cancel the coroutine (triggers CancellationException in downloadModel)
        downloadJobs.remove(targetId)?.cancel()
    }

    // ── Model management ──────────────────────────────────────────────────────

    override fun importModel(uri: android.net.Uri, modelId: String?) {
        val id = modelId ?: _uiState.value.selectedModelId ?: MODEL_CATALOGUE.first().id
        val model = MODEL_CATALOGUE.firstOrNull { it.id == id } ?: return
        if (downloadJobs[id]?.isActive == true || _uiState.value.isActivating) return
        if (modelDownloadManager.isModelDownloaded(model)) {
            setActiveModel(id)
            return
        }
        downloadJobs[id] = viewModelScope.launch {
            try {
                modelDownloadManager.importModel(model, uri)
                if (modelDownloadManager.isModelDownloaded(model)) setActiveModel(id)
            } finally {
                downloadJobs.remove(id)
            }
        }
    }

    override fun setActiveModel(modelId: String) {
        if (_uiState.value.isActivating) return
        if (!modelDownloadManager.isModelDownloaded(modelId)) {
            _uiState.update { it.copy(activationError = "Download the model first.") }
            return
        }
        _uiState.update { it.copy(isActivating = true, activationError = null) }
        viewModelScope.launch {
            try {
                llmEngine.initialize(modelId)
                userProfileRepository.setActiveModel(modelId)
                _uiState.update { it.copy(activeModelId = modelId, isModelReady = true) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(activeModelId = null, isModelReady = false,
                        activationError = "Unable to activate model. Close other apps, try a smaller model, or delete and download again.")
                }
            } finally {
                _uiState.update { it.copy(isActivating = false) }
            }
        }
    }

    override fun deleteModel(modelId: String) {
        if (_uiState.value.isActivating || downloadJobs.values.any { it.isActive } || _uiState.value.isAnyDownloadActive) return
        if (!llmEngine.cancel()) {
            _uiState.update { it.copy(activationError = "The local AI is busy. Wait for the current response before removing models.") }
            return
        }
        if (_uiState.value.activeModelId == modelId) {
            viewModelScope.launch { userProfileRepository.setActiveModel("") }
        }
        // Cancel any active download first
        cancelDownload(modelId)
        modelDownloadManager.deleteModel(modelId)
        _uiState.update { current ->
            current.copy(
                downloadedModelIds = current.downloadedModelIds - modelId,
                activeModelId = current.activeModelId.takeUnless { it == modelId },
                isModelReady = current.isModelReady && current.activeModelId != modelId,
                modelSelections = current.modelSelections.map { selection ->
                    if (selection.id == modelId) selection.copy(isDownloaded = false) else selection
                },
                totalStorageUsedMb = modelDownloadManager.totalStorageUsedMb(),
            )
        }
        Log.d(TAG, "MODEL_DEBUG: model deleted | modelId=$modelId")
    }

    override fun deleteAllModels() {
        if (_uiState.value.isActivating || downloadJobs.values.any { it.isActive } || _uiState.value.isAnyDownloadActive) return
        if (!llmEngine.cancel()) {
            _uiState.update { it.copy(activationError = "The local AI is busy. Wait for the current response before removing models.") }
            return
        }
        viewModelScope.launch { userProfileRepository.setActiveModel("") }
        // Cancel all active downloads
        downloadJobs.keys.toList().forEach { cancelDownload(it) }
        modelDownloadManager.deleteAllModels()
        _uiState.update { current ->
            current.copy(
                downloadedModelIds = emptySet(),
                activeModelId = null,
                isModelReady = false,
                downloadStates = emptyMap(),
                modelSelections = current.modelSelections.map { it.copy(isDownloaded = false) },
                totalStorageUsedMb = 0L,
            )
        }
        Log.d(TAG, "MODEL_DEBUG: ALL models deleted")
    }

    override fun refreshDownloadedModels() {
        viewModelScope.launch(Dispatchers.IO) {
            val updatedSelections = _uiState.value.modelSelections.map { selection ->
                selection.copy(isDownloaded = modelDownloadManager.isModelDownloaded(selection.model))
            }
            _uiState.update { current ->
                current.copy(
                    modelSelections = updatedSelections,
                    downloadedModelIds = updatedSelections.filter { it.isDownloaded }.map { it.id }.toSet(),
                    totalStorageUsedMb = modelDownloadManager.totalStorageUsedMb(),
                )
            }
        }
    }
}
