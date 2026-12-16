package com.luckydev.deltarun

import android.content.Context
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.luckydev.deltarun.data.local.InterruptedSessionSnapshot
import com.luckydev.deltarun.domain.model.AppSettings
import com.luckydev.deltarun.domain.model.SprintDistance
import com.luckydev.deltarun.domain.model.StopwatchStatus
import com.luckydev.deltarun.engine.StopwatchCoordinator
import com.luckydev.deltarun.engine.StopwatchEngine
import com.luckydev.deltarun.health.HealthConnectManager
import com.luckydev.deltarun.location.BackgroundReadinessState
import com.luckydev.deltarun.location.GpsRunTracker
import com.luckydev.deltarun.map.MapNetworkState
import com.luckydev.deltarun.map.OfflineMapRepository
import com.luckydev.deltarun.ui.DeltaRunViewModel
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
    fun `volume keys reliably start pause resume and stop across Sprints Target Run and Long Run`() = runBlocking {
        prefsRepo = FakePreferencesRepository(
            initialSettings = AppSettings(
                volumeControlsEnabled = true,
                volumeAllowWhenMusicPlaying = false,
                stopConfirmation = false
            )
        )
        val coord = buildCoordinator()
        val vm = DeltaRunViewModel(
            coordinator = coord,
            historyRepository = historyRepo,
            preferencesRepository = prefsRepo,
            clock = clock
        )
        val noLocation = BackgroundReadinessState()
        val fineOnly = BackgroundReadinessState(hasFineLocation = true)

        // Offline 100M Sprint works even without background location / Health Connect
        assertTrue(
            vm.canInterceptVolumeKeys(
                isOnHomeScreen = true,
                isSplashVisible = false,
                isMusicPlaying = false,
                readiness = noLocation
            )
        )

        // Idle sprint start respects media playback toggle
        assertFalse(
            vm.canInterceptVolumeKeys(
                isOnHomeScreen = true,
                isSplashVisible = false,
                isMusicPlaying = true,
                readiness = noLocation
            )
        )
        vm.onVolumeUpPressed(noLocation)
        drainMainLooper()
        assertEquals(StopwatchStatus.RUNNING, coord.state.value.status)

        // While active, audio/TTS isMusicActive MUST NOT block pause or stop
        assertTrue(
            vm.canInterceptVolumeKeys(
                isOnHomeScreen = true,
                isSplashVisible = false,
                isMusicPlaying = true,
                readiness = noLocation
            )
        )
        clock.advanceMs(1_500L)
        vm.onVolumeUpPressed(noLocation)
        drainMainLooper()
        assertEquals(StopwatchStatus.PAUSED, coord.state.value.status)

        clock.advanceMs(500L)
        vm.onVolumeUpPressed(noLocation)
        drainMainLooper()
        assertEquals(StopwatchStatus.RUNNING, coord.state.value.status)

        clock.advanceMs(1_000L)
        vm.onVolumeDownPressed()
        drainMainLooper()
        assertEquals(StopwatchStatus.COMPLETED, coord.state.value.status)

        // Long Run requires foreground location before READY start, then works reliably
        vm.selectDistance(SprintDistance.LONG_RUN, "Locked")
        drainMainLooper()
        assertFalse(
            vm.canInterceptVolumeKeys(
                isOnHomeScreen = true,
                isSplashVisible = false,
                isMusicPlaying = false,
                readiness = noLocation
            )
        )
        assertTrue(
            vm.canInterceptVolumeKeys(
                isOnHomeScreen = true,
                isSplashVisible = false,
                isMusicPlaying = false,
                readiness = fineOnly
            )
        )
        vm.onVolumeUpPressed(fineOnly)
        drainMainLooper()
        assertEquals(StopwatchStatus.RUNNING, coord.state.value.status)
        clock.advanceMs(500L)
        vm.onVolumeDownPressed()
        drainMainLooper()
        assertEquals(StopwatchStatus.COMPLETED, coord.state.value.status)

        // Target Run (indoor time-only) works offline and supports Stop Confirmation via Vol-
        vm.setStopConfirmation(true)
        vm.selectCustomRun(targetMeters = 0, targetTimeSeconds = 120, useGps = false, lockedMessage = "Locked")
        drainMainLooper()
        vm.onVolumeUpPressed(noLocation)
        drainMainLooper()
        assertEquals(StopwatchStatus.RUNNING, coord.state.value.status)

        clock.advanceMs(3_000L)
        vm.onVolumeDownPressed()
        drainMainLooper()
        assertTrue(coord.state.value.pendingStopConfirmation)
        assertEquals(StopwatchStatus.PAUSED, coord.state.value.status)

        clock.advanceMs(300L)
        vm.onVolumeDownPressed()
        drainMainLooper()
        assertFalse(coord.state.value.pendingStopConfirmation)
        assertEquals(StopwatchStatus.COMPLETED, coord.state.value.status)
    }

    @Test
    fun `target run supports time-only indoor goals milestone detection and personal best consistency`() = runBlocking {
        prefsRepo = FakePreferencesRepository(
            initialSettings = AppSettings(
                stopConfirmation = false,
                showCentiseconds = false
            )
        )
        val coord = buildCoordinator()
        coord.selectCustomRun(
            targetMeters = 0,
            useGps = false,
            lockedMessage = "Locked",
            targetTimeSeconds = 5
        )
        drainMainLooper()
        assertEquals(0, coord.state.value.customTargetMeters)
        assertEquals(5, coord.state.value.customTargetTimeSeconds)
        assertFalse(coord.state.value.isGpsActiveForCurrentRun)

        coord.startOrResume()
        drainMainLooper()
        assertEquals(StopwatchStatus.RUNNING, coord.state.value.status)

        // Advance past 5s target time and let loop tick evaluate milestone
        clock.advanceMs(5_200L)
        coord.onAppBackgrounded()
        assertEquals(StopwatchStatus.RUNNING, coord.state.value.status)

        val stopJob = coord.requestStop(respectConfirmation = false)
        stopJob?.join()
        drainMainLooper()

        assertEquals(StopwatchStatus.COMPLETED, coord.state.value.status)
        assertEquals(5_200L, coord.state.value.elapsedMs)
        assertTrue(coord.state.value.lastCompletedIsPersonalBest)

        val saved = historyRepo.allSessions.first()
        assertEquals(1, saved.size)
        assertEquals(0, saved.first().targetMeters)
        assertEquals(5, saved.first().targetTimeSeconds)
        assertTrue(
            com.luckydev.deltarun.engine.StopwatchSessionLogic.findCustomPersonalBestIds(saved)
                .contains(saved.first().id)
        )
    }
}
