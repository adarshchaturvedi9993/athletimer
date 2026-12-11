package com.luckydev.athletimer.audio

import android.content.Context
import android.speech.tts.TextToSpeech
import com.luckydev.athletimer.util.AthletimerLog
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
                    } catch (t: Throwable) {
                        AthletimerLog.w("VoiceCoach", "Failed shutting down TTS after early release", t)
                    }
                    tts = null
                    return@TextToSpeech
                }
                if (status == TextToSpeech.SUCCESS) {
                    try {
                        val engine = tts
                        val langRes = engine?.setLanguage(Locale.US)
                        if (langRes == TextToSpeech.LANG_MISSING_DATA || langRes == TextToSpeech.LANG_NOT_SUPPORTED) {
                            engine?.setLanguage(Locale.getDefault())
                        }
                        engine?.setPitch(1.0f)
                        engine?.setSpeechRate(0.92f)
                        isReady = true
                        pendingCue?.let { queued ->
                            pendingCue = null
                            speakInternal(queued, flush = true, rate = 0.92f)
                        }
                    } catch (t: Throwable) {
                        AthletimerLog.w("VoiceCoach", "Failed configuring TTS voice engine", t)
                        isReady = false
                    }
                } else {
                    isReady = false
                }
            }
        } catch (t: Throwable) {
            AthletimerLog.w("VoiceCoach", "Failed initializing TextToSpeech engine", t)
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
        } catch (t: Throwable) {
            AthletimerLog.w("VoiceCoach", "Failed speaking TTS cue", t)
        }
    }

    override fun stop() {
        pendingCue = null
        try {
            tts?.stop()
        } catch (t: Throwable) {
            AthletimerLog.w("VoiceCoach", "Failed stopping TTS playback", t)
        }
    }

    override fun release() {
        released = true
        pendingCue = null
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (t: Throwable) {
            AthletimerLog.w("VoiceCoach", "Failed releasing TTS engine", t)
        } finally {
            tts = null
            isReady = false
        }
    }
}
