package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AthletimerDatabase
import com.example.data.repository.HistoryRepository
import com.example.domain.model.SprintDistance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    private lateinit var context: Context
    private lateinit var db: AthletimerDatabase
    private lateinit var repository: HistoryRepository

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AthletimerDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = HistoryRepository(db.stopwatchSessionDao())
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `app identity matches Athletimer com luckydev stopwatch and version 2_0_0`() {
        assertEquals("Athletimer", context.getString(R.string.app_name))
        assertEquals("com.luckydev.stopwatch", BuildConfig.APPLICATION_ID)
        assertEquals(2, BuildConfig.VERSION_CODE)
        assertEquals("2.0.0", BuildConfig.VERSION_NAME)
    }

    @Test
    fun `ads ui state and history ui state represent loading empty and ready states`() {
        val initialAds = com.example.ads.AdsUiState()
        assertEquals(com.example.ads.AdLoadStatus.IDLE, initialAds.rewardedStatus)
        assertEquals(com.example.ads.AdLoadStatus.IDLE, initialAds.rewardedInterstitialStatus)
        assertEquals(true, initialAds.isNetworkConnected)

        val loadingState: com.example.ui.HistoryUiState = com.example.ui.HistoryUiState.Loading
        val emptyState: com.example.ui.HistoryUiState = com.example.ui.HistoryUiState.Empty(hasAnySessions = false)
        assertEquals(true, loadingState is com.example.ui.HistoryUiState.Loading)
        assertEquals(false, (emptyState as com.example.ui.HistoryUiState.Empty).hasAnySessions)
    }

    @Test
    fun `personal best is calculated per distance and updates when deleted`() = runTest {
        val fast100Id = repository.saveSession(SprintDistance.D100M, 11_240L, timestampMs = 1_000L)
        val slower100Id = repository.saveSession(SprintDistance.D100M, 12_100L, timestampMs = 2_000L)
        repository.saveSession(SprintDistance.D200M, 23_450L, timestampMs = 3_000L)

        assertEquals(11_240L, repository.getPersonalBest(SprintDistance.D100M).first()?.elapsedTimeMs)
        assertEquals(23_450L, repository.getPersonalBest(SprintDistance.D200M).first()?.elapsedTimeMs)
        assertNull(repository.getPersonalBest(SprintDistance.D400M).first())

        // Delete the fastest 100M record; second fastest becomes new PB
        repository.deleteSession(fast100Id)
        assertEquals(12_100L, repository.getPersonalBest(SprintDistance.D100M).first()?.elapsedTimeMs)

        // Delete remaining 100M record; PB becomes null again
        repository.deleteSession(slower100Id)
        assertNull(repository.getPersonalBest(SprintDistance.D100M).first())
    }

    @Test
    fun `warmup has 5 exercises with 3D avatar LeftRight cues and cooldown has 7 exercises totaling 10 minutes`() {
        assertEquals(5, com.example.ui.screens.LongRunWarmUpExercises.size)
        com.example.ui.screens.LongRunWarmUpExercises.forEach { exercise ->
            org.junit.Assert.assertTrue(exercise.leftRightStartCue.isNotBlank())
            org.junit.Assert.assertTrue(exercise.voiceStartCue.isNotBlank())
            if (exercise.switchSidesHalfway) {
                org.junit.Assert.assertFalse(exercise.leftRightSwitchCue.isNullOrBlank())
                org.junit.Assert.assertFalse(exercise.voiceSwitchCue.isNullOrBlank())
            }
        }
        assertEquals(7, com.example.ui.screens.LongRunCoolDownExercises.size)
        assertEquals(600, com.example.ui.screens.LongRunCoolDownExercises.sumOf { it.durationSeconds })
        com.example.ui.screens.LongRunCoolDownExercises.forEach { exercise ->
            org.junit.Assert.assertTrue(exercise.leftRightStartCue.isNotBlank())
            org.junit.Assert.assertTrue(exercise.voiceStartCue.isNotBlank())
            if (exercise.switchSidesHalfway) {
                org.junit.Assert.assertFalse(exercise.leftRightSwitchCue.isNullOrBlank())
                org.junit.Assert.assertFalse(exercise.voiceSwitchCue.isNullOrBlank())
            }
        }
    }
}
