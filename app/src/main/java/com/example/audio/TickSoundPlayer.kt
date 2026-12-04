package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import com.example.R

interface TickSoundPlayer {
    fun playTick(volume: Float)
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
                .setMaxStreams(1)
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
        val pool = soundPool ?: return
        if (!isLoaded || soundId == 0) return
        val clamped = volume.coerceIn(0f, 1f)
        try {
            if (activeStreamId != 0) {
                pool.stop(activeStreamId)
            }
            activeStreamId = pool.play(soundId, clamped, clamped, 1, 0, 1.0f)
        } catch (_: Throwable) {
            // Sound failure must never interrupt stopwatch precision
        }
    }

    override fun stopAll() {
        val pool = soundPool ?: return
        try {
            if (activeStreamId != 0) {
                pool.stop(activeStreamId)
                activeStreamId = 0
            }
        } catch (_: Throwable) {
            // Safe fallback
        }
    }

    override fun release() {
        try {
            stopAll()
            soundPool?.release()
        } catch (_: Throwable) {
            // Safe fallback
        } finally {
            soundPool = null
            isLoaded = false
        }
    }
}
