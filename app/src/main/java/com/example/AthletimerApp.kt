package com.example

import android.app.Application
import com.example.ads.AthletimerAdManager
import com.example.audio.SoundPoolTickPlayer
import com.example.audio.TickSoundPlayer
import com.example.audio.VoiceCoach
import com.example.audio.VoiceCoachManager
import com.example.data.local.AthletimerDatabase
import com.example.data.local.PreferencesRepository
import com.example.data.repository.HistoryRepository
import com.example.domain.model.StopwatchStatus
import com.example.engine.StopwatchCoordinator
import com.example.engine.StopwatchEngine
import com.example.health.HealthConnectManager
import com.example.location.GpsRunTracker
import com.example.map.OfflineSatelliteTileRepository

class AthletimerApp : Application() {

    lateinit var database: AthletimerDatabase
        private set
    lateinit var preferencesRepository: PreferencesRepository
        private set
    lateinit var historyRepository: HistoryRepository
        private set
    lateinit var tickSoundPlayer: TickSoundPlayer
        private set
    lateinit var voiceCoach: VoiceCoach
        private set
    lateinit var stopwatchEngine: StopwatchEngine
        private set
    lateinit var gpsRunTracker: GpsRunTracker
        private set
    lateinit var offlineMapRepository: OfflineSatelliteTileRepository
        private set
    lateinit var healthConnectManager: HealthConnectManager
        private set
    lateinit var stopwatchCoordinator: StopwatchCoordinator
        private set
    lateinit var adManager: AthletimerAdManager
        private set

    override fun onCreate() {
        super.onCreate()
        database = AthletimerDatabase.getInstance(this)
        preferencesRepository = PreferencesRepository(this)
        historyRepository = HistoryRepository(database.stopwatchSessionDao())
        tickSoundPlayer = SoundPoolTickPlayer(this)
        voiceCoach = VoiceCoachManager(this)
        stopwatchEngine = StopwatchEngine()
        gpsRunTracker = GpsRunTracker()
        offlineMapRepository = OfflineSatelliteTileRepository(this)
        healthConnectManager = HealthConnectManager(this)
        stopwatchCoordinator = StopwatchCoordinator(
            appContext = this,
            engine = stopwatchEngine,
            gpsRunTracker = gpsRunTracker,
            historyRepository = historyRepository,
            preferencesRepository = preferencesRepository,
            tickSoundPlayer = tickSoundPlayer,
            voiceCoach = voiceCoach,
            offlineMapRepository = offlineMapRepository,
            healthConnectManager = healthConnectManager
        )
        adManager = AthletimerAdManager(
            application = this,
            shouldBlockInterruptiveAd = {
                val state = stopwatchCoordinator.state.value
                state.status == StopwatchStatus.RUNNING ||
                    state.status == StopwatchStatus.PAUSED ||
                    state.pendingStopConfirmation ||
                    state.pendingDiscardConfirmation ||
                    state.interruptedSession != null
            }
        )
        adManager.initialize()
    }

    override fun onTerminate() {
        adManager.release()
        healthConnectManager.release()
        offlineMapRepository.release()
        voiceCoach.release()
        tickSoundPlayer.release()
        super.onTerminate()
    }
}
