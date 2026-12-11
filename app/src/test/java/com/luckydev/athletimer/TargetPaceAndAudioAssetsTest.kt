package com.luckydev.athletimer

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.luckydev.athletimer.domain.model.SprintDistance
import com.luckydev.athletimer.engine.TargetPaceEvaluator
import com.luckydev.athletimer.ui.HapticPattern
import com.luckydev.athletimer.ui.HistoryFilter
import com.luckydev.athletimer.ui.TargetPaceStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TargetPaceAndAudioAssetsTest {

    private lateinit var context: Context

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
    }

    @Test
    fun `target pace evaluator emits distinct haptics for well timed vs slower pace`() {
        val tooEarly = TargetPaceEvaluator.evaluate(
            targetMeters = 800,
            targetTimeSeconds = 200,
            elapsedRunMs = 3_000L,
            exactMeters = 15,
            currentPaceSecPerKm = 250,
            avgPaceSecPerKm = 250,
            previousStatus = TargetPaceStatus.NONE,
            lastOnPaceAlertAtMs = 0L,
            lastSlowerAlertAtMs = 0L,
            nowRealtimeMs = 10_000L
        )
        assertNull(tooEarly)

        val onPace = requireNotNull(
            TargetPaceEvaluator.evaluate(
                targetMeters = 800,
                targetTimeSeconds = 200,
                elapsedRunMs = 12_000L,
                exactMeters = 45,
                currentPaceSecPerKm = 252,
                avgPaceSecPerKm = 252,
                previousStatus = TargetPaceStatus.NONE,
                lastOnPaceAlertAtMs = 0L,
                lastSlowerAlertAtMs = 0L,
                nowRealtimeMs = 20_000L
            )
        )
        assertEquals(TargetPaceStatus.ON_PACE, onPace.status)
        assertEquals(HapticPattern.PACE_ON_TARGET, onPace.hapticToEmit)

        // Staying ON_PACE within repeat cooldown suppresses repeat haptic
        val quietOnPace = requireNotNull(
            TargetPaceEvaluator.evaluate(
                targetMeters = 800,
                targetTimeSeconds = 200,
                elapsedRunMs = 18_000L,
                exactMeters = 65,
                currentPaceSecPerKm = 250,
                avgPaceSecPerKm = 250,
                previousStatus = onPace.status,
                lastOnPaceAlertAtMs = onPace.updatedOnPaceAlertAtMs,
                lastSlowerAlertAtMs = 0L,
                nowRealtimeMs = 20_000L + TargetPaceEvaluator.WELL_TIMED_REPEAT_MS - 1_000L
            )
        )
        assertNull(quietOnPace.hapticToEmit)

        // Past repeat cooldown, repeat well-timed haptic emits cleanly
        val repeatOnPace = requireNotNull(
            TargetPaceEvaluator.evaluate(
                targetMeters = 800,
                targetTimeSeconds = 200,
                elapsedRunMs = 28_000L,
                exactMeters = 105,
                currentPaceSecPerKm = 250,
                avgPaceSecPerKm = 250,
                previousStatus = onPace.status,
                lastOnPaceAlertAtMs = onPace.updatedOnPaceAlertAtMs,
                lastSlowerAlertAtMs = 0L,
                nowRealtimeMs = 20_000L + TargetPaceEvaluator.WELL_TIMED_REPEAT_MS
            )
        )
        assertEquals(HapticPattern.PACE_ON_TARGET, repeatOnPace.hapticToEmit)

        val slower = requireNotNull(
            TargetPaceEvaluator.evaluate(
                targetMeters = 800,
                targetTimeSeconds = 200,
                elapsedRunMs = 22_000L,
                exactMeters = 75,
                currentPaceSecPerKm = 280,
                avgPaceSecPerKm = 270,
                previousStatus = onPace.status,
                lastOnPaceAlertAtMs = onPace.updatedOnPaceAlertAtMs,
                lastSlowerAlertAtMs = 0L,
                nowRealtimeMs = 24_000L
            )
        )
        assertEquals(TargetPaceStatus.SLOWER, slower.status)
        assertEquals(HapticPattern.PACE_SLOWER_ALERT, slower.hapticToEmit)

        // Staying SLOWER within SLOWER_REPEAT_MS suppresses repeat buzz until cooldown elapses
        val quietSlower = requireNotNull(
            TargetPaceEvaluator.evaluate(
                targetMeters = 800,
                targetTimeSeconds = 200,
                elapsedRunMs = 25_000L,
                exactMeters = 82,
                currentPaceSecPerKm = 285,
                avgPaceSecPerKm = 275,
                previousStatus = slower.status,
                lastOnPaceAlertAtMs = slower.updatedOnPaceAlertAtMs,
                lastSlowerAlertAtMs = slower.updatedSlowerAlertAtMs,
                nowRealtimeMs = 24_000L + TargetPaceEvaluator.SLOWER_REPEAT_MS - 1_000L
            )
        )
        assertNull(quietSlower.hapticToEmit)

        val recoveredAhead = requireNotNull(
            TargetPaceEvaluator.evaluate(
                targetMeters = 800,
                targetTimeSeconds = 200,
                elapsedRunMs = 30_000L,
                exactMeters = 115,
                currentPaceSecPerKm = 235,
                avgPaceSecPerKm = 255,
                previousStatus = slower.status,
                lastOnPaceAlertAtMs = slower.updatedOnPaceAlertAtMs,
                lastSlowerAlertAtMs = slower.updatedSlowerAlertAtMs,
                nowRealtimeMs = 32_000L
            )
        )
        assertEquals(TargetPaceStatus.AHEAD, recoveredAhead.status)
        assertEquals(HapticPattern.PACE_ON_TARGET, recoveredAhead.hapticToEmit)

        val fallbackEval = requireNotNull(
            TargetPaceEvaluator.evaluate(
                targetMeters = 1000,
                targetTimeSeconds = 300,
                elapsedRunMs = 18_000L,
                exactMeters = 50,
                currentPaceSecPerKm = 0,
                avgPaceSecPerKm = 0,
                previousStatus = TargetPaceStatus.NONE,
                lastOnPaceAlertAtMs = 0L,
                lastSlowerAlertAtMs = 0L,
                nowRealtimeMs = 40_000L
            )
        )
        assertEquals(TargetPaceStatus.SLOWER, fallbackEval.status)
        assertEquals(HapticPattern.PACE_SLOWER_ALERT, fallbackEval.hapticToEmit)
    }

    @Test
    fun `target pace evaluator ignores invalid targets and sub-threshold distance`() {
        assertNull(
            TargetPaceEvaluator.evaluate(
                targetMeters = 0,
                targetTimeSeconds = 200,
                elapsedRunMs = 20_000L,
                exactMeters = 50,
                currentPaceSecPerKm = 250,
                avgPaceSecPerKm = 250,
                previousStatus = TargetPaceStatus.NONE,
                lastOnPaceAlertAtMs = 0L,
                lastSlowerAlertAtMs = 0L,
                nowRealtimeMs = 20_000L
            )
        )
        assertNull(
            TargetPaceEvaluator.evaluate(
                targetMeters = 800,
                targetTimeSeconds = 200,
                elapsedRunMs = 20_000L,
                exactMeters = TargetPaceEvaluator.MIN_DISTANCE_METERS - 1,
                currentPaceSecPerKm = 250,
                avgPaceSecPerKm = 250,
                previousStatus = TargetPaceStatus.NONE,
                lastOnPaceAlertAtMs = 0L,
                lastSlowerAlertAtMs = 0L,
                nowRealtimeMs = 20_000L
            )
        )
    }

    @Test
    fun `target run naming and studio wav sfx raw resources are bundled cleanly`() {
        assertEquals("TARGET RUN", SprintDistance.CUSTOM.title)
        assertEquals("LONG RUN", SprintDistance.LONG_RUN.title)
        assertEquals("TARGET", HistoryFilter.CUSTOM.label)

        val rawResIds = listOf(
            R.raw.sfx_run_complete,
            R.raw.sfx_target_reached,
            R.raw.sfx_start_pulse,
            R.raw.sfx_pause_tone,
            R.raw.sfx_pace_slow,
            R.raw.sfx_pace_good,
            R.raw.sfx_ui_tap
        )
        rawResIds.forEach { resId ->
            context.resources.openRawResource(resId).use { stream ->
                val header = ByteArray(4)
                val read = stream.read(header)
                assertEquals(4, read)
                assertEquals("RIFF", String(header, Charsets.US_ASCII))
            }
        }
        assertTrue(rawResIds.size == 7)
    }
}
