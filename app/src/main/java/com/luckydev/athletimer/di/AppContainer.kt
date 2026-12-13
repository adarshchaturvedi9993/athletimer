package com.luckydev.athletimer.di

import android.app.Application
import androidx.lifecycle.ViewModelProvider
import com.luckydev.athletimer.ads.AdManager
import com.luckydev.athletimer.ads.AthletimerAdManager
import com.luckydev.athletimer.audio.SoundPoolTickPlayer
import com.luckydev.athletimer.audio.TickSoundPlayer
import com.luckydev.athletimer.audio.VoiceCoach
import com.luckydev.athletimer.audio.VoiceCoachManager
import com.luckydev.athletimer.config.DefaultFeatureFlagsProvider
import com.luckydev.athletimer.config.FeatureFlagsProvider
import com.luckydev.athletimer.data.local.AthletimerDatabase
import com.luckydev.athletimer.data.local.PreferencesRepository
import com.luckydev.athletimer.data.local.UserPreferencesRepository
import com.luckydev.athletimer.data.repository.HistoryRepository
import com.luckydev.athletimer.data.repository.SessionHistoryRepository
import com.luckydev.athletimer.domain.model.StopwatchStatus
import com.luckydev.athletimer.engine.MonotonicClock
import com.luckydev.athletimer.engine.StopwatchCoordinator
import com.luckydev.athletimer.engine.StopwatchEngine
import com.luckydev.athletimer.engine.SystemMonotonicClock
import com.luckydev.athletimer.health.HealthConnectManager
import com.luckydev.athletimer.location.GpsRunTracker
import com.luckydev.athletimer.map.OfflineMapRepository
import com.luckydev.athletimer.ui.AthletimerViewModel
import com.luckydev.athletimer.ui.SettingsViewModel
import com.luckydev.athletimer.update.GitHubUpdateChecker

class AppContainer(application: Application) {

    val monotonicClock: MonotonicClock = SystemMonotonicClock

    val featureFlagsProvider: FeatureFlagsProvider = DefaultFeatureFlagsProvider

    val database: AthletimerDatabase = AthletimerDatabase.getInstance(application)

    val preferencesRepository: UserPreferencesRepository = PreferencesRepository(application)

    val historyRepository: SessionHistoryRepository = HistoryRepository(database.stopwatchSessionDao())

    val tickSoundPlayer: TickSoundPlayer = SoundPoolTickPlayer(application)

    val voiceCoach: VoiceCoach = VoiceCoachManager(application)

    val stopwatchEngine: StopwatchEngine = StopwatchEngine(clock = monotonicClock)

    val gpsRunTracker: GpsRunTracker = GpsRunTracker()

    val offlineMapRepository: OfflineMapRepository = OfflineMapRepository(application)

    val healthConnectManager: HealthConnectManager = HealthConnectManager(application)

    val stopwatchCoordinator: StopwatchCoordinator = StopwatchCoordinator(
        appContext = application,
        engine = stopwatchEngine,
        gpsRunTracker = gpsRunTracker,
        historyRepository = historyRepository,
        preferencesRepository = preferencesRepository,
        tickSoundPlayer = tickSoundPlayer,
        voiceCoach = voiceCoach,
        offlineMapRepository = offlineMapRepository,
        healthConnectManager = healthConnectManager,
        clock = monotonicClock
    )

    val adManager: AdManager = AthletimerAdManager(
        application = application,
        featureFlags = featureFlagsProvider,
        shouldBlockInterruptiveAd = {
            val state = stopwatchCoordinator.state.value
            state.status == StopwatchStatus.RUNNING ||
                state.status == StopwatchStatus.PAUSED ||
                state.pendingStopConfirmation ||
                state.pendingDiscardConfirmation ||
                state.interruptedSession != null
        }
    ).apply {
        initialize()
    }

    val updateChecker: GitHubUpdateChecker = GitHubUpdateChecker()

    fun athletimerViewModelFactory(): ViewModelProvider.Factory {
        return AthletimerViewModel.Factory(
            coordinator = stopwatchCoordinator,
            historyRepository = historyRepository,
            preferencesRepository = preferencesRepository,
            clock = monotonicClock,
            updateChecker = updateChecker
        )
    }

    fun settingsViewModelFactory(): ViewModelProvider.Factory {
        return SettingsViewModel.Factory(
            coordinator = stopwatchCoordinator,
            historyRepository = historyRepository,
            preferencesRepository = preferencesRepository,
            updateChecker = updateChecker
        )
    }

    fun release() {
        adManager.release()
        healthConnectManager.release()
        offlineMapRepository.release()
        voiceCoach.release()
        tickSoundPlayer.release()
    }
}
