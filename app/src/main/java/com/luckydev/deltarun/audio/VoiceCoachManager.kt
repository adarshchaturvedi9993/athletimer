package com.luckydev.deltarun.audio

import android.content.Context
import android.os.Bundle
import android.speech.tts.TextToSpeech
import com.luckydev.deltarun.util.DeltaRunLog
import java.util.Locale

interface VoiceCoach {
    fun isReady(): Boolean = true
    fun prepare() = Unit
    fun speakCue(text: String, flush: Boolean = true)
    fun speakSequenceCue(text: String, volumeGain: Float = 1.0f, flush: Boolean = true): Boolean = false
    fun speakCountdown(secondsLeft: Int)
    fun stop()
    fun release()
}

class VoiceCoachManager(context: Context) : VoiceCoach {

    private val appContext = context.applicationContext

    @Volatile
    private var tts: TextToSpeech? = null

    @Volatile
    private var isReadyFlag: Boolean = false

    @Volatile
    private var pendingCue: String? = null

    @Volatile
    private var released: Boolean = false

    @Volatile
    private var lastConfiguredLocale: Locale? = null

    init {
        initTts()
    }

    private fun resolveAppLocale(): Locale {
        val locales = appContext.resources.configuration.locales
        return if (!locales.isEmpty) locales[0] else Locale.getDefault()
    }

    private fun configureLanguage(engine: TextToSpeech?, force: Boolean = false) {
        engine ?: return
        val targetLocale = resolveAppLocale()
        if (!force && lastConfiguredLocale == targetLocale) return
        val langRes = engine.setLanguage(targetLocale)
        if (langRes == TextToSpeech.LANG_MISSING_DATA || langRes == TextToSpeech.LANG_NOT_SUPPORTED) {
            val fallbackRes = engine.setLanguage(Locale.US)
            if (fallbackRes == TextToSpeech.LANG_MISSING_DATA || fallbackRes == TextToSpeech.LANG_NOT_SUPPORTED) {
                engine.setLanguage(Locale.getDefault())
            }
        }
        lastConfiguredLocale = targetLocale
    }

    private fun initTts() {
        try {
            tts = TextToSpeech(appContext) { status ->
                if (released) {
                    try {
                        tts?.shutdown()
                    } catch (t: Throwable) {
                        DeltaRunLog.w("VoiceCoach", "Failed shutting down TTS after early release", t)
                    }
                    tts = null
                    return@TextToSpeech
                }
                if (status == TextToSpeech.SUCCESS) {
                    try {
                        val engine = tts
                        configureLanguage(engine, force = true)
                        engine?.setPitch(1.0f)
                        engine?.setSpeechRate(0.92f)
                        isReadyFlag = true
                        pendingCue?.let { queued ->
                            pendingCue = null
                            speakInternal(queued, flush = true, rate = 0.92f, volumeGain = 1.0f)
                        }
                    } catch (t: Throwable) {
                        DeltaRunLog.w("VoiceCoach", "Failed configuring TTS voice engine", t)
                        isReadyFlag = false
                    }
                } else {
                    isReadyFlag = false
                }
            }
        } catch (t: Throwable) {
            DeltaRunLog.w("VoiceCoach", "Failed initializing TextToSpeech engine", t)
            tts = null
            isReadyFlag = false
        }
    }

    override fun isReady(): Boolean = isReadyFlag && !released && tts != null

    override fun prepare() {
        if (released) return
        val existing = tts
        if (existing == null) {
            initTts()
        } else if (isReadyFlag) {
            try {
                configureLanguage(existing)
            } catch (t: Throwable) {
                DeltaRunLog.w("VoiceCoach", "Failed refreshing TTS locale", t)
            }
        }
    }

    override fun speakCue(text: String, flush: Boolean) {
        if (released || text.isBlank()) return
        if (!isReadyFlag) {
            pendingCue = text
            return
        }
        speakInternal(text, flush = flush, rate = 0.92f, volumeGain = 1.0f)
    }

    override fun speakSequenceCue(text: String, volumeGain: Float, flush: Boolean): Boolean {
        if (released || text.isBlank() || !isReadyFlag) return false
        val engine = tts ?: return false
        return try {
            configureLanguage(engine)
            speakInternal(text, flush = flush, rate = 1.0f, volumeGain = volumeGain)
        } catch (t: Throwable) {
            DeltaRunLog.w("VoiceCoach", "Failed speaking start sequence cue", t)
            false
        }
    }

    override fun speakCountdown(secondsLeft: Int) {
        if (released || secondsLeft !in 1..10 || !isReadyFlag) return
        speakInternal(secondsLeft.toString(), flush = true, rate = 1.02f, volumeGain = 1.0f)
    }

    private fun speakInternal(
        text: String,
        flush: Boolean,
        rate: Float,
        volumeGain: Float
    ): Boolean {
        val engine = tts ?: return false
        return try {
            engine.setSpeechRate(rate)
            val mode = if (flush) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
            val params = Bundle().apply {
                putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, volumeGain.coerceIn(0.15f, 1.0f))
            }
            engine.speak(text, mode, params, "deltarun_cue_${System.nanoTime()}") == TextToSpeech.SUCCESS
        } catch (t: Throwable) {
            DeltaRunLog.w("VoiceCoach", "Failed speaking TTS cue", t)
            false
        }
    }

    override fun stop() {
        pendingCue = null
        try {
            tts?.stop()
        } catch (t: Throwable) {
            DeltaRunLog.w("VoiceCoach", "Failed stopping TTS playback", t)
        }
    }

    override fun release() {
        released = true
        pendingCue = null
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (t: Throwable) {
            DeltaRunLog.w("VoiceCoach", "Failed releasing TTS engine", t)
        } finally {
            tts = null
            isReadyFlag = false
        }
    }
}
