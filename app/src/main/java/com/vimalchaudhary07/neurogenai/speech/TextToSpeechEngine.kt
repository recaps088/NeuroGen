package com.vimalchaudhary07.neurogenai.speech

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.Locale
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

@Singleton
class TextToSpeechEngine @Inject constructor(
    @param:ApplicationContext private val context: Context,
) {
    data class PlaybackState(val isSpeaking: Boolean = false, val errorMessage: String? = null)
    private val handler = Handler(Looper.getMainLooper())
    private var tts: TextToSpeech? = null
    private var ready = false
    private var pendingText: String? = null
    @Volatile private var activeUtterance: String? = null
    private var speechRate = 1f
    private val _state = MutableStateFlow(PlaybackState())
    val state = _state.asStateFlow()

    fun init() {
        if (tts != null) return
        tts = TextToSpeech(context) { status ->
            handler.post {
                val engine = tts ?: return@post
                if (status != TextToSpeech.SUCCESS) {
                    fail("Offline text-to-speech could not be initialized.")
                    return@post
                }
                val voices = engine.voices.orEmpty().filter { !it.isNetworkConnectionRequired }
                val locale = Locale.getDefault()
                val selected = voices.firstOrNull { it.locale == locale }
                    ?: voices.firstOrNull { it.locale.language == locale.language }
                if (selected == null || engine.setVoice(selected) != TextToSpeech.SUCCESS) {
                    fail("No offline voice is installed for your language.")
                    return@post
                }
                engine.setSpeechRate(speechRate)
                engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) = Unit
                    override fun onDone(utteranceId: String?) { finish(utteranceId, null) }
                    @Deprecated("Deprecated in Android")
                    override fun onError(utteranceId: String?) { finish(utteranceId, "Offline speech playback failed.") }
                    override fun onError(utteranceId: String?, errorCode: Int) {
                        finish(utteranceId, "Offline speech playback failed ($errorCode).")
                    }
                })
                ready = true
                pendingText?.let { play(it) }
                pendingText = null
            }
        }
    }

    fun speak(text: String) {
        if (text.isBlank()) return
        pendingText = text
        _state.value = PlaybackState(isSpeaking = true)
        if (ready) {
            play(text)
            pendingText = null
        } else {
            if (tts != null && !ready && _state.value.errorMessage != null) shutdown()
            init()
        }
    }

    private fun play(text: String) {
        val engine = tts ?: return fail("Offline speech is unavailable.")
        // A provider must explicitly advertise a local voice. Never select a network voice.
        if (engine.voice?.isNetworkConnectionRequired != false) return fail("Offline voice is unavailable.")
        val id = UUID.randomUUID().toString()
        activeUtterance = id
        val result = engine.speak(text.take(TextToSpeech.getMaxSpeechInputLength()), TextToSpeech.QUEUE_FLUSH, null, id)
        if (result != TextToSpeech.SUCCESS) finish(id, "Offline speech playback failed.")
    }

    private fun finish(id: String?, error: String?) {
        if (id != activeUtterance) return
        activeUtterance = null
        _state.value = PlaybackState(errorMessage = error)
    }

    private fun fail(message: String) {
        pendingText = null
        activeUtterance = null
        ready = false
        tts?.shutdown()
        tts = null
        _state.value = PlaybackState(errorMessage = message)
    }

    fun stop() {
        pendingText = null
        activeUtterance = null
        tts?.stop()
        _state.value = PlaybackState()
    }

    fun setSpeed(rate: Float) {
        speechRate = rate.coerceIn(0.75f, 1.5f)
        if (ready) tts?.setSpeechRate(speechRate)
    }

    fun shutdown() {
        stop()
        tts?.shutdown()
        tts = null
        ready = false
    }
}
