package com.luckydev.deltarun.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.SoundPool
import com.luckydev.deltarun.R
import com.luckydev.deltarun.util.DeltaRunLog
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

interface TickSoundPlayer {
    fun playTick(volume: Float)
    fun playMilestoneChime(volume: Float)
    fun playStartWhistle(volume: Float)
    fun playPauseTone(volume: Float)
    fun playFinishFanfare(volume: Float)
    fun playPaceGoodCue(volume: Float)
    fun playPaceSlowCue(volume: Float)
    fun playStretchTransition(volume: Float)
    fun playCountdownPip(volume: Float, urgent: Boolean)
    fun playUiClick(volume: Float)
    fun playStartSequenceMarks(volume: Float)
    fun playStartSequenceSet(volume: Float)
    fun playStartSequenceGo(volume: Float)
    fun stopAll()
    fun release()
}

class SoundPoolTickPlayer(context: Context) : TickSoundPlayer {

    private val appContext = context.applicationContext
    private val audioLock = Any()
    private var soundPool: SoundPool? = null
    private val loadedIds = HashSet<Int>()
    private var idComplete: Int = 0
    private var idTargetReached: Int = 0
    private var idStart: Int = 0
    private var idPause: Int = 0
    private var idPaceGood: Int = 0
    private var idPaceSlow: Int = 0
    private var idUiTap: Int = 0

    @Volatile
    private var sfxTrack: AudioTrack? = null

    private val audioExecutor: ExecutorService = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "DeltaRunAudio").apply { isDaemon = true }
    }

    private val milestonePcm: ShortArray by lazy { generateMilestoneChimePcm() }
    private val startWhistlePcm: ShortArray by lazy { generateStartWhistlePcm() }
    private val pauseTonePcm: ShortArray by lazy { generatePauseTonePcm() }
    private val finishFanfarePcm: ShortArray by lazy { generateFinishFanfarePcm() }
    private val stretchTransitionPcm: ShortArray by lazy { generateStretchTransitionPcm() }
    private val countdownSoftPcm: ShortArray by lazy { generateCountdownPipPcm(urgent = false) }
    private val countdownUrgentPcm: ShortArray by lazy { generateCountdownPipPcm(urgent = true) }
    private val uiClickPcm: ShortArray by lazy { generateUiClickPcm() }
    private val sequenceMarksPcm: ShortArray by lazy { generateSequenceTonePcm(freqHz = 587.33, durationSec = 0.22, doublePip = false) }
    private val sequenceSetPcm: ShortArray by lazy { generateSequenceTonePcm(freqHz = 880.0, durationSec = 0.22, doublePip = false) }
    private val sequenceGoPcm: ShortArray by lazy { generateSequenceTonePcm(freqHz = 1760.0, durationSec = 0.36, doublePip = true) }

    init {
        initSoundPool()
    }

    private fun initSoundPool() {
        try {
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val pool = SoundPool.Builder()
                .setMaxStreams(6)
                .setAudioAttributes(attrs)
                .build()
            pool.setOnLoadCompleteListener { _, sampleId, status ->
                if (status == 0) {
                    synchronized(audioLock) {
                        loadedIds.add(sampleId)
                    }
                }
            }
            idComplete = pool.load(appContext, R.raw.sfx_run_complete, 1)
            idTargetReached = pool.load(appContext, R.raw.sfx_target_reached, 1)
            idStart = pool.load(appContext, R.raw.sfx_start_pulse, 1)
            idPause = pool.load(appContext, R.raw.sfx_pause_tone, 1)
            idPaceGood = pool.load(appContext, R.raw.sfx_pace_good, 1)
            idPaceSlow = pool.load(appContext, R.raw.sfx_pace_slow, 1)
            idUiTap = pool.load(appContext, R.raw.sfx_ui_tap, 1)
            soundPool = pool
        } catch (t: Throwable) {
            DeltaRunLog.w("TickSoundPlayer", "Failed to initialize SoundPool", t)
            soundPool = null
        }
    }

    private fun tryPlayPool(sampleId: Int, volume: Float): Boolean {
        val pool = soundPool ?: return false
        val ready = synchronized(audioLock) { sampleId != 0 && sampleId in loadedIds }
        if (!ready) return false
        return try {
            val clamped = volume.coerceIn(0f, 1f)
            pool.play(sampleId, clamped, clamped, 1, 0, 1.0f) != 0
        } catch (t: Throwable) {
            DeltaRunLog.w("TickSoundPlayer", "Failed to play SoundPool sample=$sampleId", t)
            false
        }
    }

    /**
     * Running clock is intentionally silent (no every-second tick-tick distraction);
     * milestone, target pace, and completion SFX provide crisp cues instead.
     */
    override fun playTick(volume: Float) = Unit

    override fun playMilestoneChime(volume: Float) {
        val level = volume.coerceIn(0.3f, 1f)
        if (!tryPlayPool(idTargetReached, level)) {
            playPcmAsync(level) { milestonePcm }
        }
    }

    override fun playStartWhistle(volume: Float) {
        val level = volume.coerceIn(0.3f, 1f)
        if (!tryPlayPool(idStart, level)) {
            playPcmAsync(level) { startWhistlePcm }
        }
    }

    override fun playPauseTone(volume: Float) {
        val level = volume.coerceIn(0.25f, 1f)
        if (!tryPlayPool(idPause, level)) {
            playPcmAsync(level) { pauseTonePcm }
        }
    }

    override fun playFinishFanfare(volume: Float) {
        val level = volume.coerceIn(0.4f, 1f)
        if (!tryPlayPool(idComplete, level)) {
            playPcmAsync(level) { finishFanfarePcm }
        }
    }

    override fun playPaceGoodCue(volume: Float) {
        val level = (volume * 0.78f).coerceIn(0.25f, 0.9f)
        if (!tryPlayPool(idPaceGood, level)) {
            playPcmAsync(level * 0.7f) { milestonePcm }
        }
    }

    override fun playPaceSlowCue(volume: Float) {
        val level = volume.coerceIn(0.35f, 1f)
        if (!tryPlayPool(idPaceSlow, level)) {
            playPcmAsync(level) { pauseTonePcm }
        }
    }

    override fun playStretchTransition(volume: Float) {
        val level = volume.coerceIn(0.25f, 1f)
        if (!tryPlayPool(idTargetReached, level * 0.85f)) {
            playPcmAsync(level) { stretchTransitionPcm }
        }
    }

    override fun playCountdownPip(volume: Float, urgent: Boolean) {
        val level = if (urgent) volume.coerceIn(0.25f, 0.9f) else (volume * 0.55f).coerceIn(0.14f, 0.65f)
        playPcmAsync(level) { if (urgent) countdownUrgentPcm else countdownSoftPcm }
    }

    override fun playUiClick(volume: Float) {
        val level = (volume * 0.6f).coerceIn(0.15f, 0.7f)
        if (!tryPlayPool(idUiTap, level)) {
            playPcmAsync(level) { uiClickPcm }
        }
    }

    override fun playStartSequenceMarks(volume: Float) {
        val level = volume.coerceIn(0.3f, 0.95f)
        if (!tryPlayPool(idPause, level * 0.85f)) {
            playPcmAsync(level) { sequenceMarksPcm }
        }
    }

    override fun playStartSequenceSet(volume: Float) {
        val level = volume.coerceIn(0.35f, 1f)
        if (!tryPlayPool(idTargetReached, level * 0.9f)) {
            playPcmAsync(level) { sequenceSetPcm }
        }
    }

    override fun playStartSequenceGo(volume: Float) {
        val loud = volume.coerceIn(0.75f, 1f)
        if (!tryPlayPool(idStart, loud)) {
            playPcmAsync(loud) { sequenceGoPcm }
        }
    }

    private inline fun playPcmAsync(volume: Float, crossinline pcmProvider: () -> ShortArray) {
        if (audioExecutor.isShutdown) return
        try {
            audioExecutor.execute {
                playPcmOnTrack(pcmProvider(), volume)
            }
        } catch (t: Throwable) {
            DeltaRunLog.w("TickSoundPlayer", "Failed scheduling audio playback", t)
        }
    }

    private fun playPcmOnTrack(pcm: ShortArray, volume: Float) {
        synchronized(audioLock) {
            try {
                sfxTrack?.let { prev ->
                    try {
                        if (prev.playState == AudioTrack.PLAYSTATE_PLAYING) {
                            prev.stop()
                        }
                        prev.release()
                    } catch (t: Throwable) {
                        DeltaRunLog.w("TickSoundPlayer", "Failed releasing previous AudioTrack", t)
                    }
                }

                val sampleRate = SAMPLE_RATE
                val byteCount = pcm.size * 2
                val attrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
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
                sfxTrack = track
            } catch (t: Throwable) {
                DeltaRunLog.w("TickSoundPlayer", "Failed playing PCM cue on AudioTrack", t)
            }
        }
    }

    override fun stopAll() {
        if (audioExecutor.isShutdown) return
        try {
            audioExecutor.execute {
                synchronized(audioLock) {
                    try {
                        sfxTrack?.let { track ->
                            if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
                                track.stop()
                            }
                        }
                    } catch (t: Throwable) {
                        DeltaRunLog.w("TickSoundPlayer", "Failed stopping AudioTrack", t)
                    }
                }
            }
        } catch (t: Throwable) {
            DeltaRunLog.w("TickSoundPlayer", "Failed scheduling stopAll", t)
        }
    }

    override fun release() {
        try {
            audioExecutor.shutdownNow()
            synchronized(audioLock) {
                sfxTrack?.let { track ->
                    if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
                        track.stop()
                    }
                    track.release()
                }
                sfxTrack = null
                loadedIds.clear()
            }
            soundPool?.release()
        } catch (t: Throwable) {
            DeltaRunLog.w("TickSoundPlayer", "Failed releasing TickSoundPlayer resources", t)
        } finally {
            soundPool = null
        }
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

    private fun generateSequenceTonePcm(
        freqHz: Double,
        durationSec: Double,
        doublePip: Boolean
    ): ShortArray {
        val count = (SAMPLE_RATE * durationSec).toInt()
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val sig = if (doublePip) {
                val p1 = if (t < 0.14) {
                    (0.75 * sin(2.0 * PI * freqHz * t) + 0.25 * sin(2.0 * PI * freqHz * 1.5 * t)) * exp(-t * 14.0)
                } else {
                    0.0
                }
                val p2 = if (t >= 0.12) {
                    val t2 = t - 0.12
                    (0.80 * sin(2.0 * PI * (freqHz * 1.25) * t2) + 0.20 * sin(2.0 * PI * (freqHz * 2.0) * t2)) * exp(-t2 * 9.0)
                } else {
                    0.0
                }
                0.78 * (p1 + p2)
            } else {
                (0.75 * sin(2.0 * PI * freqHz * t) + 0.25 * sin(2.0 * PI * freqHz * 2.0 * t)) * exp(-t * 12.0)
            }
            out[i] = (sig * 30000.0).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    companion object {
        private const val SAMPLE_RATE = 44100
    }
}
