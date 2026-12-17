package com.luckydev.deltarun.di

import android.app.Application
import androidx.lifecycle.ViewModelProvider
import com.luckydev.deltarun.ads.AdManager
import com.luckydev.deltarun.ads.AppOpenTimestampStorage
import com.luckydev.deltarun.ads.BannerAdHolder
import com.luckydev.deltarun.ads.DeltaRunAdManager
import com.luckydev.deltarun.audio.SoundPoolTickPlayer
import com.luckydev.deltarun.audio.TickSoundPlayer
import com.luckydev.deltarun.audio.VoiceCoach
import com.luckydev.deltarun.audio.VoiceCoachManager
import com.luckydev.deltarun.config.DefaultFeatureFlagsProvider
import com.luckydev.deltarun.config.DistributionChannel
import com.luckydev.deltarun.config.FeatureFlagsProvider
import com.luckydev.deltarun.data.local.DeltaRunDatabase
import com.luckydev.deltarun.data.local.PreferencesRepository
import com.luckydev.deltarun.data.local.UserPreferencesRepository
import com.luckydev.deltarun.data.repository.HistoryRepository
import com.luckydev.deltarun.data.repository.SessionHistoryRepository
import com.luckydev.deltarun.engine.MonotonicClock
import com.luckydev.deltarun.engine.StopwatchCoordinator
import com.luckydev.deltarun.engine.StopwatchEngine
import com.luckydev.deltarun.engine.SystemMonotonicClock
import com.luckydev.deltarun.health.HealthConnectManager
import com.luckydev.deltarun.location.GpsRunTracker
import com.luckydev.deltarun.map.OfflineMapRepository
import com.luckydev.deltarun.ui.DeltaRunViewModel
import com.luckydev.deltarun.ui.SettingsViewModel
import com.luckydev.deltarun.update.GitHubUpdateChecker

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
