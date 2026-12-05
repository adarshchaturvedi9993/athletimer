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
    fun stopAll()
    fun release()
}

class SoundPoolTickPlayer(context: Context) : TickSoundPlayer {

    private val appContext = context.applicationContext
    private var soundPool: SoundPool? = null
    private var soundId: Int = 0
    @Volatile
    private var isLoaded: Boolean = false
    @Volatile
    private var activeStreamId: Int = 0
    @Volatile
    private var fallbackTrack: AudioTrack? = null
    @Volatile
    private var milestoneTrack: AudioTrack? = null

    private val fallbackPcm: ShortArray by lazy { generateTickPcm() }
    private val milestonePcm: ShortArray by lazy { generateMilestoneChimePcm() }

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
                .setMaxStreams(2)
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

        playWithAudioTrackFallback(clamped)
    }

    override fun playMilestoneChime(volume: Float) {
        val clamped = volume.coerceIn(0.25f, 1f)
        try {
            milestoneTrack?.let { prev ->
                try {
                    if (prev.playState == AudioTrack.PLAYSTATE_PLAYING) {
                        prev.stop()
                    }
                    prev.release()
                } catch (_: Throwable) {
                }
            }

            val sampleRate = 44100
            val pcm = milestonePcm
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
            track.setVolume(clamped)
            track.play()
            milestoneTrack = track
        } catch (_: Throwable) {
        }
    }

    private fun playWithAudioTrackFallback(volume: Float) {
        try {
            fallbackTrack?.let { prev ->
                try {
                    if (prev.playState == AudioTrack.PLAYSTATE_PLAYING) {
                        prev.stop()
                    }
                    prev.release()
                } catch (_: Throwable) {
                }
            }

            val sampleRate = 44100
            val pcm = fallbackPcm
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
            track.setVolume(volume)
            track.play()
            fallbackTrack = track
        } catch (_: Throwable) {
            // Sound failure must never interrupt stopwatch precision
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
            milestoneTrack?.let { track ->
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
            milestoneTrack?.release()
        } catch (_: Throwable) {
        } finally {
            soundPool = null
            fallbackTrack = null
            milestoneTrack = null
            isLoaded = false
        }
    }

    private fun generateTickPcm(): ShortArray {
        val sr = 44100
        val count = (sr * 0.045).toInt()
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / sr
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
        val sr = 44100
        val count = (sr * 0.34).toInt()
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / sr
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
}
