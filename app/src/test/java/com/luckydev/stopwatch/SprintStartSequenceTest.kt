package com.luckydev.stopwatch

import android.content.Context
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.luckydev.stopwatch.domain.model.AppSettings
import com.luckydev.stopwatch.domain.model.SprintDistance
import com.luckydev.stopwatch.domain.model.StopwatchStatus
import com.luckydev.stopwatch.domain.model.TickVolume
import com.luckydev.stopwatch.engine.DefaultRandomDelaySource
import com.luckydev.stopwatch.engine.RandomDelaySource
import com.luckydev.stopwatch.engine.SprintStartSequenceController
import com.luckydev.stopwatch.engine.StartSequencePhase
import com.luckydev.stopwatch.engine.StopwatchCoordinator
import com.luckydev.stopwatch.engine.StopwatchEngine
import com.luckydev.stopwatch.health.HealthConnectManager
import com.luckydev.stopwatch.location.GpsRunTracker
import com.luckydev.stopwatch.map.MapNetworkState
import com.luckydev.stopwatch.map.OfflineMapRepository
import com.luckydev.stopwatch.ui.AthletimerViewModel
import com.luckydev.stopwatch.ui.VolumeBannerType
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SprintStartSequenceTest {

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

    private fun TestScope.buildCoordinator(
        randomDelaySource: RandomDelaySource = RandomDelaySource { 2_250L }
    ): StopwatchCoordinator {
        val dispatcher = StandardTestDispatcher(testScheduler)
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
            clock = clock,
            randomDelaySource = randomDelaySource,
            mainDispatcher = dispatcher
        ).also {
            coordinator = it
            runCurrent()
        }
    }

    @Test
    fun `controller runs phases in exact order with configurable pause and injectable random delay`() = runTest {
        val events = mutableListOf<Pair<String, Long>>()
        val controller = SprintStartSequenceController(RandomDelaySource { 2_250L })

        val started = controller.start(
            scope = backgroundScope,
            marksPauseSec = 4,
            onPrepareAudio = { events.add("PREPARE" to testScheduler.currentTime) },
            onPhaseEntered = { phase -> events.add("PHASE:${phase.name}" to testScheduler.currentTime) },
            onGoSignal = { events.add("GO_SIGNAL" to testScheduler.currentTime) },
            onGoVisualFinished = { events.add("GO_DONE" to testScheduler.currentTime) }
        )
        assertTrue(started)
        runCurrent()
        assertEquals(
            listOf("PREPARE" to 0L, "PHASE:MARKS" to 0L),
            events
        )
        assertTrue(controller.isCountingDown)

        // Advance right up to 3999ms: still in MARKS
        advanceTimeBy(3_999L)
        runCurrent()
        assertEquals(2, events.size)

        // 4000ms hits SET
        advanceTimeBy(1L)
        runCurrent()
        assertEquals("PHASE:SET" to 4_000L, events.last())
        assertTrue(controller.isCountingDown)

        // Advance 2249ms into Set: still holding
        advanceTimeBy(2_249L)
        runCurrent()
        assertEquals("PHASE:SET" to 4_000L, events.last())

        // At 4000 + 2250 = 6250ms -> GO signal fires and countdown is complete
        advanceTimeBy(1L)
        runCurrent()
        assertFalse(controller.isCountingDown)
        assertTrue(events.contains("GO_SIGNAL" to 6_250L))
        assertTrue(events.contains("PHASE:GO" to 6_250L))

        advanceTimeBy(SprintStartSequenceController.GO_DISPLAY_DURATION_MS)
        runCurrent()
        assertEquals("GO_DONE" to 6_250L + SprintStartSequenceController.GO_DISPLAY_DURATION_MS, events.last())
    }

    @Test
    fun `default random delay source stays within 1500 to 3000 ms bounds and pause clamps`() {
        val source = DefaultRandomDelaySource(kotlin.random.Random(42))
        repeat(200) {
            val delayMs = source.nextSetDelayMs()
            assertTrue(
                "Expected delay within 1500..3000ms but got $delayMs",
                delayMs in DefaultRandomDelaySource.MIN_SET_DELAY_MS..DefaultRandomDelaySource.MAX_SET_DELAY_MS
            )
        }
        assertEquals(1, SprintStartSequenceController.clampMarksPauseSec(0))
        assertEquals(15, SprintStartSequenceController.clampMarksPauseSec(99))
    }

    @Test
    fun `stopwatch starts strictly at GO signal and excludes entire countdown duration`() = runTest {
        prefsRepo = FakePreferencesRepository(
            initialSettings = AppSettings(
                sprintStartSequenceEnabled = true,
                sprintStartMarksPauseSec = 3
            )
        )
        val coord = buildCoordinator(randomDelaySource = RandomDelaySource { 1_800L })

        coord.startOrResumeFromUi()
        runCurrent()

        // MARKS phase: timer must NOT be running and elapsed time must remain 0
        assertEquals(StartSequencePhase.MARKS, coord.state.value.startSequencePhase)
        assertTrue(coord.state.value.isStartSequenceCountingDown)
        assertTrue(coord.state.value.isTimerOrSequenceActive)
        assertEquals(StopwatchStatus.READY, coord.state.value.status)
        assertEquals(0L, engine.currentElapsedMs())

        clock.advanceMs(3_000L)
        advanceTimeBy(3_000L)
        runCurrent()

        // SET phase: timer still READY and 0ms even after monotonic clock advanced 3s
        assertEquals(StartSequencePhase.SET, coord.state.value.startSequencePhase)
        assertTrue(coord.state.value.isStartSequenceCountingDown)
        assertEquals(StopwatchStatus.READY, coord.state.value.status)
        assertEquals(0L, engine.currentElapsedMs())

        // Almost at GO (1799ms): still holding at 0ms
        clock.advanceMs(1_799L)
        advanceTimeBy(1_799L)
        runCurrent()
        assertEquals(StartSequencePhase.SET, coord.state.value.startSequencePhase)
        assertEquals(StopwatchStatus.READY, coord.state.value.status)
        assertEquals(0L, engine.currentElapsedMs())

        // Exact GO transition (+1ms): engine starts NOW at current monotonic timestamp (0ms elapsed)
        clock.advanceMs(1L)
        advanceTimeBy(1L)
        runCurrent()
        assertEquals(StartSequencePhase.GO, coord.state.value.startSequencePhase)
        assertFalse(coord.state.value.isStartSequenceCountingDown)
        assertEquals(StopwatchStatus.RUNNING, coord.state.value.status)
        assertEquals(0L, engine.currentElapsedMs())

        // Run for 1,234ms after GO: elapsed time must measure ONLY the 1,234ms after GO
        clock.advanceMs(500L)
        advanceTimeBy(500L)
        runCurrent()
        assertEquals(StartSequencePhase.GO, coord.state.value.startSequencePhase)

        clock.advanceMs(734L)
        advanceTimeBy(SprintStartSequenceController.GO_DISPLAY_DURATION_MS)
        runCurrent()
        assertEquals(StartSequencePhase.NONE, coord.state.value.startSequencePhase)
        assertEquals(1_234L, engine.currentElapsedMs())

        val stopJob = coord.requestStop(respectConfirmation = false)
        stopJob?.join()
        runCurrent()

        val saved = historyRepo.allSessions.first()
        assertEquals(1, saved.size)
        assertEquals(1_234L, saved.first().elapsedTimeMs)
    }

    @Test
    fun `cancelling during MARKS or SET aborts cleanly without starting timer or saving session`() = runTest {
        prefsRepo = FakePreferencesRepository(
            initialSettings = AppSettings(
                sprintStartSequenceEnabled = true,
                sprintStartMarksPauseSec = 4
            )
        )
        val coord = buildCoordinator(randomDelaySource = RandomDelaySource { 2_000L })

        // Start then cancel during MARKS (big Cancel button)
        coord.startOrResumeFromUi()
        runCurrent()
        assertEquals(StartSequencePhase.MARKS, coord.state.value.startSequencePhase)

        assertTrue(coord.cancelStartSequence(fromVolume = false))
        runCurrent()
        assertEquals(StartSequencePhase.NONE, coord.state.value.startSequencePhase)
        assertEquals(StopwatchStatus.READY, coord.state.value.status)
        assertEquals(0L, coord.state.value.elapsedMs)
        assertNull(prefsRepo.lastSavedCheckpoint)

        // Advance well past original countdown -> must never fire GO
        clock.advanceMs(10_000L)
        advanceTimeBy(10_000L)
        runCurrent()
        assertEquals(StopwatchStatus.READY, coord.state.value.status)
        assertEquals(0, historyRepo.allSessions.first().size)

        // Start again and simulate background / screen-off cancel during SET
        coord.startOrResumeFromUi()
        runCurrent()
        advanceTimeBy(4_000L)
        runCurrent()
        assertEquals(StartSequencePhase.SET, coord.state.value.startSequencePhase)

        assertTrue(coord.cancelStartSequence(fromVolume = false))
        runCurrent()
        assertEquals(StartSequencePhase.NONE, coord.state.value.startSequencePhase)
        assertEquals(StopwatchStatus.READY, coord.state.value.status)

        clock.advanceMs(5_000L)
        advanceTimeBy(5_000L)
        runCurrent()
        assertEquals(StopwatchStatus.READY, coord.state.value.status)
        assertEquals(0, historyRepo.allSessions.first().size)
    }

    @Test
    fun `tts cues prewarm and fall back to existing sound effects when tts is unavailable`() = runTest {
        // Part 1: TTS ready -> speaks localized words with louder GO and skips SFX fallback
        prefsRepo = FakePreferencesRepository(
            initialSettings = AppSettings(
                sprintStartSequenceEnabled = true,
                sprintStartMarksPauseSec = 2,
                tickSoundEnabled = true,
                tickVolume = TickVolume.LOW
            )
        )
        voiceCoach.ready = true
        val coordWithTts = buildCoordinator(randomDelaySource = RandomDelaySource { 1_500L })
        assertTrue(voiceCoach.prepareCount >= 1)

        coordWithTts.startOrResumeFromUi()
        runCurrent()
        advanceTimeBy(2_000L)
        runCurrent()
        advanceTimeBy(1_500L)
        runCurrent()

        assertEquals(3, voiceCoach.spokenSequenceCues.size)
        assertEquals("On your marks", voiceCoach.spokenSequenceCues[0].first)
        assertEquals("Set", voiceCoach.spokenSequenceCues[1].first)
        assertEquals("Go", voiceCoach.spokenSequenceCues[2].first)
        assertTrue(voiceCoach.spokenSequenceCues[2].second >= 0.85f)
        assertTrue(voiceCoach.spokenSequenceCues[2].second > voiceCoach.spokenSequenceCues[0].second)
        assertEquals(0, tickSoundPlayer.sequenceMarksCount)
        assertEquals(0, tickSoundPlayer.sequenceSetCount)
        assertEquals(0, tickSoundPlayer.sequenceGoCount)

        coordWithTts.requestStop(respectConfirmation = false)?.join()
        coordWithTts.deleteAllUserData()
        runCurrent()

        // Part 2: TTS unavailable -> falls back cleanly to TickSoundPlayer SFX + generated tones
        clock = FakeMonotonicClock(nanos = 20_000_000_000L)
        engine = StopwatchEngine(clock = clock, initialDistance = SprintDistance.D100M)
        prefsRepo = FakePreferencesRepository(
            initialSettings = AppSettings(
                sprintStartSequenceEnabled = true,
                sprintStartMarksPauseSec = 2,
                tickSoundEnabled = true,
                tickVolume = TickVolume.MEDIUM
            )
        )
        historyRepo = FakeHistoryRepository()
        tickSoundPlayer = FakeTickSoundPlayer()
        voiceCoach = FakeVoiceCoach().apply { ready = false }

        val coordFallback = buildCoordinator(randomDelaySource = RandomDelaySource { 1_600L })
        coordFallback.startOrResumeFromUi()
        runCurrent()
        assertEquals(1, tickSoundPlayer.sequenceMarksCount)
        assertEquals(0, tickSoundPlayer.sequenceSetCount)

        advanceTimeBy(2_000L)
        runCurrent()
        assertEquals(1, tickSoundPlayer.sequenceSetCount)
        assertEquals(0, tickSoundPlayer.sequenceGoCount)

        advanceTimeBy(1_600L)
        runCurrent()
        assertEquals(1, tickSoundPlayer.sequenceGoCount)
        assertTrue(tickSoundPlayer.recordedSequenceVolumes.last() >= 0.85f)
        assertTrue(voiceCoach.spokenSequenceCues.isEmpty())
        assertEquals(StopwatchStatus.RUNNING, coordFallback.state.value.status)

        coordFallback.requestStop(respectConfirmation = false)?.join()
        runCurrent()
    }

    @Test
    fun `default is OFF, long run excludes start sequence, custom supports it, and volume keys respect countdown`() = runTest {
        assertFalse(AppSettings().sprintStartSequenceEnabled)
        assertEquals(4, AppSettings().sprintStartMarksPauseSec)

        prefsRepo = FakePreferencesRepository(
            initialSettings = AppSettings(
                sprintStartSequenceEnabled = false,
                volumeControlsEnabled = true,
                volumeAllowWhenMusicPlaying = true
            )
        )
        val coord = buildCoordinator(randomDelaySource = RandomDelaySource { 1_500L })
        val vm = AthletimerViewModel(
            coordinator = coord,
            historyRepository = historyRepo,
            preferencesRepository = prefsRepo,
            clock = clock
        )

        // Default OFF -> UI state false
        assertFalse(coord.state.value.sprintStartSequenceEnabled)

        // Per-run toggle switches ON for 100M sprint without mutating global setting
        vm.toggleRunStartSequence()
        runCurrent()
        assertTrue(coord.state.value.sprintStartSequenceEnabled)
        assertFalse(prefsRepo.getInitialSettings().sprintStartSequenceEnabled)

        // Grant mandatory permissions and battery exemption in Robolectric so real readiness checks pass
        val app = context.applicationContext as android.app.Application
        shadowOf(app).grantPermissions(
            android.Manifest.permission.ACCESS_FINE_LOCATION,
            android.Manifest.permission.ACCESS_COARSE_LOCATION,
            android.Manifest.permission.ACCESS_BACKGROUND_LOCATION,
            android.Manifest.permission.ACTIVITY_RECOGNITION,
            android.Manifest.permission.POST_NOTIFICATIONS
        )
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as android.os.PowerManager
        shadowOf(powerManager).setIgnoringBatteryOptimizations(context.packageName, true)
        coord.refreshBackgroundReadiness()
        runCurrent()

        // Volume Up initiates sequence when enabled; repeat Volume Up during countdown is ignored;
        // Volume Down cancels countdown cleanly and shows SEQUENCE_CANCELLED banner.
        assertTrue(vm.canInterceptVolumeKeys(isOnHomeScreen = true, isSplashVisible = false))
        vm.onVolumeUpPressed()
        runCurrent()
        assertEquals(StartSequencePhase.MARKS, coord.state.value.startSequencePhase)
        assertEquals(StopwatchStatus.READY, coord.state.value.status)

        clock.advanceMs(200L)
        vm.onVolumeUpPressed()
        runCurrent()
        assertEquals(StartSequencePhase.MARKS, coord.state.value.startSequencePhase)

        vm.onVolumeDownPressed()
        runCurrent()
        assertEquals(StartSequencePhase.NONE, coord.state.value.startSequencePhase)
        assertEquals(StopwatchStatus.READY, coord.state.value.status)
        assertEquals(VolumeBannerType.SEQUENCE_CANCELLED, coord.state.value.volumeBanner?.type)
        assertEquals(0, historyRepo.allSessions.first().size)

        // Long run excludes start sequence completely
        vm.selectDistance(SprintDistance.LONG_RUN, "Locked")
        runCurrent()
        assertFalse(coord.state.value.sprintStartSequenceEnabled)
        vm.toggleRunStartSequence()
        runCurrent()
        assertFalse(coord.state.value.sprintStartSequenceEnabled)

        // Custom target run supports per-run start sequence and starts countdown before GO
        vm.selectCustomRun(targetMeters = 600, useGps = false, lockedMessage = "Locked")
        runCurrent()
        vm.toggleRunStartSequence()
        runCurrent()
        assertTrue(coord.state.value.sprintStartSequenceEnabled)
        vm.onStartOrResumeClicked()
        runCurrent()
        assertEquals(StartSequencePhase.MARKS, coord.state.value.startSequencePhase)
        assertEquals(StopwatchStatus.READY, coord.state.value.status)
        vm.cancelStartSequence(fromVolume = false)
        runCurrent()
    }
}
