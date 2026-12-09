package com.example.audio

import android.content.Context
import android.speech.tts.TextToSpeech
import java.util.Locale

interface VoiceCoach {
    fun speakCue(text: String, flush: Boolean = true)
    fun speakCountdown(secondsLeft: Int)
    fun stop()
    fun release()
}

class VoiceCoachManager(context: Context) : VoiceCoach {

    private val appContext = context.applicationContext

    @Volatile
    private var tts: TextToSpeech? = null

    @Volatile
    private var isReady: Boolean = false

    @Volatile
    private var pendingCue: String? = null

    @Volatile
    private var released: Boolean = false

    init {
        initTts()
    }

    private fun initTts() {
        try {
            tts = TextToSpeech(appContext) { status ->
                if (released) {
                    try {
                        tts?.shutdown()
                    } catch (_: Throwable) {
                    }
                    tts = null
                    return@TextToSpeech
                }
                if (status == TextToSpeech.SUCCESS) {
                    try {
                        val engine = tts ?: run {
                            isReady = false
                            return@TextToSpeech
                        }
                        val langRes = engine.setLanguage(Locale.US)
                        if (langRes == TextToSpeech.LANG_MISSING_DATA || langRes == TextToSpeech.LANG_NOT_SUPPORTED) {
                            engine.setLanguage(Locale.getDefault())
                        }
                        engine.setPitch(1.0f)
                        engine.setSpeechRate(0.92f)
                        isReady = true
                        pendingCue?.let { queued ->
                            pendingCue = null
                            speakInternal(queued, flush = true, rate = 0.92f)
                        }
                    } catch (_: Throwable) {
                        isReady = false
                    }
                } else {
                    isReady = false
                }
            }
        } catch (_: Throwable) {
            tts = null
            isReady = false
        }
    }

    override fun speakCue(text: String, flush: Boolean) {
        if (released || text.isBlank()) return
        if (!isReady) {
            pendingCue = text
            return
        }
        speakInternal(text, flush = flush, rate = 0.92f)
    }

    override fun speakCountdown(secondsLeft: Int) {
        if (released || secondsLeft !in 1..10 || !isReady) return
        speakInternal(secondsLeft.toString(), flush = true, rate = 1.02f)
    }

    private fun speakInternal(text: String, flush: Boolean, rate: Float) {
        val engine = tts ?: return
        try {
            engine.setSpeechRate(rate)
            val mode = if (flush) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
            engine.speak(text, mode, null, "athletimer_cue_${System.nanoTime()}")
        } catch (_: Throwable) {
            // Voice guidance must never disrupt workout flow or timing accuracy
        }
    }

    override fun stop() {
        pendingCue = null
        try {
            tts?.stop()
        } catch (_: Throwable) {
        }
    }

    override fun release() {
        released = true
        pendingCue = null
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (_: Throwable) {
        } finally {
            tts = null
            isReady = false
        }
    }
}
