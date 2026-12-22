package com.virgees.deltarun.di

import android.app.Application
import androidx.lifecycle.ViewModelProvider
import com.virgees.deltarun.ads.AdManager
import com.virgees.deltarun.ads.AppOpenTimestampStorage
import com.virgees.deltarun.ads.BannerAdHolder
import com.virgees.deltarun.ads.DeltaRunAdManager
import com.virgees.deltarun.audio.SoundPoolTickPlayer
import com.virgees.deltarun.audio.TickSoundPlayer
import com.virgees.deltarun.audio.VoiceCoach
import com.virgees.deltarun.audio.VoiceCoachManager
import com.virgees.deltarun.config.DefaultFeatureFlagsProvider
import com.virgees.deltarun.config.DistributionChannel
import com.virgees.deltarun.config.FeatureFlagsProvider
import com.virgees.deltarun.data.local.DeltaRunDatabase
import com.virgees.deltarun.data.local.PreferencesRepository
import com.virgees.deltarun.data.local.UserPreferencesRepository
import com.virgees.deltarun.data.repository.HistoryRepository
import com.virgees.deltarun.data.repository.SessionHistoryRepository
import com.virgees.deltarun.engine.MonotonicClock
import com.virgees.deltarun.engine.StopwatchCoordinator
import com.virgees.deltarun.engine.StopwatchEngine
import com.virgees.deltarun.engine.SystemMonotonicClock
import com.virgees.deltarun.health.HealthConnectManager
import com.virgees.deltarun.location.GpsRunTracker
import com.virgees.deltarun.map.OfflineMapRepository
import com.virgees.deltarun.ui.DeltaRunViewModel
import com.virgees.deltarun.ui.SettingsViewModel
import com.virgees.deltarun.update.GitHubUpdateChecker

class AppContainer(
    application: Application,
    val distributionChannel: DistributionChannel = DistributionChannel.fromBuildConfig()
) {

    val monotonicClock: MonotonicClock = SystemMonotonicClock

    val featureFlagsProvider: FeatureFlagsProvider = DefaultFeatureFlagsProvider

    val database: DeltaRunDatabase = DeltaRunDatabase.getInstance(application)

    val preferencesRepository: UserPreferencesRepository = PreferencesRepository(application)

    val historyRepository: SessionHistoryRepository = HistoryRepository(database.stopwatchSessionDao(), database)

    val tickSoundPlayer: TickSoundPlayer = SoundPoolTickPlayer(application)

    val voiceCoach: VoiceCoach = VoiceCoachManager(application)

    val stopwatchEngine: StopwatchEngine = StopwatchEngine(clock = monotonicClock)

    val gpsRunTracker: GpsRunTracker = GpsRunTracker()

    val offlineMapRepository: OfflineMapRepository = OfflineMapRepository(application)

    val healthConnectManager: HealthConnectManager = HealthConnectManager(
        context = application,
        preferencesRepository = preferencesRepository
    )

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

    private val appOpenTimestampStorage: AppOpenTimestampStorage = object : AppOpenTimestampStorage {
        override suspend fun getLastAppOpenShownAtMs(): Long =
            preferencesRepository.getLastAppOpenShownAtMs()

        override suspend fun setLastAppOpenShownAtMs(timestampMs: Long) {
            preferencesRepository.setLastAppOpenShownAtMs(timestampMs)
        }
    }

    val adManager: AdManager = DeltaRunAdManager(
        application = application,
        featureFlags = featureFlagsProvider,
        appOpenStorage = appOpenTimestampStorage,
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

    val bannerAdHolder: BannerAdHolder = BannerAdHolder(
        application = application,
        featureFlags = featureFlagsProvider
    )

    val updateChecker: GitHubUpdateChecker = GitHubUpdateChecker(
        distributionChannel = distributionChannel
    )

    fun deltaRunViewModelFactory(): ViewModelProvider.Factory {
        return DeltaRunViewModel.Factory(
            coordinator = stopwatchCoordinator,
            historyRepository = historyRepository,
            preferencesRepository = preferencesRepository,
            clock = monotonicClock,
            distributionChannel = distributionChannel,
            updateChecker = updateChecker
        )
    }

    fun settingsViewModelFactory(): ViewModelProvider.Factory {
        return SettingsViewModel.Factory(
            coordinator = stopwatchCoordinator,
            historyRepository = historyRepository,
            preferencesRepository = preferencesRepository,
            distributionChannel = distributionChannel,
            updateChecker = updateChecker
        )
    }

    fun release() {
        bannerAdHolder.release()
        adManager.release()
        healthConnectManager.release()
        offlineMapRepository.release()
        voiceCoach.release()
        tickSoundPlayer.release()
    }
}
