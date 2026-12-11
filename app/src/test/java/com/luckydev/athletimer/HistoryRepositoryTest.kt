package com.luckydev.athletimer

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.luckydev.athletimer.data.local.AthletimerDatabase
import com.luckydev.athletimer.data.repository.HistoryRepository
import com.luckydev.athletimer.domain.model.SprintDistance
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
class HistoryRepositoryTest {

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
    fun `personal best is calculated per distance and updates when deleted`() = runTest {
        val fast100Id = repository.saveSession(SprintDistance.D100M, 11_240L, timestampMs = 1_000L)
        val slower100Id = repository.saveSession(SprintDistance.D100M, 12_100L, timestampMs = 2_000L)
        repository.saveSession(SprintDistance.D200M, 23_450L, timestampMs = 3_000L)

        assertEquals(11_240L, repository.getPersonalBest(SprintDistance.D100M).first()?.elapsedTimeMs)
        assertEquals(23_450L, repository.getPersonalBest(SprintDistance.D200M).first()?.elapsedTimeMs)
        assertNull(repository.getPersonalBest(SprintDistance.D400M).first())

        repository.deleteSession(fast100Id)
        assertEquals(12_100L, repository.getPersonalBest(SprintDistance.D100M).first()?.elapsedTimeMs)

        repository.deleteSession(slower100Id)
        assertNull(repository.getPersonalBest(SprintDistance.D100M).first())
    }

    @Test
    fun `longest run query ranks by centimeter precision and tie-breaks by faster elapsed time`() = runTest {
        repository.saveSession(
            distance = SprintDistance.LONG_RUN,
            elapsedTimeMs = 1_510_000L,
            timestampMs = 1_000L,
            distanceMeters = 5000,
            distanceCm = 500_020L
        )
        val bestCmId = repository.saveSession(
            distance = SprintDistance.LONG_RUN,
            elapsedTimeMs = 1_520_000L,
            timestampMs = 2_000L,
            distanceMeters = 5000,
            distanceCm = 500_085L
        )

        val longest = repository.longestRunSession.first()
        assertEquals(bestCmId, longest?.id)
        assertEquals(500_085L, longest?.distanceCm)

        val fasterTieId = repository.saveSession(
            distance = SprintDistance.LONG_RUN,
            elapsedTimeMs = 1_490_000L,
            timestampMs = 3_000L,
            distanceMeters = 5000,
            distanceCm = 500_085L
        )
        assertEquals(fasterTieId, repository.longestRunSession.first()?.id)
    }
}
