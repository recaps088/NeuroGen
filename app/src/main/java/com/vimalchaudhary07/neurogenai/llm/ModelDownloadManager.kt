package com.vimalchaudhary07.neurogenai.llm

import android.content.Context
import android.os.StatFs
import android.util.Log
import com.vimalchaudhary07.neurogenai.model.ModelDownloadState
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.max
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

private const val TAG = "ModelDownloadManager"

/**
 * Production-grade model download manager.
 *
 * KEY FIXES vs the previous implementation:
 * 1. Uses OkHttp — its [okhttp3.Call.cancel] stops the in-flight HTTP request immediately.
 *    The old HttpURLConnection.read() blocks even after the coroutine is cancelled.
 * 2. Per-model [ModelDownloadState] map — each model has independent state.
 * 3. Cancel removes the partial file to avoid corrupted models.
 * 4. Checks [kotlinx.coroutines.isActive] in the read loop — exits immediately on cancel.
 * 5. Meaningful error messages for 401, 403, 404, storage-full, HTML response.
 * 6. Speed + ETA calculation for the UI.
 */
@Singleton
class ModelDownloadManager @Inject constructor(
    @param:ApplicationContext private val context: Context,
) {
    // ── State ─────────────────────────────────────────────────────────────────

    private val _downloadStates = MutableStateFlow<Map<String, ModelDownloadState>>(emptyMap())
    val downloadStates: StateFlow<Map<String, ModelDownloadState>> = _downloadStates.asStateFlow()

    // Active OkHttp Calls — keyed by modelId so we can cancel individual ones
    private val activeCalls = mutableMapOf<String, okhttp3.Call>()

    // ── OkHttp client ─────────────────────────────────────────────────────────

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(false)
        .addInterceptor { chain ->
            // HuggingFace /resolve/ URLs may redirect to CDN — follow them
            val original = chain.request()
            val response = chain.proceed(original)
            Log.d(TAG, "MODEL_DEBUG: HTTP ${response.code} for ${original.url}")
            response
        }
        .build()

    // ── Download ──────────────────────────────────────────────────────────────

    /**
     * Downloads [model] and emits progress to [downloadStates].
     *
     * Must be called from a coroutine that can be cancelled.
     * Cancel the coroutine (or call [cancelDownload]) to stop the download immediately.
     *
     * @throws CancellationException when the coroutine is cancelled (re-thrown after cleanup)
     */
    suspend fun downloadModel(model: LlmModel): Unit = withContext(Dispatchers.IO) {
        val modelId = model.id
        if (!model.directDownload || model.expectedSha256 == null) {
            setDownloadState(modelId, ModelDownloadState.Failed("This package is not available for account-free download."))
            return@withContext
        }
        val destFile = modelFile(model)
        destFile.parentFile?.mkdirs()

        Log.d(TAG, "MODEL_DEBUG: downloadStarted | modelId=$modelId | url=${model.downloadUrl} | destPath=${destFile.absolutePath}")

        // Pre-flight: check available storage
        val requiredBytes = model.maxDownloadBytes
        val freeBytes = freeStorageBytes()
        if (freeBytes < requiredBytes + MIN_BUFFER_BYTES) {
            val msg = "Not enough storage. Need %.1f GB, have %.1f GB free.".format(
                requiredBytes / GB_FLOAT,
                freeBytes / GB_FLOAT,
            )
            Log.w(TAG, "MODEL_DEBUG: storageFull | $msg")
            setDownloadState(modelId, ModelDownloadState.Failed(msg))
            return@withContext
        }

        setDownloadState(modelId, ModelDownloadState.Downloading(0, 0f, model.diskSizeMb.toFloat()))

        val request = Request.Builder()
            .url(model.downloadUrl)
            .header("User-Agent", "NeuroGenAI/1.0 Android")
            .build()

        val call = okHttpClient.newCall(request)
        synchronized(activeCalls) { activeCalls[modelId] = call }

        try {
            call.execute().use { response ->
            val httpCode = response.code

            Log.d(TAG, "MODEL_DEBUG: httpErrorCode=$httpCode | modelId=$modelId")

            if (!response.isSuccessful) {
                val errorMsg = when (httpCode) {
                    401, 403 -> "The public model endpoint refused access. Try another model."
                    404 -> "Model file not found (HTTP 404). The download URL may have changed."
                    429 -> "Too many requests (HTTP 429). Please wait a minute and try again."
                    503 -> "HuggingFace servers are temporarily unavailable. Try again later."
                    else -> "Download failed (HTTP $httpCode). Please check your internet connection."
                }
                setDownloadState(modelId, ModelDownloadState.Failed(errorMsg, httpCode))
                return@withContext
            }

            // Detect HTML redirect-to-login page
            val contentType = response.header("Content-Type", "").orEmpty().lowercase()
            if (contentType.contains("text/html")) {
                val msg = "Download URL returned a web page instead of a model file. " +
                    "This model may require authentication."
                Log.w(TAG, "MODEL_DEBUG: htmlResponse | $msg")
                setDownloadState(modelId, ModelDownloadState.Failed(msg, 200))
                return@withContext
            }

            val body = response.body ?: run {
                setDownloadState(modelId, ModelDownloadState.Failed("Server returned an empty response."))
                return@withContext
            }

            val totalBytes = body.contentLength().takeIf { it > 0L }
                ?: (model.diskSizeMb * BYTES_PER_MB)

            var downloadedBytes = 0L
            val startTimeMs = System.currentTimeMillis()
            var lastProgressUpdateMs = startTimeMs

            // Write to a temp file first — avoids leaving a corrupt model file on cancel
            val tempFile = File(destFile.path + ".part")
            try {
                body.byteStream().use { inputStream ->
                    tempFile.outputStream().use { outputStream ->
                        val buffer = ByteArray(BUFFER_SIZE)
                        while (true) {
                            // Check coroutine cancellation on every chunk — this is the correct pattern
                            currentCoroutineContext().ensureActive()

                            val bytesRead = inputStream.read(buffer)
                            if (bytesRead == -1) break
                            outputStream.write(buffer, 0, bytesRead)
                            downloadedBytes += bytesRead
                            if (downloadedBytes > model.maxDownloadBytes) throw IOException("Unexpected model size.")

                            val nowMs = System.currentTimeMillis()
                            if (nowMs - lastProgressUpdateMs >= PROGRESS_UPDATE_INTERVAL_MS) {
                                lastProgressUpdateMs = nowMs
                                val elapsedSec = max(1L, (nowMs - startTimeMs) / 1000L)
                                val speedMbps = (downloadedBytes / BYTES_PER_MB.toFloat()) / elapsedSec
                                val remainingBytes = totalBytes - downloadedBytes
                                val etaSec = if (speedMbps > 0f) (remainingBytes / BYTES_PER_MB / speedMbps).toInt() else 0
                                val pct = ((downloadedBytes * 100) / totalBytes).toInt().coerceIn(0, 99)

                                Log.d(TAG, "MODEL_DEBUG: downloadProgress | $modelId | $pct% | ${downloadedBytes / BYTES_PER_MB}MB/${totalBytes / BYTES_PER_MB}MB | ${speedMbps}MB/s")

                                setDownloadState(
                                    modelId,
                                    ModelDownloadState.Downloading(
                                        percent = pct,
                                        downloadedMb = downloadedBytes / BYTES_PER_MB.toFloat(),
                                        totalMb = totalBytes / BYTES_PER_MB.toFloat(),
                                        speedMbps = speedMbps,
                                        etaSeconds = etaSec,
                                    ),
                                )
                            }
                        }
                    }
                }

                setDownloadState(modelId, ModelDownloadState.Verifying)
                val advertised = body.contentLength()
                check(advertised < 0 || downloadedBytes == advertised) { "Incomplete download." }
                installVerified(model, tempFile, destFile)

                Log.d(TAG, "MODEL_DEBUG: downloadCompleted | modelId=$modelId | storagePath=${destFile.absolutePath} | size=${destFile.length() / BYTES_PER_MB}MB")
                setDownloadState(modelId, ModelDownloadState.Completed)
            } catch (e: CancellationException) {
                // Always runs, even after CancellationException
                withContext(NonCancellable) {
                    Log.d(TAG, "MODEL_DEBUG: downloadCancelled | modelId=$modelId | cleaning up partial file")
                    tempFile.delete()
                    setDownloadState(modelId, ModelDownloadState.Cancelled)
                }
                throw e
            } finally {
                tempFile.delete()
            }
            }
        } catch (e: CancellationException) {
            // Cancel the OkHttp call so the in-flight TCP connection closes immediately
            synchronized(activeCalls) { activeCalls.remove(modelId) }?.cancel()
            throw e
        } catch (e: IOException) {
            if (call.isCanceled()) {
                setDownloadState(modelId, ModelDownloadState.Cancelled)
                return@withContext
            }
            val msg = when {
                e.message?.contains("ENOSPC") == true -> "Storage full — free up space and try again."
                e.message?.contains("timeout") == true -> "Download timed out. Check your internet connection."
                e.message?.contains("Unable to resolve") == true -> "No internet connection."
                else -> "Network error: ${e.message ?: "unknown"}"
            }
            Log.e(TAG, "MODEL_DEBUG: downloadFailed | modelId=$modelId | error=$msg")
            setDownloadState(modelId, ModelDownloadState.Failed(msg))
        } catch (_: Exception) {
            setDownloadState(modelId, ModelDownloadState.Failed("Model verification failed. Download the official package again."))
        } finally {
            synchronized(activeCalls) { activeCalls.remove(modelId) }
        }
    }

    /** Import a user-authorized local model; never send the URI or file over the network. */
    suspend fun importModel(model: LlmModel, uri: android.net.Uri) = withContext(Dispatchers.IO) {
        val dest = modelFile(model)
        val temp = File(dest.path + ".part")
        dest.parentFile?.mkdirs()
        try {
            setDownloadState(model.id, ModelDownloadState.Downloading(0, 0f, model.diskSizeMb.toFloat()))
            val input = context.contentResolver.openInputStream(uri)
                ?: throw IOException("Unable to read the selected file.")
            input.use { source ->
                temp.outputStream().use { output ->
                    val buffer = ByteArray(BUFFER_SIZE)
                    var total = 0L
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val count = source.read(buffer)
                        if (count < 0) break
                        output.write(buffer, 0, count)
                        total += count
                        if (total > model.maxDownloadBytes) throw IOException("Unexpected model size.")
                        setDownloadState(model.id, ModelDownloadState.Downloading(
                            ((total * 100) / (model.diskSizeMb * BYTES_PER_MB)).toInt().coerceIn(0, 99),
                            total / BYTES_PER_MB.toFloat(), model.diskSizeMb.toFloat()))
                    }
                }
            }
            setDownloadState(model.id, ModelDownloadState.Verifying)
            installVerified(model, temp, dest)
            setDownloadState(model.id, ModelDownloadState.Completed)
        } catch (e: CancellationException) {
            setDownloadState(model.id, ModelDownloadState.Cancelled)
            throw e
        } catch (e: Exception) {
            setDownloadState(model.id, ModelDownloadState.Failed(e.message ?: "Model import failed."))
        } finally {
            temp.delete()
        }
    }

    private fun digestFile(file: File) = File(file.path + ".sha256")

    private suspend fun installVerified(model: LlmModel, temp: File, dest: File) {
        val coroutine = currentCoroutineContext()
        check(model.fileExtension == "task") { "Unsupported model package." }
        check(temp.length() in 100_000_000L..model.maxDownloadBytes) { "Unexpected model size." }
        java.util.zip.ZipFile(temp).use { archive ->
            check(archive.entries().hasMoreElements()) { "Empty model bundle." }
        }
        val digest = temp.inputStream().use { ModelIntegrity.sha256(it) { coroutine.ensureActive() } }
        model.expectedSha256?.let { expected ->
            check(digest == expected) { "Model checksum differs from the published package." }
        }
        coroutine.ensureActive()
        // Do not publish a half-copied model. Both files are on the same filesystem.
        val receipt = digestFile(dest)
        val temporaryReceipt = File(receipt.path + ".part")
        try {
            temporaryReceipt.writeText(digest)
            check(!dest.exists()) { "Remove the previous model before replacing it." }
            check(temp.renameTo(dest)) { "Could not install the model." }
            if (!temporaryReceipt.renameTo(receipt)) {
                dest.delete()
                error("Could not store the integrity receipt.")
            }
        } finally {
            temporaryReceipt.delete()
        }
    }

    /** Previously installed models must be reimported once to establish a local receipt. */
    suspend fun verifyInstalledModel(model: LlmModel) = withContext(Dispatchers.IO) {
        val file = modelFile(model)
        val receipt = digestFile(file)
        check(receipt.isFile && receipt.length() == 64L) { "Model needs a fresh import to establish its integrity receipt." }
        val coroutine = currentCoroutineContext()
        val expected = model.expectedSha256 ?: receipt.readText()
        check(receipt.readText() == expected && ModelIntegrity.matches(file, expected) { coroutine.ensureActive() }) {
            "Installed model has changed or is corrupted. Remove it and import the official package again."
        }
    }

    // ── Cancel ────────────────────────────────────────────────────────────────

    /**
     * Immediately cancels an active download for [modelId].
     * - Cancels the OkHttp call (stops TCP connection immediately)
     * - Partial .part file is deleted by the download loop's NonCancellable block
     * - Sets state to [ModelDownloadState.Cancelled]
     */
    fun cancelDownload(modelId: String) {
        Log.d(TAG, "MODEL_DEBUG: downloadCancelled (external) | modelId=$modelId")
        synchronized(activeCalls) { activeCalls.remove(modelId) }?.cancel()
        setDownloadState(modelId, ModelDownloadState.Cancelled)
        // Also clean up partial file synchronously
        val model = MODEL_CATALOGUE.firstOrNull { it.id == modelId }
        val partFile = model?.let { File(modelFile(it).path + ".part") }
        // The active coroutine owns its temp file and deletes it in cleanup.
        if (partFile != null && !synchronized(activeCalls) { activeCalls.containsKey(modelId) }) {
            // Do not remove it here while an import may still hold the file open.
        }
    }

    // ── Query ─────────────────────────────────────────────────────────────────

    fun isModelDownloaded(model: LlmModel): Boolean = modelFile(model).exists()

    fun isModelDownloaded(modelId: String): Boolean {
        val model = MODEL_CATALOGUE.firstOrNull { m -> m.id == modelId }
            ?: return false
        return modelFile(model).exists()
    }

    /** Returns the storage file for [model] using its correct extension. */
    fun modelFile(model: LlmModel): File =
        File(context.filesDir, "models/${model.id}.${model.fileExtension}")

    /** Total MB used by all downloaded model files. */
    fun totalStorageUsedMb(): Long {
        val modelsDir = File(context.filesDir, "models")
        if (!modelsDir.exists()) return 0L
        return modelsDir.walkTopDown()
            .filter { it.isFile && !it.name.endsWith(".part") }
            .sumOf { it.length() } / BYTES_PER_MB
    }

    /** Deletes a downloaded model file. */
    fun deleteModel(modelId: String) {
        val model = MODEL_CATALOGUE.firstOrNull { m -> m.id == modelId }
        if (model != null) {
            val file = modelFile(model)
            file.delete()
            digestFile(file).delete()
            Log.d(TAG, "MODEL_DEBUG: model deleted | modelId=$modelId")
        } else {
            // Legacy fallback for old .bin files
            File(context.filesDir, "models/$modelId.bin").delete()
        }
        // Clear any stale download state
        _downloadStates.update { it - modelId }
    }

    /** Deletes ALL downloaded model files. */
    fun deleteAllModels() {
        File(context.filesDir, "models").deleteRecursively()
        _downloadStates.value = emptyMap()
        Log.d(TAG, "MODEL_DEBUG: ALL models deleted")
    }

    fun resetStateToIdle(modelId: String) {
        setDownloadState(modelId, ModelDownloadState.Idle)
    }

    // ── Private helpers ───────────────────────────────────────────────────────

    private fun setDownloadState(modelId: String, state: ModelDownloadState) {
        _downloadStates.update { current -> current + (modelId to state) }
    }

    private fun freeStorageBytes(): Long {
        return try {
            val stat = StatFs(context.filesDir.absolutePath)
            stat.availableBlocksLong * stat.blockSizeLong
        } catch (e: Exception) {
            0L
        }
    }

    companion object {
        private const val BUFFER_SIZE                 = 64 * 1024        // 64 KB
        private const val BYTES_PER_MB                = 1024L * 1024L
        private const val GB_FLOAT                    = 1024f * 1024f * 1024f
        private const val MIN_BUFFER_BYTES            = 512L * 1024L * 1024L   // 50 MB safety buffer
        private const val PROGRESS_UPDATE_INTERVAL_MS = 500L                   // update UI every 500ms
    }
}
