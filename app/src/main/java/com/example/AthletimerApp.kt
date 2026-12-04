package com.example

import android.app.Application
import com.example.audio.SoundPoolTickPlayer
import com.example.audio.TickSoundPlayer
import com.example.data.local.AthletimerDatabase
import com.example.data.local.PreferencesRepository
import com.example.data.repository.HistoryRepository
import com.example.engine.StopwatchEngine

class AthletimerApp : Application() {

    lateinit var database: AthletimerDatabase
        private set
    lateinit var preferencesRepository: PreferencesRepository
        private set
    lateinit var historyRepository: HistoryRepository
        private set
    lateinit var tickSoundPlayer: TickSoundPlayer
        private set
    lateinit var stopwatchEngine: StopwatchEngine
        private set

    override fun onCreate() {
        super.onCreate()
        database = AthletimerDatabase.getInstance(this)
        preferencesRepository = PreferencesRepository(this)
        historyRepository = HistoryRepository(database.stopwatchSessionDao())
        tickSoundPlayer = SoundPoolTickPlayer(this)
        stopwatchEngine = StopwatchEngine()
    }

    override fun onTerminate() {
        tickSoundPlayer.release()
        super.onTerminate()
    }
}
