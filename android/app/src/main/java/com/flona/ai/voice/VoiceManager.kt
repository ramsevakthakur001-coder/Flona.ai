package com.flona.ai.voice

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID

/** Text-to-speech. Picks Hindi or Indian English per reply and honours speed and voice settings. */
object VoiceManager {
    private var tts: TextToSpeech? = null
    private var ready = false
    private var selectedVoice: String = ""

    private val _speaking = MutableStateFlow(false)
    val speaking: StateFlow<Boolean> = _speaking.asStateFlow()

    fun init(context: Context) {
        if (tts != null) return
        tts = TextToSpeech(context.applicationContext) { status ->
            ready = status == TextToSpeech.SUCCESS
            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) { _speaking.value = true }
                override fun onDone(utteranceId: String?) { _speaking.value = false }
                override fun onError(utteranceId: String?) { _speaking.value = false }
            })
        }
    }

    /** Female-leaning offline voices in English and Hindi. Gender labels vary by engine, so the user can pick. */
    fun voiceNames(): List<String> = tts?.voices.orEmpty()
        .filter { !it.isNetworkConnectionRequired && (it.locale.language == "en" || it.locale.language == "hi") }
        .map { it.name }
        .sorted()

    fun setVoice(name: String) { selectedVoice = name }

    fun speak(text: String, rate: Float = 1f) {
        val engine = tts ?: return
        if (!ready || text.isBlank()) return
        val hindi = text.any { it in '\u0900'..'\u097F' }
        engine.language = if (hindi) Locale("hi", "IN") else Locale("en", "IN")
        engine.setSpeechRate(rate)
        val voices = engine.voices.orEmpty()
        val voice = voices.firstOrNull { it.name == selectedVoice }
            ?: voices.firstOrNull { it.name.contains("female", ignoreCase = true) && it.locale.language == engine.language.language }
        voice?.let { engine.voice = it }
        engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, UUID.randomUUID().toString())
    }

    fun stop() {
        tts?.stop()
        _speaking.value = false
    }
}
