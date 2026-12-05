package com.example

import android.app.Application
import com.example.audio.SoundPoolTickPlayer
import com.example.audio.TickSoundPlayer
import com.example.data.local.AthletimerDatabase
import com.example.data.local.PreferencesRepository
import com.example.data.repository.HistoryRepository
import com.example.engine.StopwatchCoordinator
import com.example.engine.StopwatchEngine
import com.example.location.GpsRunTracker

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
    lateinit var gpsRunTracker: GpsRunTracker
        private set
    lateinit var stopwatchCoordinator: StopwatchCoordinator
        private set

    override fun onCreate() {
        super.onCreate()
        database = AthletimerDatabase.getInstance(this)
        preferencesRepository = PreferencesRepository(this)
        historyRepository = HistoryRepository(database.stopwatchSessionDao())
        tickSoundPlayer = SoundPoolTickPlayer(this)
        stopwatchEngine = StopwatchEngine()
        gpsRunTracker = GpsRunTracker()
        stopwatchCoordinator = StopwatchCoordinator(
            appContext = this,
            engine = stopwatchEngine,
            gpsRunTracker = gpsRunTracker,
            historyRepository = historyRepository,
            preferencesRepository = preferencesRepository,
            tickSoundPlayer = tickSoundPlayer
        )
    }

    override fun onTerminate() {
        tickSoundPlayer.release()
        super.onTerminate()
    }
}
