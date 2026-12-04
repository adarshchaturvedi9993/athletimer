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
    fun `app identity matches Athletimer and com luckydev stopwatch`() {
        assertEquals("Athletimer", context.getString(R.string.app_name))
        assertEquals("com.luckydev.stopwatch", BuildConfig.APPLICATION_ID)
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
}
