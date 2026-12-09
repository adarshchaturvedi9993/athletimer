package com.example

import android.app.Application
import android.content.Context
import android.os.Looper
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.audio.SoundPoolTickPlayer
import com.example.audio.TickSoundPlayer
import com.example.audio.VoiceCoach
import com.example.data.local.AthletimerDatabase
import com.example.data.local.PreferencesRepository
import com.example.data.repository.HistoryRepository
import com.example.domain.model.RoutePoint
import com.example.domain.model.SprintDistance
import com.example.domain.model.StopwatchStatus
import com.example.engine.MonotonicClock
import com.example.engine.StopwatchCoordinator
import com.example.engine.StopwatchEngine
import com.example.health.HealthConnectManager
import com.example.location.GpsRunTracker
import com.example.map.OfflineSatelliteTileRepository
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
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class StopwatchAndAudioTest {

    private class FakeClock(var nanos: Long = 10_000_000_000L) : MonotonicClock {
        override fun elapsedNanos(): Long = nanos
        fun advanceMs(ms: Long) {
            nanos += ms * 1_000_000L
        }
    }

    private class SpyTickSoundPlayer : TickSoundPlayer {
        var tickCount = 0
        var lastTickVolume = 0f
        var startWhistleCount = 0
        var pauseToneCount = 0
        var finishFanfareCount = 0
        var milestoneCount = 0
        var uiClickCount = 0
        var stopAllCount = 0
        var released = false

        override fun playTick(volume: Float) {
            tickCount++
            lastTickVolume = volume
        }

        override fun playMilestoneChime(volume: Float) {
            milestoneCount++
        }

        override fun playStartWhistle(volume: Float) {
            startWhistleCount++
        }

        override fun playPauseTone(volume: Float) {
            pauseToneCount++
        }

        override fun playFinishFanfare(volume: Float) {
            finishFanfareCount++
        }

        override fun playPaceGoodCue(volume: Float) = Unit
        override fun playPaceSlowCue(volume: Float) = Unit
        override fun playStretchTransition(volume: Float) = Unit
        override fun playCountdownPip(volume: Float, urgent: Boolean) = Unit

        override fun playUiClick(volume: Float) {
            uiClickCount++
        }

        override fun stopAll() {
            stopAllCount++
        }

        override fun release() {
            released = true
        }
    }

    private class NoOpVoiceCoach : VoiceCoach {
        val spokenCues = mutableListOf<String>()
        var stopped = false
        var released = false

        override fun speakCue(text: String, flush: Boolean) {
            spokenCues += text
        }

        override fun speakCountdown(secondsLeft: Int) = Unit

        override fun stop() {
            stopped = true
        }

        override fun release() {
            released = true
        }
    }

    private lateinit var context: Context
    private lateinit var db: AthletimerDatabase
    private lateinit var historyRepository: HistoryRepository
    private lateinit var preferencesRepository: PreferencesRepository
    private var coordinator: StopwatchCoordinator? = null

    @Before
    fun setup() = runBlocking {
        context = ApplicationProvider.getApplicationContext<Application>()
        db = Room.inMemoryDatabaseBuilder(context, AthletimerDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        historyRepository = HistoryRepository(db.stopwatchSessionDao())
        preferencesRepository = PreferencesRepository(context)
        preferencesRepository.resetSettings()
        preferencesRepository.clearActiveSessionCheckpoint()
    }

    @After
    fun tearDown() = runBlocking {
        coordinator?.release()
        coordinator = null
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        preferencesRepository.clearActiveSessionCheckpoint()
        preferencesRepository.resetSettings()
        db.close()
    }

    private fun waitUntil(timeoutMs: Long = 3_000L, predicate: () -> Boolean) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            if (predicate()) return
            Thread.sleep(15L)
        }
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        assertTrue("Condition timed out after ${timeoutMs}ms", predicate())
    }

    @Test
    fun `stopwatch engine handles idempotency clock monotonicity restorePaused and reset`() {
        val clock = FakeClock(nanos = 50_000_000_000L)
        val engine = StopwatchEngine(clock = clock)

        // Reset when already READY & 0 returns false
        assertFalse(engine.reset())

        assertTrue(engine.start())
        // Duplicate start while running must return false without resetting startNanos
        clock.advanceMs(500L)
        assertFalse(engine.start())
        assertEquals(500L, engine.currentElapsedMs())

        // Backward clock glitch must never produce negative elapsed time
        clock.nanos -= 2_000_000_000L
        assertEquals(0L, engine.currentElapsedMs())
        clock.nanos += 2_000_000_000L
        assertEquals(500L, engine.currentElapsedMs())

        // Restore paused session and resume accurately
        engine.restorePaused(SprintDistance.CUSTOM, elapsedMs = 45_250L)
        val restored = engine.snapshot()
        assertEquals(StopwatchStatus.PAUSED, restored.status)
        assertEquals(SprintDistance.CUSTOM, restored.distance)
        assertEquals(45_250L, restored.elapsedMs)
        assertFalse(engine.pause())

        assertTrue(engine.resume())
        clock.advanceMs(1_750L)
        val stoppedMs = engine.stop()
        assertEquals(47_000L, stoppedMs)
        assertNull(engine.stop())

        assertTrue(engine.reset())
        assertEquals(StopwatchStatus.READY, engine.snapshot().status)
        assertEquals(0L, engine.currentElapsedMs())
    }

    @Test
    fun `mechanical tick wav raw asset is valid and SoundPoolTickPlayer handles full lifecycle safely`() {
        context.resources.openRawResource(R.raw.tick_mechanical).use { stream ->
            val header = ByteArray(12)
            assertEquals(12, stream.read(header))
            assertEquals("RIFF", String(header, 0, 4, Charsets.US_ASCII))
            assertEquals("WAVE", String(header, 8, 4, Charsets.US_ASCII))
        }

        val player = SoundPoolTickPlayer(context)
        player.playTick(0.8f)
        player.playStartWhistle(0.9f)
        player.playPauseTone(0.7f)
        player.playMilestoneChime(1.0f)
        player.playFinishFanfare(1.0f)
        player.playPaceGoodCue(0.8f)
        player.playPaceSlowCue(0.8f)
        player.playStretchTransition(0.7f)
        player.playCountdownPip(0.7f, urgent = true)
        player.playUiClick(0.5f)
        player.stopAll()
        player.release()
        // Post-release calls must remain safe no-ops
        player.playTick(0.5f)
        player.stopAll()
    }

    @Test
    fun `coordinator enforces stop confirmation clamps custom config persists to Room and releases cleanly`() = runBlocking {
        preferencesRepository.setStopConfirmation(true)
        preferencesRepository.setTickSoundEnabled(true)

        val clock = FakeClock()
        val engine = StopwatchEngine(clock = clock)
        val gpsTracker = GpsRunTracker()
        val tickSpy = SpyTickSoundPlayer()
        val voiceSpy = NoOpVoiceCoach()

        val coord = StopwatchCoordinator(
            appContext = context,
            engine = engine,
            gpsRunTracker = gpsTracker,
            historyRepository = historyRepository,
            preferencesRepository = preferencesRepository,
            tickSoundPlayer = tickSpy,
            voiceCoach = voiceSpy,
            offlineMapRepository = OfflineSatelliteTileRepository(context),
            healthConnectManager = HealthConnectManager(context)
        )
        coordinator = coord

        waitUntil { coord.isReady.value && coord.settings.value.stopConfirmation }

        // Clamp out-of-range custom target parameters
        coord.selectCustomRun(targetMeters = 999_999, useGps = false, targetTimeSeconds = 999_999)
        assertEquals(SprintDistance.CUSTOM, coord.state.value.selectedDistance)
        assertEquals(100_000, coord.state.value.customTargetMeters)
        assertEquals(86_400, coord.state.value.customTargetTimeSeconds)
        assertFalse(coord.isCurrentSessionGpsTracked())

        // Switch to 100M sprint and start run
        coord.selectDistance(SprintDistance.D100M)
        coord.startOrResume()
        assertEquals(StopwatchStatus.RUNNING, coord.state.value.status)
        assertTrue(tickSpy.startWhistleCount >= 1)

        // Advance time >= 1 second so session has real elapsed duration and audio ticks fire
        clock.advanceMs(1_550L)
        coord.playPreviewTick(0.8f)
        assertTrue(tickSpy.tickCount >= 1)

        // Blocked distance change while running emits feedback message
        coord.selectDistance(SprintDistance.D200M, lockedMessage = "Stop timer first")
        assertEquals(SprintDistance.D100M, coord.state.value.selectedDistance)

        // Request stop with stopConfirmation=true -> pauses and opens confirmation instead of immediate finalize
        coord.requestStop(respectConfirmation = true)
        assertEquals(StopwatchStatus.PAUSED, coord.state.value.status)
        assertTrue(coord.state.value.pendingStopConfirmation)
        assertEquals(0, historyRepository.totalSessionCount.first())

        // Confirm stop -> completes, plays finish fanfare, clears checkpoint, and saves session in Room
        coord.confirmStop()
        assertFalse(coord.state.value.pendingStopConfirmation)
        assertEquals(StopwatchStatus.COMPLETED, coord.state.value.status)
        assertTrue(tickSpy.finishFanfareCount >= 1)

        waitUntil {
            runBlocking {
                historyRepository.totalSessionCount.first() == 1 &&
                    preferencesRepository.readInterruptedSession(android.os.SystemClock.elapsedRealtime()) == null
            }
        }
        val saved = historyRepository.allSessions.first().single()
        assertEquals(SprintDistance.D100M, saved.distance)
        assertEquals(1_550L, saved.elapsedTimeMs)
        assertNull(preferencesRepository.readInterruptedSession(android.os.SystemClock.elapsedRealtime()))

        coord.stopAudio()
        assertTrue(tickSpy.stopAllCount >= 1)
        assertTrue(voiceSpy.stopped)

        coord.release()
        assertNotNull(RoutePoint(0.0, 0.0, 0.0, 0.0))
    }
}
