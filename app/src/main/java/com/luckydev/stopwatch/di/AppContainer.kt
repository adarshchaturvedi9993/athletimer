package com.luckydev.stopwatch.di

import android.app.Application
import androidx.lifecycle.ViewModelProvider
import com.luckydev.stopwatch.ads.AdManager
import com.luckydev.stopwatch.ads.AthletimerAdManager
import com.luckydev.stopwatch.audio.SoundPoolTickPlayer
import com.luckydev.stopwatch.audio.TickSoundPlayer
import com.luckydev.stopwatch.audio.VoiceCoach
import com.luckydev.stopwatch.audio.VoiceCoachManager
import com.luckydev.stopwatch.config.DefaultFeatureFlagsProvider
import com.luckydev.stopwatch.config.FeatureFlagsProvider
import com.luckydev.stopwatch.data.local.AthletimerDatabase
import com.luckydev.stopwatch.data.local.PreferencesRepository
import com.luckydev.stopwatch.data.local.UserPreferencesRepository
import com.luckydev.stopwatch.data.repository.HistoryRepository
import com.luckydev.stopwatch.data.repository.SessionHistoryRepository
import com.luckydev.stopwatch.engine.MonotonicClock
import com.luckydev.stopwatch.engine.StopwatchCoordinator
import com.luckydev.stopwatch.engine.StopwatchEngine
import com.luckydev.stopwatch.engine.SystemMonotonicClock
import com.luckydev.stopwatch.health.HealthConnectManager
import com.luckydev.stopwatch.location.GpsRunTracker
import com.luckydev.stopwatch.map.OfflineMapRepository
import com.luckydev.stopwatch.ui.AthletimerViewModel
import com.luckydev.stopwatch.ui.SettingsViewModel
import com.luckydev.stopwatch.update.GitHubUpdateChecker

class AppContainer(application: Application) {

    val monotonicClock: MonotonicClock = SystemMonotonicClock

    val featureFlagsProvider: FeatureFlagsProvider = DefaultFeatureFlagsProvider

    val database: AthletimerDatabase = AthletimerDatabase.getInstance(application)

    val preferencesRepository: UserPreferencesRepository = PreferencesRepository(application)

    val historyRepository: SessionHistoryRepository = HistoryRepository(database.stopwatchSessionDao(), database)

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
            state.isTimerOrSequenceActive ||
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
