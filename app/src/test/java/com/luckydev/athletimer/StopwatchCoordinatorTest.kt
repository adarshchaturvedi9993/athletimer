package com.luckydev.athletimer

import android.content.Context
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.luckydev.athletimer.data.local.InterruptedSessionSnapshot
import com.luckydev.athletimer.domain.model.AppSettings
import com.luckydev.athletimer.domain.model.SprintDistance
import com.luckydev.athletimer.domain.model.StopwatchStatus
import com.luckydev.athletimer.engine.StopwatchCoordinator
import com.luckydev.athletimer.engine.StopwatchEngine
import com.luckydev.athletimer.health.HealthConnectManager
import com.luckydev.athletimer.location.BackgroundReadinessState
import com.luckydev.athletimer.location.GpsRunTracker
import com.luckydev.athletimer.map.MapNetworkState
import com.luckydev.athletimer.map.OfflineMapRepository
import com.luckydev.athletimer.ui.AthletimerViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class StopwatchCoordinatorTest {

    private lateinit var context: Context
    private lateinit var clock: FakeMonotonicClock
    private lateinit var prefsRepo: FakePreferencesRepository
    private lateinit var historyRepo: FakeHistoryRepository
    private lateinit var tickSoundPlayer: FakeTickSoundPlayer
    private lateinit var voiceCoach: FakeVoiceCoach
    private lateinit var gpsRunTracker: GpsRunTracker
    private lateinit var mapRepo: OfflineMapRepository
    private lateinit var healthManager: HealthConnectManager
    private lateinit var engine: StopwatchEngine
    private var coordinator: StopwatchCoordinator? = null

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        clock = FakeMonotonicClock(nanos = 10_000_000_000L)
        prefsRepo = FakePreferencesRepository()
        historyRepo = FakeHistoryRepository()
        tickSoundPlayer = FakeTickSoundPlayer()
        voiceCoach = FakeVoiceCoach()
        gpsRunTracker = GpsRunTracker()
        mapRepo = OfflineMapRepository(
            context = context,
            backend = FakeOfflineMapBackend(),
            initialNetworkDetector = { MapNetworkState.ONLINE_WIFI }
        )
        healthManager = HealthConnectManager(context)
        engine = StopwatchEngine(clock = clock, initialDistance = SprintDistance.D100M)
    }

    @After
    fun tearDown() {
        coordinator?.let { coord ->
            runBlocking { coord.deleteAllUserData() }
        }
        healthManager.release()
        mapRepo.release()
        shadowOf(Looper.getMainLooper()).idle()
    }

    private fun buildCoordinator(): StopwatchCoordinator {
        return StopwatchCoordinator(
            appContext = context,
            engine = engine,
            gpsRunTracker = gpsRunTracker,
            historyRepository = historyRepo,
            preferencesRepository = prefsRepo,
            tickSoundPlayer = tickSoundPlayer,
            voiceCoach = voiceCoach,
            offlineMapRepository = mapRepo,
            healthConnectManager = healthManager,
            clock = clock
        ).also {
            coordinator = it
            drainMainLooper()
        }
    }

    private fun drainMainLooper() {
        repeat(4) {
            shadowOf(Looper.getMainLooper()).idle()
        }
    }

    @Test
    fun `start pause resume and stop track monotonic elapsed time and save run to fake history`() = runBlocking {
        val coord = buildCoordinator()
        assertTrue(coord.isReady.value)
        assertEquals(StopwatchStatus.READY, coord.state.value.status)

        // Start run
        coord.startOrResume()
        drainMainLooper()
        assertEquals(StopwatchStatus.RUNNING, coord.state.value.status)
        assertEquals(1, tickSoundPlayer.startWhistleCount)
        assertEquals(true, prefsRepo.lastSavedCheckpoint?.isRunning)

        // Advance fake clock 4.2s, pause
        clock.advanceMs(4_200L)
        coord.pause()
        drainMainLooper()
        assertEquals(StopwatchStatus.PAUSED, coord.state.value.status)
        assertEquals(4_200L, coord.state.value.elapsedMs)
        assertEquals(1, tickSoundPlayer.pauseToneCount)
        assertEquals(false, prefsRepo.lastSavedCheckpoint?.isRunning)

        // Advancing fake clock while paused must NOT count toward run time
        clock.advanceMs(9_000L)
        assertEquals(4_200L, engine.currentElapsedMs())

        // Resume and advance another 6.95s -> total 11,150 ms
        coord.startOrResume()
        drainMainLooper()
        assertEquals(StopwatchStatus.RUNNING, coord.state.value.status)
        clock.advanceMs(6_950L)

        // Stop and verify completed state, personal best flag, and saved history record
        val stopJob = coord.requestStop(respectConfirmation = false)
        stopJob?.join()
        drainMainLooper()

        assertEquals(StopwatchStatus.COMPLETED, coord.state.value.status)
        assertEquals(11_150L, coord.state.value.elapsedMs)
        assertTrue(coord.state.value.lastCompletedIsPersonalBest)
        assertEquals(1, tickSoundPlayer.finishFanfareCount)
        assertNull(prefsRepo.lastSavedCheckpoint)

        val saved = historyRepo.allSessions.first()
        assertEquals(1, saved.size)
        assertEquals(SprintDistance.D100M, saved.first().distance)
        assertEquals(11_150L, saved.first().elapsedTimeMs)
    }

    @Test
    fun `stop confirmation dialog gates stop until confirmed`() = runBlocking {
        prefsRepo = FakePreferencesRepository(
            initialSettings = AppSettings(stopConfirmation = true)
        )
        val coord = buildCoordinator()

        coord.startOrResume()
        clock.advanceMs(12_340L)
        coord.requestStop(respectConfirmation = true)
        drainMainLooper()

        // Should pause and show stop confirmation instead of stopping immediately
        assertTrue(coord.state.value.pendingStopConfirmation)
        assertEquals(StopwatchStatus.PAUSED, coord.state.value.status)
        assertEquals(0, historyRepo.allSessions.first().size)

        coord.confirmStop()
        drainMainLooper()
        assertFalse(coord.state.value.pendingStopConfirmation)
        assertEquals(StopwatchStatus.COMPLETED, coord.state.value.status)
        assertEquals(1, historyRepo.allSessions.first().size)
        assertEquals(12_340L, historyRepo.allSessions.first().first().elapsedTimeMs)
    }

    @Test
    fun `interrupted session snapshot is loaded on init and restores paused state cleanly`() = runBlocking {
        val interrupted = InterruptedSessionSnapshot(
            distance = SprintDistance.D200M,
            elapsedMs = 24_560L,
            wasRunning = true
        )
        prefsRepo = FakePreferencesRepository(interruptedSnapshot = interrupted)
        val coord = buildCoordinator()

        assertEquals(interrupted, coord.state.value.interruptedSession)

        coord.resumeInterruptedSession()
        drainMainLooper()

        assertNull(coord.state.value.interruptedSession)
        assertEquals(StopwatchStatus.PAUSED, coord.state.value.status)
        assertEquals(SprintDistance.D200M, coord.state.value.selectedDistance)
        assertEquals(24_560L, coord.state.value.elapsedMs)
        assertNotNull(prefsRepo.lastSavedCheckpoint)
        assertEquals(24_560L, prefsRepo.lastSavedCheckpoint?.accumulatedMs)

        // Resuming from restored pause continues seamlessly from 24,560 ms
        coord.startOrResume()
        clock.advanceMs(1_440L)
        val stopJob = coord.requestStop(respectConfirmation = false)
        stopJob?.join()
        drainMainLooper()

        assertEquals(26_000L, coord.state.value.elapsedMs)
        assertEquals(SprintDistance.D200M, historyRepo.allSessions.first().first().distance)
    }

    @Test
    fun `saveInterruptedSession and discardInterruptedSession persist or clear snapshot cleanly`() = runBlocking {
        val interruptedSave = InterruptedSessionSnapshot(
            distance = SprintDistance.D400M,
            elapsedMs = 53_210L,
            wasRunning = false
        )
        prefsRepo = FakePreferencesRepository(interruptedSnapshot = interruptedSave)
        val coord = buildCoordinator()

        coord.saveInterruptedSession()
        drainMainLooper()

        assertNull(coord.state.value.interruptedSession)
        val saved = historyRepo.allSessions.first()
        assertEquals(1, saved.size)
        assertEquals(SprintDistance.D400M, saved.first().distance)
        assertEquals(53_210L, saved.first().elapsedTimeMs)
        assertTrue(prefsRepo.clearedCheckpointCount >= 1)

        // Now verify discard path clears checkpoint without saving history
        val interruptedDiscard = InterruptedSessionSnapshot(
            distance = SprintDistance.D100M,
            elapsedMs = 9_500L,
            wasRunning = true
        )
        coordinator?.let { it.deleteAllUserData() }
        prefsRepo = FakePreferencesRepository(interruptedSnapshot = interruptedDiscard)
        historyRepo = FakeHistoryRepository()
        engine = StopwatchEngine(clock = clock, initialDistance = SprintDistance.D100M)
        val coord2 = buildCoordinator()

        coord2.discardInterruptedSession()
        drainMainLooper()
        assertNull(coord2.state.value.interruptedSession)
        assertEquals(0, historyRepo.allSessions.first().size)
        assertTrue(prefsRepo.clearedCheckpointCount >= 1)
    }

    @Test
    fun `volume keys apply strictly to sprint PBs respect music playback toggle and require setup completion`() = runBlocking {
        prefsRepo = FakePreferencesRepository(
            initialSettings = AppSettings(
                volumeControlsEnabled = true,
                volumeAllowWhenMusicPlaying = false
            )
        )
        val coord = buildCoordinator()
        val vm = AthletimerViewModel(
            coordinator = coord,
            historyRepository = historyRepo,
            preferencesRepository = prefsRepo,
            clock = clock
        )
        val ready = BackgroundReadinessState(
            hasFineLocation = true,
            hasBackgroundLocation = true,
            hasActivityRecognition = true,
            hasNotifications = true,
            isIgnoringBatteryOptimizations = true
        )

        // Sprint PB (100M) works when setup is complete and music is not playing
        assertTrue(
            vm.canInterceptVolumeKeys(
                isOnHomeScreen = true,
                isSplashVisible = false,
                isMusicPlaying = false,
                readiness = ready
            )
        )

        // Blocked when required permissions are incomplete
        assertFalse(
            vm.canInterceptVolumeKeys(
                isOnHomeScreen = true,
                isSplashVisible = false,
                isMusicPlaying = false,
                readiness = ready.copy(hasBackgroundLocation = false)
            )
        )

        // Blocked during music playback unless user explicitly enables volumeAllowWhenMusicPlaying
        assertFalse(
            vm.canInterceptVolumeKeys(
                isOnHomeScreen = true,
                isSplashVisible = false,
                isMusicPlaying = true,
                readiness = ready
            )
        )
        vm.setVolumeAllowWhenMusicPlaying(true)
        drainMainLooper()
        assertTrue(
            vm.canInterceptVolumeKeys(
                isOnHomeScreen = true,
                isSplashVisible = false,
                isMusicPlaying = true,
                readiness = ready
            )
        )

        // Volume keys NEVER intercept for Long Run or Target Run (Custom)
        vm.selectDistance(SprintDistance.LONG_RUN, "Locked")
        drainMainLooper()
        assertFalse(
            vm.canInterceptVolumeKeys(
                isOnHomeScreen = true,
                isSplashVisible = false,
                isMusicPlaying = false,
                readiness = ready
            )
        )
        vm.onVolumeUpPressed()
        drainMainLooper()
        assertEquals(StopwatchStatus.READY, coord.state.value.status)

        vm.selectCustomRun(targetMeters = 1000, useGps = true, lockedMessage = "Locked")
        drainMainLooper()
        assertFalse(
            vm.canInterceptVolumeKeys(
                isOnHomeScreen = true,
                isSplashVisible = false,
                isMusicPlaying = false,
                readiness = ready
            )
        )
        vm.onVolumeUpPressed()
        drainMainLooper()
        assertEquals(StopwatchStatus.READY, coord.state.value.status)
    }
}
