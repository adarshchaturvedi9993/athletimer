package com.luckydev.athletimer

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.view.LayoutInflater
import androidx.test.core.app.ApplicationProvider
import com.luckydev.athletimer.domain.model.AppSettings
import com.luckydev.athletimer.domain.model.SprintDistance
import com.luckydev.athletimer.domain.model.StopwatchSession
import com.luckydev.athletimer.health.HealthConnectUiState
import com.luckydev.athletimer.widget.AthletimerWidgetCatalog
import com.luckydev.athletimer.widget.BaseDataWidgetProvider
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class WidgetsCatalogAndLayoutTest {

    private lateinit var context: Context

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
    }

    @Test
    fun `all 3 home widgets and their preview layouts inflate cleanly with required ids`() {
        val inflater = LayoutInflater.from(context)

        val compact = inflater.inflate(R.layout.widget_athletimer, null)
        assertNotNull(compact.findViewById(R.id.widget_root))
        assertNotNull(compact.findViewById(R.id.widget_time_text))
        assertNotNull(compact.findViewById(R.id.widget_start_pause_btn))
        assertNotNull(compact.findViewById(R.id.widget_distance_chip))

        val telemetry = inflater.inflate(R.layout.widget_long_run_telemetry, null)
        assertNotNull(telemetry.findViewById(R.id.telemetry_widget_root))
        assertNotNull(telemetry.findViewById(R.id.telemetry_distance_meters))
        assertNotNull(telemetry.findViewById(R.id.telemetry_pace_text))
        assertNotNull(telemetry.findViewById(R.id.telemetry_duration_text))

        val pb = inflater.inflate(R.layout.widget_personal_best, null)
        assertNotNull(pb.findViewById(R.id.pb_widget_root))
        assertNotNull(pb.findViewById(R.id.pb_100m_value))
        assertNotNull(pb.findViewById(R.id.pb_200m_value))
        assertNotNull(pb.findViewById(R.id.pb_400m_value))
        assertNotNull(pb.findViewById(R.id.pb_long_value))

        assertNotNull(inflater.inflate(R.layout.widget_preview_athletimer, null))
        assertNotNull(inflater.inflate(R.layout.widget_preview_long_run_telemetry, null))
        assertNotNull(inflater.inflate(R.layout.widget_preview_personal_best, null))
    }

    @Test
    fun `widget catalog has 4 free and 15 rewarded-ad pro widgets all registered in manifest with valid remote views`() = runTest {
        assertEquals(19, AthletimerWidgetCatalog.allWidgets.size)
        assertEquals(4, AthletimerWidgetCatalog.freeWidgets.size)
        assertEquals(15, AthletimerWidgetCatalog.proWidgets.size)

        val pm = context.packageManager
        AthletimerWidgetCatalog.allWidgets.forEach { spec ->
            val info = pm.getReceiverInfo(
                ComponentName(context, spec.providerClass),
                PackageManager.GET_META_DATA
            )
            assertTrue("Receiver ${spec.providerClass.simpleName} must be exported", info.exported)
        }

        val inflater = LayoutInflater.from(context)

        val compact = inflater.inflate(R.layout.widget_pro_compact, null)
        assertNotNull(compact.findViewById(R.id.widget_compact_root))
        assertNotNull(compact.findViewById(R.id.widget_compact_title))
        assertNotNull(compact.findViewById(R.id.widget_compact_value))
        assertNotNull(compact.findViewById(R.id.widget_compact_progress))

        val fourCell = inflater.inflate(R.layout.widget_pro_4cell, null)
        assertNotNull(fourCell.findViewById(R.id.widget_4cell_root))
        assertNotNull(fourCell.findViewById(R.id.widget_4cell_title))
        assertNotNull(fourCell.findViewById(R.id.widget_cell1_value))
        assertNotNull(fourCell.findViewById(R.id.widget_cell4_value))

        val wide = inflater.inflate(R.layout.widget_pro_progress_wide, null)
        assertNotNull(wide.findViewById(R.id.widget_wide_root))
        assertNotNull(wide.findViewById(R.id.widget_wide_hero_value))
        assertNotNull(wide.findViewById(R.id.widget_wide_progress))
        assertNotNull(wide.findViewById(R.id.widget_day_0))
        assertNotNull(wide.findViewById(R.id.widget_day_6))

        val locked = inflater.inflate(R.layout.widget_pro_locked, null)
        assertNotNull(locked.findViewById(R.id.widget_locked_root))
        assertNotNull(locked.findViewById(R.id.widget_locked_title))
        assertNotNull(locked.findViewById(R.id.widget_locked_unlock_btn))

        val now = 1_733_600_000_000L
        val session = StopwatchSession(
            id = 88L,
            distance = SprintDistance.LONG_RUN,
            elapsedTimeMs = 1_500_000L,
            sessionDate = "2026-12-08",
            sessionTimestamp = now,
            createdAt = now,
            distanceMeters = 5000,
            caloriesKcal = 325,
            stepsCount = 4100
        )
        val lockedSnapshot = AthletimerWidgetCatalog.buildTelemetrySnapshot(
            sessions = listOf(session),
            settings = AppSettings(),
            healthState = HealthConnectUiState(),
            localTodayHydrationMl = 750,
            unlockedProWidgetIds = emptySet(),
            nowMs = now
        )
        assertEquals(750, lockedSnapshot.todayHydrationMl)

        val weeklyGoalSpec = requireNotNull(AthletimerWidgetCatalog.findById(AthletimerWidgetCatalog.ID_WEEKLY_GOAL))
        val weeklyGoalViews = BaseDataWidgetProvider.buildRemoteViews(context, weeklyGoalSpec, lockedSnapshot)
        assertEquals(R.layout.widget_pro_progress_wide, weeklyGoalViews.layoutId)

        val todaySummarySpec = requireNotNull(AthletimerWidgetCatalog.findById(AthletimerWidgetCatalog.ID_TODAY_SUMMARY))
        assertFalse(todaySummarySpec.isFree)
        assertEquals(R.layout.widget_pro_locked, BaseDataWidgetProvider.buildRemoteViews(context, todaySummarySpec, lockedSnapshot).layoutId)

        val todayDistRunsSpec = requireNotNull(AthletimerWidgetCatalog.findById(AthletimerWidgetCatalog.ID_TODAY_DISTANCE_RUNS))
        assertFalse(todayDistRunsSpec.isFree)
        assertEquals(R.layout.widget_pro_locked, BaseDataWidgetProvider.buildRemoteViews(context, todayDistRunsSpec, lockedSnapshot).layoutId)

        val todayStepsBurnSpec = requireNotNull(AthletimerWidgetCatalog.findById(AthletimerWidgetCatalog.ID_TODAY_STEPS_BURN))
        assertFalse(todayStepsBurnSpec.isFree)
        assertTrue(todayStepsBurnSpec.isCompact2x2)
        assertEquals(R.layout.widget_pro_locked, BaseDataWidgetProvider.buildRemoteViews(context, todayStepsBurnSpec, lockedSnapshot).layoutId)

        val stepsSpec = requireNotNull(AthletimerWidgetCatalog.findById(AthletimerWidgetCatalog.ID_DAILY_STEPS))
        val lockedStepsViews = BaseDataWidgetProvider.buildRemoteViews(context, stepsSpec, lockedSnapshot)
        assertEquals(R.layout.widget_pro_locked, lockedStepsViews.layoutId)

        val unlockedSnapshot = lockedSnapshot.copy(
            unlockedProWidgetIds = AthletimerWidgetCatalog.proWidgets.map { it.id }.toSet()
        )
        assertEquals(R.layout.widget_pro_4cell, BaseDataWidgetProvider.buildRemoteViews(context, todaySummarySpec, unlockedSnapshot).layoutId)
        assertEquals(R.layout.widget_pro_progress_wide, BaseDataWidgetProvider.buildRemoteViews(context, todayDistRunsSpec, unlockedSnapshot).layoutId)
        assertEquals(R.layout.widget_pro_compact, BaseDataWidgetProvider.buildRemoteViews(context, todayStepsBurnSpec, unlockedSnapshot).layoutId)

        val unlockedStepsViews = BaseDataWidgetProvider.buildRemoteViews(context, stepsSpec, unlockedSnapshot)
        assertEquals(R.layout.widget_pro_compact, unlockedStepsViews.layoutId)

        val raceSpec = requireNotNull(AthletimerWidgetCatalog.findById(AthletimerWidgetCatalog.ID_RACE_PREDICTOR))
        val unlockedRaceViews = BaseDataWidgetProvider.buildRemoteViews(context, raceSpec, unlockedSnapshot)
        assertEquals(R.layout.widget_pro_4cell, unlockedRaceViews.layoutId)
    }
}
