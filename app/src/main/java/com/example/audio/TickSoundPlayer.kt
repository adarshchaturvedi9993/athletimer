package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.SoundPool
import com.example.R
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

interface TickSoundPlayer {
    fun playTick(volume: Float)
    fun playMilestoneChime(volume: Float)
    fun playStartWhistle(volume: Float)
    fun playPauseTone(volume: Float)
    fun playFinishFanfare(volume: Float)
    fun playStretchTransition(volume: Float)
    fun playCountdownPip(volume: Float, urgent: Boolean)
    fun playUiClick(volume: Float)
    fun stopAll()
    fun release()
}

class SoundPoolTickPlayer(context: Context) : TickSoundPlayer {

    private val appContext = context.applicationContext
    private val audioLock = Any()
    private var soundPool: SoundPool? = null
    private var soundId: Int = 0
    @Volatile
    private var isLoaded: Boolean = false
    @Volatile
    private var activeStreamId: Int = 0
    @Volatile
    private var fallbackTrack: AudioTrack? = null
    @Volatile
    private var sfxTrack: AudioTrack? = null

    private val fallbackPcm: ShortArray by lazy { generateTickPcm() }
    private val milestonePcm: ShortArray by lazy { generateMilestoneChimePcm() }
    private val startWhistlePcm: ShortArray by lazy { generateStartWhistlePcm() }
    private val pauseTonePcm: ShortArray by lazy { generatePauseTonePcm() }
    private val finishFanfarePcm: ShortArray by lazy { generateFinishFanfarePcm() }
    private val stretchTransitionPcm: ShortArray by lazy { generateStretchTransitionPcm() }
    private val countdownSoftPcm: ShortArray by lazy { generateCountdownPipPcm(urgent = false) }
    private val countdownUrgentPcm: ShortArray by lazy { generateCountdownPipPcm(urgent = true) }
    private val uiClickPcm: ShortArray by lazy { generateUiClickPcm() }

    init {
        initSoundPool()
    }

    private fun initSoundPool() {
        try {
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val pool = SoundPool.Builder()
                .setMaxStreams(3)
                .setAudioAttributes(attrs)
                .build()
            pool.setOnLoadCompleteListener { _, sampleId, status ->
                if (status == 0 && sampleId == soundId) {
                    isLoaded = true
                }
            }
            soundId = pool.load(appContext, R.raw.tick_mechanical, 1)
            soundPool = pool
        } catch (_: Throwable) {
            soundPool = null
            isLoaded = false
        }
    }

    override fun playTick(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        if (clamped <= 0f) return

        val pool = soundPool
        if (pool != null && isLoaded && soundId != 0) {
            try {
                val streamId = pool.play(soundId, clamped, clamped, 1, 0, 1.0f)
                if (streamId != 0) {
                    activeStreamId = streamId
                    return
                }
            } catch (_: Throwable) {
                // Fall through to AudioTrack fallback
            }
        }

        playPcmOnTrack(fallbackPcm, clamped, isTickTrack = true)
    }

    override fun playMilestoneChime(volume: Float) {
        playPcmOnTrack(milestonePcm, volume.coerceIn(0.25f, 1f), isTickTrack = false)
    }

    override fun playStartWhistle(volume: Float) {
        playPcmOnTrack(startWhistlePcm, volume.coerceIn(0.25f, 1f), isTickTrack = false)
    }

    override fun playPauseTone(volume: Float) {
        playPcmOnTrack(pauseTonePcm, volume.coerceIn(0.2f, 1f), isTickTrack = false)
    }

    override fun playFinishFanfare(volume: Float) {
        playPcmOnTrack(finishFanfarePcm, volume.coerceIn(0.3f, 1f), isTickTrack = false)
    }

    override fun playStretchTransition(volume: Float) {
        playPcmOnTrack(stretchTransitionPcm, volume.coerceIn(0.25f, 1f), isTickTrack = false)
    }

    override fun playCountdownPip(volume: Float, urgent: Boolean) {
        val pcm = if (urgent) countdownUrgentPcm else countdownSoftPcm
        val level = if (urgent) volume.coerceIn(0.25f, 0.9f) else (volume * 0.55f).coerceIn(0.14f, 0.65f)
        playPcmOnTrack(pcm, level, isTickTrack = false)
    }

    override fun playUiClick(volume: Float) {
        playPcmOnTrack(uiClickPcm, (volume * 0.65f).coerceIn(0.15f, 0.75f), isTickTrack = false)
    }

    private fun playPcmOnTrack(pcm: ShortArray, volume: Float, isTickTrack: Boolean) {
        synchronized(audioLock) {
            try {
                val previous = if (isTickTrack) fallbackTrack else sfxTrack
                previous?.let { prev ->
                    try {
                        if (prev.playState == AudioTrack.PLAYSTATE_PLAYING) {
                            prev.stop()
                        }
                        prev.release()
                    } catch (_: Throwable) {
                    }
                }

                val sampleRate = SAMPLE_RATE
                val byteCount = pcm.size * 2
                val attrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                val format = AudioFormat.Builder()
                    .setSampleRate(sampleRate)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
                val track = AudioTrack.Builder()
                    .setAudioAttributes(attrs)
                    .setAudioFormat(format)
                    .setBufferSizeInBytes(byteCount)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                track.write(pcm, 0, pcm.size)
                track.setVolume(volume.coerceIn(0f, 1f))
                track.play()
                if (isTickTrack) {
                    fallbackTrack = track
                } else {
                    sfxTrack = track
                }
            } catch (_: Throwable) {
                // Sound failure must never interrupt stopwatch precision
            }
        }
    }

    override fun stopAll() {
        try {
            val pool = soundPool
            if (pool != null && activeStreamId != 0) {
                pool.stop(activeStreamId)
                activeStreamId = 0
            }
        } catch (_: Throwable) {
        }
        try {
            fallbackTrack?.let { track ->
                if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
                    track.stop()
                }
            }
            sfxTrack?.let { track ->
                if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
                    track.stop()
                }
            }
        } catch (_: Throwable) {
        }
    }

    override fun release() {
        try {
            stopAll()
            soundPool?.release()
            fallbackTrack?.release()
            sfxTrack?.release()
        } catch (_: Throwable) {
        } finally {
            soundPool = null
            fallbackTrack = null
            sfxTrack = null
            isLoaded = false
        }
    }

    private fun generateTickPcm(): ShortArray {
        val count = (SAMPLE_RATE * 0.045).toInt()
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val env = exp(-t * 95.0)
            val sig = (
                0.50 * sin(2.0 * PI * 1150.0 * t) +
                    0.35 * sin(2.0 * PI * 2300.0 * t) +
                    0.15 * sin(2.0 * PI * 3600.0 * t)
                ) * env
            out[i] = (sig * 31000.0).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun generateMilestoneChimePcm(): ShortArray {
        val count = (SAMPLE_RATE * 0.34).toInt()
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val tone1 = sin(2.0 * PI * 880.0 * t) * exp(-t * 14.0)
            val tone2 = if (t >= 0.11) {
                val t2 = t - 0.11
                sin(2.0 * PI * 1318.5 * t2) * exp(-t2 * 11.0)
            } else {
                0.0
            }
            val sig = 0.55 * tone1 + 0.65 * tone2
            out[i] = (sig * 28000.0).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    /** Crisp athletic starter double-chirp beep (Go!). */
    private fun generateStartWhistlePcm(): ShortArray {
        val count = (SAMPLE_RATE * 0.28).toInt()
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val pip1 = if (t < 0.09) {
                (0.70 * sin(2.0 * PI * 1567.98 * t) + 0.30 * sin(2.0 * PI * 3135.96 * t)) * exp(-t * 18.0)
            } else {
                0.0
            }
            val pip2 = if (t >= 0.10) {
                val t2 = t - 0.10
                (0.75 * sin(2.0 * PI * 2093.0 * t2) + 0.25 * sin(2.0 * PI * 4186.0 * t2)) * exp(-t2 * 12.0)
            } else {
                0.0
            }
            val sig = 0.72 * (pip1 + pip2)
            out[i] = (sig * 29000.0).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    /** Warm descending two-note pause tone. */
    private fun generatePauseTonePcm(): ShortArray {
        val count = (SAMPLE_RATE * 0.24).toInt()
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val n1 = if (t < 0.10) sin(2.0 * PI * 783.99 * t) * exp(-t * 18.0) else 0.0
            val n2 = if (t >= 0.09) {
                val t2 = t - 0.09
                sin(2.0 * PI * 523.25 * t2) * exp(-t2 * 14.0)
            } else {
                0.0
            }
            val sig = 0.65 * (n1 + n2)
            out[i] = (sig * 26000.0).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    /** Uplifting 3-note athletic completion arpeggio (C5 - E5 - G5 - C6). */
    private fun generateFinishFanfarePcm(): ShortArray {
        val count = (SAMPLE_RATE * 0.56).toInt()
        val out = ShortArray(count)
        val notes = listOf(0.0 to 523.25, 0.10 to 659.25, 0.20 to 783.99, 0.30 to 1046.50)
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            var sig = 0.0
            for ((start, freq) in notes) {
                if (t >= start) {
                    val dt = t - start
                    sig += (0.75 * sin(2.0 * PI * freq * dt) + 0.25 * sin(2.0 * PI * freq * 2.0 * dt)) *
                        exp(-dt * 9.5)
                }
            }
            out[i] = (sig * 0.45 * 29000.0).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    /** Gentle harmonic bell transition for warm-up & cool-down switches. */
    private fun generateStretchTransitionPcm(): ShortArray {
        val count = (SAMPLE_RATE * 0.36).toInt()
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val chime1 = (0.7 * sin(2.0 * PI * 659.25 * t) + 0.3 * sin(2.0 * PI * 1318.5 * t)) * exp(-t * 10.5)
            val chime2 = if (t >= 0.12) {
                val t2 = t - 0.12
                (0.7 * sin(2.0 * PI * 987.77 * t2) + 0.3 * sin(2.0 * PI * 1975.5 * t2)) * exp(-t2 * 9.5)
            } else {
                0.0
            }
            val sig = 0.58 * (chime1 + chime2)
            out[i] = (sig * 28000.0).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    /** Crisp subtle countdown pip for final 10 seconds of guided stretches. */
    private fun generateCountdownPipPcm(urgent: Boolean): ShortArray {
        val durationSec = if (urgent) 0.095 else 0.055
        val freq = if (urgent) 1318.5 else 987.77
        val count = (SAMPLE_RATE * durationSec).toInt()
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val env = exp(-t * if (urgent) 34.0 else 58.0)
            val sig = (0.72 * sin(2.0 * PI * freq * t) + 0.28 * sin(2.0 * PI * freq * 2.0 * t)) * env
            out[i] = (sig * 27000.0).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    /** Crisp subtle UI click for distance & tab interactions. */
    private fun generateUiClickPcm(): ShortArray {
        val count = (SAMPLE_RATE * 0.025).toInt()
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val env = exp(-t * 170.0)
            val sig = (0.65 * sin(2.0 * PI * 1480.0 * t) + 0.35 * sin(2.0 * PI * 2640.0 * t)) * env
            out[i] = (sig * 25000.0).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    companion object {
        private const val SAMPLE_RATE = 44100
    }
}
