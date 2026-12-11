package com.luckydev.athletimer

import android.app.Application
import com.luckydev.athletimer.ads.AthletimerAdManager
import com.luckydev.athletimer.audio.SoundPoolTickPlayer
import com.luckydev.athletimer.audio.TickSoundPlayer
import com.luckydev.athletimer.audio.VoiceCoach
import com.luckydev.athletimer.audio.VoiceCoachManager
import com.luckydev.athletimer.data.local.AthletimerDatabase
import com.luckydev.athletimer.data.local.PreferencesRepository
import com.luckydev.athletimer.data.repository.HistoryRepository
import com.luckydev.athletimer.domain.model.StopwatchStatus
import com.luckydev.athletimer.engine.StopwatchCoordinator
import com.luckydev.athletimer.engine.StopwatchEngine
import com.luckydev.athletimer.health.HealthConnectManager
import com.luckydev.athletimer.location.GpsRunTracker
import com.luckydev.athletimer.map.OfflineSatelliteTileRepository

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
