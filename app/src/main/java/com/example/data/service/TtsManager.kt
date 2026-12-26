package com.example.data.service

import android.content.Context
import android.speech.tts.TextToSpeech
import com.example.data.local.TtsAccent
import java.util.Locale

class TtsManager(context: Context) : TextToSpeech.OnInitListener {
    private var tts: TextToSpeech? = TextToSpeech(context.applicationContext, this)
    private var isReady: Boolean = false

    override fun onInit(status: Int) {
        isReady = status == TextToSpeech.SUCCESS
        if (isReady) {
            tts?.language = Locale.US
        }
    }

    fun speak(
        text: String,
        accent: TtsAccent = TtsAccent.US,
        speechRate: Float = 1.0f,
        pitch: Float = 1.0f
    ) {
        val cleaned = text.trim()
        if (!isReady || cleaned.isEmpty()) return
        val engine = tts ?: return
        val locale = Locale.forLanguageTag(accent.languageTag)
        val availability = engine.isLanguageAvailable(locale)
        if (availability >= TextToSpeech.LANG_AVAILABLE) {
            engine.language = locale
        } else {
            engine.language = Locale.US
        }
        engine.setSpeechRate(speechRate.coerceIn(0.4f, 1.8f))
        engine.setPitch(pitch.coerceIn(0.6f, 1.4f))
        engine.speak(cleaned, TextToSpeech.QUEUE_FLUSH, null, "vocabook_${System.currentTimeMillis()}")
    }

    fun stop() {
        tts?.stop()
    }

    fun shutdown() {
        tts?.stop()
        tts?.shutdown()
        tts = null
        isReady = false
    }
}
