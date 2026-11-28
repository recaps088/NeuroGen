package com.vimalchaudhary07.neurogenai.speech

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

@Singleton
class SpeechToTextEngine @Inject constructor(
    @param:ApplicationContext private val context: Context,
) {
    sealed class SttState {
        data object Idle : SttState()
        data object Listening : SttState()
        data class PartialResult(val text: String, val amplitude: Float = 0f) : SttState()
        data class FinalResult(val text: String) : SttState()
        data class Error(val message: String) : SttState()
    }

    private val handler = Handler(Looper.getMainLooper())
    private var recognizer: SpeechRecognizer? = null
    private val _state = MutableStateFlow<SttState>(SttState.Idle)
    val state: StateFlow<SttState> = _state.asStateFlow()

    fun startListening() {
        cancelListening()
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            _state.value = SttState.Error("Microphone permission is required.")
            return
        }
        // EXTRA_PREFER_OFFLINE is not a guarantee. Never fall back to a network-capable recognizer.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            !SpeechRecognizer.isOnDeviceRecognitionAvailable(context)) {
            _state.value = SttState.Error("Offline speech recognition is unavailable. Please use text or install an on-device speech model.")
            return
        }
        try {
            val active = SpeechRecognizer.createOnDeviceSpeechRecognizer(context)
            recognizer = active
            _state.value = SttState.Listening
            active.setRecognitionListener(object : RecognitionListener {
                private fun current() = recognizer === active
                override fun onReadyForSpeech(params: Bundle?) {
                    if (current()) _state.value = SttState.Listening
                }
                override fun onBeginningOfSpeech() = Unit
                override fun onRmsChanged(rmsdB: Float) {
                    if (current()) _state.value = SttState.PartialResult(partialText(), rmsdB.coerceAtLeast(0f))
                }
                override fun onBufferReceived(buffer: ByteArray?) = Unit
                override fun onEndOfSpeech() = Unit
                override fun onError(error: Int) {
                    if (!current()) return
                    _state.value = SttState.Error("Offline recognition failed ($error). Check the installed language model or type instead.")
                    destroyRecognizer()
                }
                override fun onResults(results: Bundle?) {
                    if (!current()) return
                    _state.value = SttState.FinalResult(results.bestRecognitionResult())
                    destroyRecognizer()
                }
                override fun onPartialResults(partialResults: Bundle?) {
                    if (!current()) return
                    val partial = partialResults.bestRecognitionResult()
                    if (partial.isNotBlank()) _state.value = SttState.PartialResult(partial)
                }
                override fun onEvent(eventType: Int, params: Bundle?) = Unit
            })
            active.startListening(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            })
        } catch (_: Exception) {
            destroyRecognizer()
            _state.value = SttState.Error("Could not start offline speech recognition. Please type instead.")
        }
    }

    /** Stop recording but wait for final results instead of destroying the recognizer prematurely. */
    fun stopListening() {
        val active = recognizer ?: return
        try {
            active.stopListening()
            handler.postDelayed({
                if (recognizer === active) {
                    val partial = partialText()
                    destroyRecognizer()
                    _state.value = if (partial.isNotBlank()) SttState.FinalResult(partial)
                        else SttState.Error("No speech was recognized. Please try again.")
                }
            }, 8_000L)
        } catch (_: Exception) {
            cancelListening()
        }
    }

    fun cancelListening() {
        val active = recognizer
        recognizer = null
        try { active?.cancel() } finally { active?.destroy() }
        _state.value = SttState.Idle
    }

    private fun destroyRecognizer() {
        val active = recognizer
        recognizer = null
        active?.destroy()
    }

    private fun partialText(): String = (state.value as? SttState.PartialResult)?.text.orEmpty()
    private fun Bundle?.bestRecognitionResult(): String =
        this?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
}
