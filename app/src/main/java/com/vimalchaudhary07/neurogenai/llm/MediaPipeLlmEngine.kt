package com.vimalchaudhary07.neurogenai.llm

import android.content.Context
import com.google.mediapipe.tasks.genai.llminference.LlmInference
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.buffer
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

@Singleton
class MediaPipeLlmEngine @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val modelDownloadManager: ModelDownloadManager,
    private val recommendationEngine: ModelRecommendationEngine,
) {
    @Volatile private var llmInference: LlmInference? = null
    @Volatile private var loadedModelId: String? = null
    // Native inference owns this gate until its terminal callback, even if the UI stops collecting.
    private val nativeGate = Mutex()
    private val _isReady = MutableStateFlow(false)
    val isReady: StateFlow<Boolean> = _isReady.asStateFlow()
    private val _isGenerating = MutableStateFlow(false)
    val isGenerating: StateFlow<Boolean> = _isGenerating.asStateFlow()

    fun isReadyFor(modelId: String): Boolean = isReady.value && loadedModelId == modelId

    suspend fun initialize(modelId: String) = withContext(Dispatchers.IO) {
        nativeGate.withLock {
            if (isReadyFor(modelId)) return@withLock
            val model = MODEL_CATALOGUE.firstOrNull { it.id == modelId }
                ?: throw IllegalArgumentException("Unsupported model.")
            val file = File(context.filesDir, "models/$modelId.${model.fileExtension}")
            require(file.isFile) { "Model file is missing." }
            modelDownloadManager.verifyInstalledModel(model)
            val options = LlmInference.LlmInferenceOptions.builder()
                .setModelPath(file.absolutePath)
                .setMaxTokens(model.contextTokens)
                .build()
            try {
                closeIdleEngine()
                check(ModelFitPolicy.canRun(model, recommendationEngine.getDeviceProfile())) {
                    "Insufficient available memory or unsupported device."
                }
                llmInference = LlmInference.createFromOptions(context, options)
                loadedModelId = modelId
                _isReady.value = true
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _isReady.value = false
                throw LlmInitializationException(modelId, e)
            }
        }
    }

    fun generateStream(prompt: String): Flow<String> = callbackFlow {
        if (!nativeGate.tryLock()) {
            close(IllegalStateException("The local AI is still finishing another response. Try again shortly."))
            return@callbackFlow
        }
        val inference = llmInference
        if (inference == null) {
            nativeGate.unlock()
            close(IllegalStateException("Local model is not initialized."))
            return@callbackFlow
        }
        val submitted = AtomicBoolean(false)
        val completed = AtomicBoolean(false)
        val released = AtomicBoolean(false)
        fun releaseWhenFinished() {
            if (submitted.get() && completed.get() && released.compareAndSet(false, true)) {
                _isGenerating.value = false
                nativeGate.unlock()
            }
        }
        _isGenerating.value = true
        try {
            val model = MODEL_CATALOGUE.firstOrNull { it.id == loadedModelId } ?: error("No active model.")
            val usablePrompt = PromptBudget.fit(prompt, model.contextTokens - 256) { inference.sizeInTokens(it) }
            inference.generateResponseAsync(usablePrompt) { partial, done ->
                if (partial.isNotEmpty()) trySend(partial)
                if (done) {
                    completed.set(true)
                    releaseWhenFinished()
                    close()
                }
            }
        } catch (e: Exception) {
            completed.set(true)
            close(e)
        } finally {
            submitted.set(true)
            releaseWhenFinished()
        }
        // Stopping collection discards subsequent tokens. Do not close a busy native engine.
        awaitClose { }
    }.buffer(Channel.UNLIMITED).flowOn(Dispatchers.IO)

    /** Unload only while idle. False means callers must not delete the model yet. */
    fun cancel(): Boolean {
        if (!nativeGate.tryLock()) return false
        return try {
            closeIdleEngine()
            true
        } catch (_: Exception) {
            false
        } finally { nativeGate.unlock() }
    }

    private fun closeIdleEngine() {
        val old = llmInference
        _isReady.value = false
        llmInference = null
        loadedModelId = null
        old?.close()
    }

}

class LlmInitializationException(modelId: String, cause: Throwable) :
    RuntimeException("Unable to initialize MediaPipe LLM engine for model '$modelId'.", cause)
