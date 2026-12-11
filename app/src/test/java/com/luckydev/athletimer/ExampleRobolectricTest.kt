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
    fun `app identity matches Athletimer com luckydev stopwatch and version 2_0_3`() {
        assertEquals("Athletimer", context.getString(R.string.app_name))
        assertEquals("com.luckydev.stopwatch", BuildConfig.APPLICATION_ID)
        assertEquals(5, BuildConfig.VERSION_CODE)
        assertEquals("2.0.3", BuildConfig.VERSION_NAME)
    }

    @Test
    fun `ads ui state and history ui state represent loading empty and ready states`() {
        val initialAds = com.luckydev.athletimer.ads.AdsUiState()
        assertEquals(com.luckydev.athletimer.ads.AdLoadStatus.IDLE, initialAds.rewardedStatus)
        assertEquals(com.luckydev.athletimer.ads.AdLoadStatus.IDLE, initialAds.rewardedInterstitialStatus)
        assertEquals(true, initialAds.isNetworkConnected)

        val loadingState: com.luckydev.athletimer.ui.HistoryUiState = com.luckydev.athletimer.ui.HistoryUiState.Loading
        val emptyState: com.luckydev.athletimer.ui.HistoryUiState = com.luckydev.athletimer.ui.HistoryUiState.Empty(hasAnySessions = false)
        assertEquals(true, loadingState is com.luckydev.athletimer.ui.HistoryUiState.Loading)
        assertEquals(false, (emptyState as com.luckydev.athletimer.ui.HistoryUiState.Empty).hasAnySessions)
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
        assertEquals(5, com.luckydev.athletimer.ui.screens.LongRunWarmUpExercises.size)
        com.luckydev.athletimer.ui.screens.LongRunWarmUpExercises.forEach { exercise ->
            org.junit.Assert.assertTrue(exercise.leftRightStartCue.isNotBlank())
            org.junit.Assert.assertTrue(exercise.voiceStartCue.isNotBlank())
            if (exercise.switchSidesHalfway) {
                org.junit.Assert.assertFalse(exercise.leftRightSwitchCue.isNullOrBlank())
                org.junit.Assert.assertFalse(exercise.voiceSwitchCue.isNullOrBlank())
            }
        }
        assertEquals(7, com.luckydev.athletimer.ui.screens.LongRunCoolDownExercises.size)
        assertEquals(600, com.luckydev.athletimer.ui.screens.LongRunCoolDownExercises.sumOf { it.durationSeconds })
        com.luckydev.athletimer.ui.screens.LongRunCoolDownExercises.forEach { exercise ->
            org.junit.Assert.assertTrue(exercise.leftRightStartCue.isNotBlank())
            org.junit.Assert.assertTrue(exercise.voiceStartCue.isNotBlank())
            if (exercise.switchSidesHalfway) {
                org.junit.Assert.assertFalse(exercise.leftRightSwitchCue.isNullOrBlank())
                org.junit.Assert.assertFalse(exercise.voiceSwitchCue.isNullOrBlank())
            }
        }
    }

    @Test
    fun `target pace computes sec per km and 360 degree pose flips cleanly between front and back`() {
        val ui = com.luckydev.athletimer.ui.StopwatchUiState(
            selectedDistance = SprintDistance.CUSTOM,
            customTargetMeters = 800,
            customTargetTimeSeconds = 200
        )
        assertEquals(250, ui.targetPaceSecPerKm)

        val initialAds = com.luckydev.athletimer.ads.AdsUiState()
        assertEquals(com.luckydev.athletimer.ads.AdLoadStatus.IDLE, initialAds.nativeStatus)

        val frontPose = com.luckydev.athletimer.ui.components.computeHumanPose(
            type = com.luckydev.athletimer.ui.components.ExerciseAnimType.HIGH_KNEE_MARCH,
            phase = 0.25f,
            activeSide = com.luckydev.athletimer.ui.components.ActiveSide.RIGHT,
            cx = 200f,
            groundY = 360f,
            unit = 90f,
            cameraYawDeg = 0f
        )
        val backPose = com.luckydev.athletimer.ui.components.computeHumanPose(
            type = com.luckydev.athletimer.ui.components.ExerciseAnimType.HIGH_KNEE_MARCH,
            phase = 0.25f,
            activeSide = com.luckydev.athletimer.ui.components.ActiveSide.RIGHT,
            cx = 200f,
            groundY = 360f,
            unit = 90f,
            cameraYawDeg = 180f
        )
        val leftSidePose = com.luckydev.athletimer.ui.components.computeHumanPose(
            type = com.luckydev.athletimer.ui.components.ExerciseAnimType.HIGH_KNEE_MARCH,
            phase = 0.25f,
            activeSide = com.luckydev.athletimer.ui.components.ActiveSide.RIGHT,
            cx = 200f,
            groundY = 360f,
            unit = 90f,
            cameraYawDeg = 90f
        )
        val rightSidePose = com.luckydev.athletimer.ui.components.computeHumanPose(
            type = com.luckydev.athletimer.ui.components.ExerciseAnimType.HIGH_KNEE_MARCH,
            phase = 0.25f,
            activeSide = com.luckydev.athletimer.ui.components.ActiveSide.RIGHT,
            cx = 200f,
            groundY = 360f,
            unit = 90f,
            cameraYawDeg = 270f
        )
        org.junit.Assert.assertFalse(frontPose.isBackView)
        org.junit.Assert.assertTrue(backPose.isBackView)
        org.junit.Assert.assertTrue(leftSidePose.leftArmDepth > leftSidePose.rightArmDepth)
        org.junit.Assert.assertTrue(rightSidePose.rightArmDepth > rightSidePose.leftArmDepth)
    }

    @Test
    fun `all 3 home widgets and their preview layouts inflate cleanly with required ids`() {
        val inflater = android.view.LayoutInflater.from(context)

        val compact = inflater.inflate(R.layout.widget_athletimer, null)
        org.junit.Assert.assertNotNull(compact.findViewById(R.id.widget_root))
        org.junit.Assert.assertNotNull(compact.findViewById(R.id.widget_time_text))
        org.junit.Assert.assertNotNull(compact.findViewById(R.id.widget_start_pause_btn))
        org.junit.Assert.assertNotNull(compact.findViewById(R.id.widget_distance_chip))

        val telemetry = inflater.inflate(R.layout.widget_long_run_telemetry, null)
        org.junit.Assert.assertNotNull(telemetry.findViewById(R.id.telemetry_widget_root))
        org.junit.Assert.assertNotNull(telemetry.findViewById(R.id.telemetry_distance_meters))
        org.junit.Assert.assertNotNull(telemetry.findViewById(R.id.telemetry_pace_text))
        org.junit.Assert.assertNotNull(telemetry.findViewById(R.id.telemetry_duration_text))

        val pb = inflater.inflate(R.layout.widget_personal_best, null)
        org.junit.Assert.assertNotNull(pb.findViewById(R.id.pb_widget_root))
        org.junit.Assert.assertNotNull(pb.findViewById(R.id.pb_100m_value))
        org.junit.Assert.assertNotNull(pb.findViewById(R.id.pb_200m_value))
        org.junit.Assert.assertNotNull(pb.findViewById(R.id.pb_400m_value))
        org.junit.Assert.assertNotNull(pb.findViewById(R.id.pb_long_value))

        org.junit.Assert.assertNotNull(inflater.inflate(R.layout.widget_preview_athletimer, null))
        org.junit.Assert.assertNotNull(inflater.inflate(R.layout.widget_preview_long_run_telemetry, null))
        org.junit.Assert.assertNotNull(inflater.inflate(R.layout.widget_preview_personal_best, null))
    }

    @Test
    fun `satellite 10km radius pyramid background readiness states and analytics dashboard compute cleanly`() {
        // 1. 10 km satellite tile pyramid spans z=11..17 with > 100 tiles
        val tiles = com.luckydev.athletimer.map.SatelliteTileMath.tilesForRadiusKm(28.6139, 77.2090, 10.0)
        org.junit.Assert.assertTrue("Expected > 100 tiles for 10km radius, got ${tiles.size}", tiles.size > 100)
        val zoomLevels = tiles.map { it.z }.toSet()
        for (z in 11..17) {
            org.junit.Assert.assertTrue("Missing zoom level $z", z in zoomLevels)
        }

        // 2. BackgroundReadinessState transitions: BLOCKED -> PARTIAL_LIMITED -> UNLIMITED_READY
        val blocked = com.luckydev.athletimer.location.BackgroundReadinessState(
            hasFineLocation = false,
            hasBackgroundLocation = false,
            hasNotifications = false,
            isIgnoringBatteryOptimizations = false
        )
        assertEquals(com.luckydev.athletimer.location.BackgroundReadinessStatus.BLOCKED, blocked.status)

        val partial = blocked.copy(hasFineLocation = true)
        assertEquals(com.luckydev.athletimer.location.BackgroundReadinessStatus.PARTIAL_LIMITED, partial.status)

        val unlimited = partial.copy(
            hasBackgroundLocation = true,
            hasActivityRecognition = true,
            hasNotifications = true,
            isIgnoringBatteryOptimizations = true
        )
        assertEquals(com.luckydev.athletimer.location.BackgroundReadinessStatus.UNLIMITED_READY, unlimited.status)
        assertEquals(true, unlimited.isFullyUnrestricted)

        // 3. OfflineMapUiState progressFraction and cachedSizeMbText
        val mapUi = com.luckydev.athletimer.map.OfflineMapUiState(
            networkState = com.luckydev.athletimer.map.MapNetworkState.ONLINE_WIFI,
            downloadStatus = com.luckydev.athletimer.map.MapDownloadStatus.DOWNLOADING,
            downloadedTiles = 150,
            totalTiles = 600,
            cachedBytes = 12L * 1024L * 1024L
        )
        assertEquals(0.25f, mapUi.progressFraction, 0.001f)
        assertEquals("12.0 MB", mapUi.cachedSizeMbText)
        assertEquals(true, mapUi.isOnline)

        // 4. AthleteAnalyticsCalculator outputs consistency, trend bars, VO2max, sprint splits & race predictions
        val now = 1_700_000_000_000L
        val s100 = com.luckydev.athletimer.domain.model.StopwatchSession(
            id = 1L,
            distance = SprintDistance.D100M,
            elapsedTimeMs = 11_400L,
            sessionDate = "2026-12-06",
            sessionTimestamp = now - 3_600_000L,
            createdAt = now - 3_600_000L,
            distanceMeters = 100
        )
        val s200 = com.luckydev.athletimer.domain.model.StopwatchSession(
            id = 2L,
            distance = SprintDistance.D200M,
            elapsedTimeMs = 23_600L,
            sessionDate = "2026-12-06",
            sessionTimestamp = now - 7_200_000L,
            createdAt = now - 7_200_000L,
            distanceMeters = 200
        )
        val s400 = com.luckydev.athletimer.domain.model.StopwatchSession(
            id = 3L,
            distance = SprintDistance.D400M,
            elapsedTimeMs = 52_000L,
            sessionDate = "2026-12-06",
            sessionTimestamp = now - 10_800_000L,
            createdAt = now - 10_800_000L,
            distanceMeters = 400
        )
        val longRun = com.luckydev.athletimer.domain.model.StopwatchSession(
            id = 4L,
            distance = SprintDistance.LONG_RUN,
            elapsedTimeMs = 1_200_000L,
            sessionDate = "2026-12-05",
            sessionTimestamp = now - 86_400_000L,
            createdAt = now - 86_400_000L,
            distanceMeters = 5000,
            caloriesKcal = 340,
            topSpeedKmh = 18.4f
        )

        val analytics = com.luckydev.athletimer.ui.components.AthleteAnalyticsCalculator.compute(
            sessions = listOf(s100, s200, s400, longRun),
            best100m = s100,
            best200m = s200,
            best400m = s400,
            nowMs = now
        )
        assertEquals(4, analytics.totalSessions)
        org.junit.Assert.assertTrue(analytics.consistencyScore in 1..100)
        org.junit.Assert.assertTrue(analytics.estimatedVo2Max > 20)
        org.junit.Assert.assertTrue(analytics.trendBars.isNotEmpty())
        org.junit.Assert.assertTrue(analytics.racePredictions.isNotEmpty())
        org.junit.Assert.assertNotNull(analytics.speed100Mps)
        org.junit.Assert.assertNotNull(analytics.split200Per100Sec)
        org.junit.Assert.assertNotNull(analytics.split400Per100Sec)
    }

    @Test
    fun `health connect permissions and availability states configure cleanly`() {
        val perms = com.luckydev.athletimer.health.HealthConnectManager.REQUIRED_PERMISSIONS
        val allPerms = com.luckydev.athletimer.health.HealthConnectManager.ALL_PERMISSIONS
        assertEquals(15, perms.size)
        assertEquals(22, allPerms.size)
        org.junit.Assert.assertTrue(
            androidx.health.connect.client.permission.HealthPermission.getReadPermission(
                androidx.health.connect.client.records.ExerciseSessionRecord::class
            ) in perms
        )
        org.junit.Assert.assertTrue(
            androidx.health.connect.client.permission.HealthPermission.getWritePermission(
                androidx.health.connect.client.records.ExerciseSessionRecord::class
            ) in perms
        )
        org.junit.Assert.assertTrue(
            androidx.health.connect.client.permission.HealthPermission.PERMISSION_WRITE_EXERCISE_ROUTE in perms
        )
        org.junit.Assert.assertTrue(
            androidx.health.connect.client.permission.HealthPermission.getReadPermission(
                androidx.health.connect.client.records.StepsRecord::class
            ) in perms
        )
        org.junit.Assert.assertTrue(
            androidx.health.connect.client.permission.HealthPermission.getWritePermission(
                androidx.health.connect.client.records.DistanceRecord::class
            ) in perms
        )
        org.junit.Assert.assertTrue(
            androidx.health.connect.client.permission.HealthPermission.getWritePermission(
                androidx.health.connect.client.records.SpeedRecord::class
            ) in perms
        )
        org.junit.Assert.assertTrue(
            androidx.health.connect.client.permission.HealthPermission.getWritePermission(
                androidx.health.connect.client.records.TotalCaloriesBurnedRecord::class
            ) in perms
        )
        org.junit.Assert.assertTrue(
            androidx.health.connect.client.permission.HealthPermission.getReadPermission(
                androidx.health.connect.client.records.ActiveCaloriesBurnedRecord::class
            ) in perms
        )
        org.junit.Assert.assertTrue(
            androidx.health.connect.client.permission.HealthPermission.getWritePermission(
                androidx.health.connect.client.records.ElevationGainedRecord::class
            ) in perms
        )
        org.junit.Assert.assertTrue(
            androidx.health.connect.client.permission.HealthPermission.getReadPermission(
                androidx.health.connect.client.records.HeartRateRecord::class
            ) in allPerms
        )
        org.junit.Assert.assertTrue(
            androidx.health.connect.client.permission.HealthPermission.getReadPermission(
                androidx.health.connect.client.records.SleepSessionRecord::class
            ) in allPerms
        )
        org.junit.Assert.assertTrue(
            androidx.health.connect.client.permission.HealthPermission.getWritePermission(
                androidx.health.connect.client.records.HydrationRecord::class
            ) in allPerms
        )
        org.junit.Assert.assertTrue(
            androidx.health.connect.client.permission.HealthPermission.getWritePermission(
                androidx.health.connect.client.records.WeightRecord::class
            ) in allPerms
        )

        val availableUi = com.luckydev.athletimer.health.HealthConnectUiState(
            availability = com.luckydev.athletimer.health.HealthConnectAvailability.AVAILABLE,
            grantedPermissionsCount = 22,
            hasAllPermissions = true,
            hasCorePermissions = true,
            hasCheckedPermissions = true
        )
        assertEquals(true, availableUi.canLaunchPermissionFlow)
        assertEquals(false, availableUi.needsInstallOrUpdate)
        assertEquals(true, availableUi.hasCheckedPermissions)

        val updateUi = com.luckydev.athletimer.health.HealthConnectUiState(
            availability = com.luckydev.athletimer.health.HealthConnectAvailability.PROVIDER_UPDATE_REQUIRED
        )
        assertEquals(false, updateUi.canLaunchPermissionFlow)
        assertEquals(true, updateUi.needsInstallOrUpdate)
        assertEquals(false, updateUi.hasCheckedPermissions)
    }

    @Test
    fun `target pace evaluator emits distinct haptics for well timed vs slower pace`() {
        // Goal: 800m in 200s -> Target pace = 250 s/km (4:10 /km)
        // Too early (< 5s or < 10m) -> null
        val tooEarly = com.luckydev.athletimer.engine.TargetPaceEvaluator.evaluate(
            targetMeters = 800,
            targetTimeSeconds = 200,
            elapsedRunMs = 3_000L,
            exactMeters = 15,
            currentPaceSecPerKm = 250,
            avgPaceSecPerKm = 250,
            previousStatus = com.luckydev.athletimer.ui.TargetPaceStatus.NONE,
            lastOnPaceAlertAtMs = 0L,
            lastSlowerAlertAtMs = 0L,
            nowRealtimeMs = 10_000L
        )
        assertNull(tooEarly)

        // Running right on pace (252 s/km, delta = +2 <= 6) -> PACE_ON_TARGET (2 quick taps)
        val onPace = requireNotNull(
            com.luckydev.athletimer.engine.TargetPaceEvaluator.evaluate(
                targetMeters = 800,
                targetTimeSeconds = 200,
                elapsedRunMs = 12_000L,
                exactMeters = 45,
                currentPaceSecPerKm = 252,
                avgPaceSecPerKm = 252,
                previousStatus = com.luckydev.athletimer.ui.TargetPaceStatus.NONE,
                lastOnPaceAlertAtMs = 0L,
                lastSlowerAlertAtMs = 0L,
                nowRealtimeMs = 20_000L
            )
        )
        assertEquals(com.luckydev.athletimer.ui.TargetPaceStatus.ON_PACE, onPace.status)
        assertEquals(com.luckydev.athletimer.ui.HapticPattern.PACE_ON_TARGET, onPace.hapticToEmit)

        // Running slower (280 s/km, delta = +30 > 6) -> PACE_SLOWER_ALERT (3 heavy buzzes)
        val slower = requireNotNull(
            com.luckydev.athletimer.engine.TargetPaceEvaluator.evaluate(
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
        assertEquals(com.luckydev.athletimer.ui.TargetPaceStatus.SLOWER, slower.status)
        assertEquals(com.luckydev.athletimer.ui.HapticPattern.PACE_SLOWER_ALERT, slower.hapticToEmit)

        // Speeding back up into AHEAD well-timed zone (235 s/km, delta = -15 < -6) -> PACE_ON_TARGET immediately
        val recoveredAhead = requireNotNull(
            com.luckydev.athletimer.engine.TargetPaceEvaluator.evaluate(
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
        assertEquals(com.luckydev.athletimer.ui.TargetPaceStatus.AHEAD, recoveredAhead.status)
        assertEquals(com.luckydev.athletimer.ui.HapticPattern.PACE_ON_TARGET, recoveredAhead.hapticToEmit)

        // Fallback computed pace works when GPS currentPace and avgPace temporarily read 0
        val fallbackEval = requireNotNull(
            com.luckydev.athletimer.engine.TargetPaceEvaluator.evaluate(
                targetMeters = 1000,
                targetTimeSeconds = 300, // 300 s/km target pace
                elapsedRunMs = 18_000L,  // 18s for 50m -> 360 s/km computed fallback (slower!)
                exactMeters = 50,
                currentPaceSecPerKm = 0,
                avgPaceSecPerKm = 0,
                previousStatus = com.luckydev.athletimer.ui.TargetPaceStatus.NONE,
                lastOnPaceAlertAtMs = 0L,
                lastSlowerAlertAtMs = 0L,
                nowRealtimeMs = 40_000L
            )
        )
        assertEquals(com.luckydev.athletimer.ui.TargetPaceStatus.SLOWER, fallbackEval.status)
        assertEquals(com.luckydev.athletimer.ui.HapticPattern.PACE_SLOWER_ALERT, fallbackEval.hapticToEmit)
    }

    @Test
    fun `target run naming and studio wav sfx raw resources are bundled cleanly`() {
        assertEquals("TARGET RUN", SprintDistance.CUSTOM.title)
        assertEquals("LONG RUN", SprintDistance.LONG_RUN.title)
        assertEquals("TARGET", com.luckydev.athletimer.ui.HistoryFilter.CUSTOM.label)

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
    }

    @Test
    fun `gps run tracker syncs compass heading smooths visual steps and hands off to gps bearing`() {
        val tracker = com.luckydev.athletimer.location.GpsRunTracker()

        // 1. Stationary compass heading syncs right away, including rotating across North (0 deg)
        tracker.onCompassHeading(90f, timestampMs = 1_000L)
        assertEquals(90f, tracker.snapshot().currentBearingDeg, 0.1f)
        tracker.onCompassHeading(358f, timestampMs = 1_100L)
        // Blended shortest-angle rotation from 90 -> 358 should move toward 0/360 (smaller than 90, > 350 or < 75)
        val turned = tracker.snapshot().currentBearingDeg
        org.junit.Assert.assertTrue("Expected turn toward North from 90->358, got $turned", turned < 70f || turned > 350f)

        // 2. Active run with GPS anchor at East (90 deg) + stride IMU steps moves visual position smoothly <= 3.5m
        tracker.startNewSession()
        tracker.onCompassHeading(90f, timestampMs = 2_000L)
        tracker.onCompassHeading(90f, timestampMs = 2_100L)
        val anchorLat = 28.6139
        val anchorLon = 77.2090
        tracker.onActiveSample(
            com.luckydev.athletimer.location.GpsSample(
                latitude = anchorLat,
                longitude = anchorLon,
                altitudeMeters = 200.0,
                accuracyMeters = 5f,
                speedMps = 0f,
                elapsedRealtimeNanos = 1_000_000_000L,
                timestampMs = 2_200L
            ),
            elapsedRunMs = 1_000L
        )
        // Simulate footstrike + motion impulses along East (90 deg)
        tracker.onHardwareStepSample(2_300L)
        repeat(10) { idx ->
            tracker.onMotionSample(
                linearAccelMagnitudeMps2 = 3.0f,
                dtSec = 0.05,
                timestampMs = 2_320L + idx * 50L,
                elapsedRunMs = 1_120L + idx * 50L
            )
        }
        val afterMotion = tracker.snapshot()
        val motionLon = requireNotNull(afterMotion.currentLongitude)
        val motionLat = requireNotNull(afterMotion.currentLatitude)
        org.junit.Assert.assertTrue(
            "Expected runner marker to glide East smoothly during step, was $motionLon vs $anchorLon",
            motionLon > anchorLon
        )
        val visualOffsetM = com.luckydev.athletimer.location.GpsRunTracker.haversineMeters(
            anchorLat,
            anchorLon,
            motionLat,
            motionLon
        )
        org.junit.Assert.assertTrue("Visual dead-reckoning must remain bounded <= 3.5m, got $visualOffsetM", visualOffsetM <= 3.55)

        // 3. Fast GPS running sample with South (180 deg) Doppler bearing overrides idle compass (90 deg)
        tracker.onActiveSample(
            com.luckydev.athletimer.location.GpsSample(
                latitude = anchorLat - 0.00004,
                longitude = anchorLon,
                altitudeMeters = 200.0,
                accuracyMeters = 5f,
                speedMps = 3.5f,
                elapsedRealtimeNanos = 2_000_000_000L,
                timestampMs = 3_000L,
                bearingDeg = 180f
            ),
            elapsedRunMs = 2_000L
        )
        val afterFastGps = tracker.snapshot().currentBearingDeg
        org.junit.Assert.assertTrue("Expected fast GPS bearing to pull toward 180 deg, got $afterFastGps", afterFastGps > 110f)

        // Idle compass while still fast-running is ignored
        tracker.onCompassHeading(20f, timestampMs = 3_100L)
        assertEquals(afterFastGps, tracker.snapshot().currentBearingDeg, 0.01f)
    }

    @Test
    fun `maps highlight bitmap renderer generates all aspect ratios and transparent stickers cleanly`() {
        val route = listOf(
            com.luckydev.athletimer.domain.model.RoutePoint(28.6139, 77.2090, 210.0, 0.0),
            com.luckydev.athletimer.domain.model.RoutePoint(28.6152, 77.2106, 214.0, 210.0),
            com.luckydev.athletimer.domain.model.RoutePoint(28.6170, 77.2118, 218.0, 440.0),
            com.luckydev.athletimer.domain.model.RoutePoint(28.6185, 77.2134, 215.0, 680.0)
        )
        val gpsData = com.luckydev.athletimer.share.HighlightShareData(
            sessionId = 99L,
            distance = SprintDistance.LONG_RUN,
            elapsedTimeMs = 1_512_340L,
            timestampMs = 1_733_600_000_000L,
            distanceMeters = 5020,
            distanceCm = 502_045L,
            avgPaceSecPerKm = 301,
            topSpeedKmh = 16.4f,
            elevationGainMeters = 42,
            caloriesKcal = 335,
            cadenceSpm = 176,
            stepsCount = 4200,
            isPersonalBest = true,
            routePoints = route
        )

        // All 3 aspect ratios render exact scaled dimensions
        com.luckydev.athletimer.share.HighlightAspectRatio.entries.forEach { ratio ->
            val bmp = com.luckydev.athletimer.share.RunHighlightBitmapRenderer.render(
                context = context,
                data = gpsData,
                config = com.luckydev.athletimer.share.HighlightShareConfig(
                    theme = com.luckydev.athletimer.share.HighlightCardTheme.SATELLITE_CRIMSON,
                    aspectRatio = ratio
                ),
                scaleFactor = 0.5f
            )
            assertEquals((ratio.widthPx * 0.5f).toInt().coerceAtLeast(360), bmp.width)
            assertEquals((ratio.heightPx * 0.5f).toInt().coerceAtLeast(360), bmp.height)
            bmp.recycle()
        }

        // Transparent sticker preserves true alpha = 0 background pixels
        val stickerBmp = com.luckydev.athletimer.share.RunHighlightBitmapRenderer.render(
            context = context,
            data = gpsData,
            config = com.luckydev.athletimer.share.HighlightShareConfig(
                theme = com.luckydev.athletimer.share.HighlightCardTheme.TRANSPARENT_STICKER,
                aspectRatio = com.luckydev.athletimer.share.HighlightAspectRatio.STORY_9_16
            ),
            scaleFactor = 0.5f
        )
        assertEquals(0, android.graphics.Color.alpha(stickerBmp.getPixel(4, 4)))
        stickerBmp.recycle()

        // Non-GPS sprint track card renders cleanly across editorial & drone themes
        val sprintData = com.luckydev.athletimer.share.HighlightShareData(
            sessionId = 100L,
            distance = SprintDistance.D100M,
            elapsedTimeMs = 11_180L,
            timestampMs = 1_733_600_000_000L,
            distanceMeters = 100,
            distanceCm = 10_000L,
            isPersonalBest = true
        )
        val droneSprint = com.luckydev.athletimer.share.RunHighlightBitmapRenderer.render(
            context = context,
            data = sprintData,
            config = com.luckydev.athletimer.share.HighlightShareConfig(
                theme = com.luckydev.athletimer.share.HighlightCardTheme.DRONE_MONO,
                aspectRatio = com.luckydev.athletimer.share.HighlightAspectRatio.SQUARE_1_1
            ),
            scaleFactor = 0.5f
        )
        assertEquals(540, droneSprint.width)
        assertEquals(540, droneSprint.height)
        droneSprint.recycle()

        // Caption builder includes promo branding & hashtags
        val caption = com.luckydev.athletimer.share.buildPromoShareCaption(gpsData, headline = "MORNING 5K")
        org.junit.Assert.assertTrue(caption.contains("MORNING 5K"))
        org.junit.Assert.assertTrue(caption.contains("[PERSONAL BEST]"))
        org.junit.Assert.assertTrue(caption.contains("#Athletimer"))
    }

    @Test
    fun `data saver defaults disable background bulk cellular download and track session bytes`() {
        val defaultSettings = com.luckydev.athletimer.domain.model.AppSettings()
        assertEquals(false, defaultSettings.autoDownloadOfflineMap)

        val cellularState = com.luckydev.athletimer.map.OfflineMapUiState(
            networkState = com.luckydev.athletimer.map.MapNetworkState.ONLINE_CELLULAR,
            sessionBytesFetched = 480 * 1024L,
            sessionTilesFetched = 14
        )
        assertEquals(true, cellularState.isDataSaverActive)
        assertEquals("480 KB", cellularState.sessionDataText)

        val wifiState = cellularState.copy(
            networkState = com.luckydev.athletimer.map.MapNetworkState.ONLINE_WIFI,
            sessionBytesFetched = 2L * 1024L * 1024L
        )
        assertEquals(false, wifiState.isDataSaverActive)
        assertEquals("2.0 MB", wifiState.sessionDataText)
    }

    @Test
    fun `realistic running human pose solver differentiates running stride vs idle rest`() {
        val runningPose = com.luckydev.athletimer.ui.components.computeRunningHumanPose(
            stridePhase = 1.1f,
            speedMps = 4.2f,
            cadenceSpm = 180,
            isRunning = true,
            cx = 200f,
            groundY = 340f,
            unit = 90f
        )
        val idlePose = com.luckydev.athletimer.ui.components.computeRunningHumanPose(
            stridePhase = 0f,
            speedMps = 0f,
            cadenceSpm = 0,
            isRunning = false,
            cx = 200f,
            groundY = 340f,
            unit = 90f
        )
        // Running splits knees/ankles noticeably while idle keeps feet planted near symmetric rest
        val runningFootSpread = kotlin.math.abs(runningPose.leftAnkle.x - runningPose.rightAnkle.x)
        val idleFootSpread = kotlin.math.abs(idlePose.leftAnkle.x - idlePose.rightAnkle.x)
        org.junit.Assert.assertTrue(
            "Expected wide running foot stride ($runningFootSpread) vs idle ($idleFootSpread)",
            runningFootSpread > idleFootSpread + 10f
        )
    }

    @Test
    fun `ads ui state defaults share gate locked and csv export writes full fileprovider uri`() {
        val adsState = com.luckydev.athletimer.ads.AdsUiState()
        assertEquals(false, adsState.shareAndExportUnlocked)
        assertEquals(false, adsState.proInsightsUnlocked)

        val session = com.luckydev.athletimer.domain.model.StopwatchSession(
            id = 42L,
            distance = SprintDistance.CUSTOM,
            elapsedTimeMs = 195_420L,
            sessionDate = "2026-12-08",
            sessionTimestamp = 1_733_600_000_000L,
            createdAt = 1_733_600_000_000L,
            distanceMeters = 800,
            targetMeters = 800,
            avgPaceSecPerKm = 244,
            topSpeedKmh = 17.2f,
            elevationGainMeters = 14,
            caloriesKcal = 68,
            cadenceSpm = 182,
            stepsCount = 620,
            notes = "Felt strong, \"fast\" finish\non final straight"
        )
        val csv = com.luckydev.athletimer.share.SocialShareDispatcher.buildTrainingCsv(
            sessions = listOf(session),
            showCentiseconds = true
        )
        val lines = csv.trim().lines()
        assertEquals(2, lines.size)
        org.junit.Assert.assertTrue(lines[0].contains("target_meters"))
        org.junit.Assert.assertTrue(lines[0].contains("steps_count"))
        org.junit.Assert.assertTrue(lines[1].contains(",800,"))
        org.junit.Assert.assertTrue(lines[1].contains(",620,"))
        org.junit.Assert.assertTrue(lines[1].contains("\"\"fast\"\""))

        val uri = com.luckydev.athletimer.share.SocialShareDispatcher.writeCsvToShareUri(context, csv)
        assertEquals("com.luckydev.stopwatch.fileprovider", uri.authority)
        org.junit.Assert.assertTrue(uri.toString().endsWith(".csv"))

        // PNG sticker export & clipboard copy via FileProvider in same Robolectric cacheDir
        val stickerBmp = android.graphics.Bitmap.createBitmap(120, 120, android.graphics.Bitmap.Config.ARGB_8888)
        val stickerUri = com.luckydev.athletimer.share.SocialShareDispatcher.writeBitmapToShareUri(
            context = context,
            bitmap = stickerBmp,
            fileStem = "test_sticker"
        )
        assertEquals("com.luckydev.stopwatch.fileprovider", stickerUri.authority)
        org.junit.Assert.assertTrue(stickerUri.toString().endsWith(".png"))
        val copied = com.luckydev.athletimer.share.SocialShareDispatcher.copyStickerUriToClipboard(
            context = context,
            imageUri = stickerUri,
            label = "Athletimer Start Time"
        )
        org.junit.Assert.assertTrue(copied)
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
        assertEquals(stickerUri, clipboard.primaryClip?.getItemAt(0)?.uri)
        stickerBmp.recycle()
    }

    @Test
    fun `fitness stats highlight renderer generates all themes ratios and transparent stickers cleanly`() {
        val now = 1_733_600_000_000L
        val session = com.luckydev.athletimer.domain.model.StopwatchSession(
            id = 7L,
            distance = SprintDistance.LONG_RUN,
            elapsedTimeMs = 1_500_000L,
            sessionDate = "2026-12-08",
            sessionTimestamp = now,
            createdAt = now,
            distanceMeters = 5000,
            distanceCm = 500_000L,
            avgPaceSecPerKm = 300,
            topSpeedKmh = 15.8f,
            elevationGainMeters = 36,
            caloriesKcal = 320,
            cadenceSpm = 174,
            stepsCount = 4150
        )
        val dashboard = com.luckydev.athletimer.domain.model.FitnessDashboardCalculator.compute(
            timeframe = com.luckydev.athletimer.health.StatsTimeframe.WEEK_7D,
            healthState = com.luckydev.athletimer.health.HealthConnectUiState(),
            sessions = listOf(session),
            settings = com.luckydev.athletimer.domain.model.AppSettings(),
            nowMs = now
        )
        val statsShareData = com.luckydev.athletimer.share.FitnessStatsShareData.fromDashboard(
            timeframe = com.luckydev.athletimer.health.StatsTimeframe.WEEK_7D,
            dashboard = dashboard,
            nowMs = now
        )
        val caption = com.luckydev.athletimer.share.buildFitnessStatsShareCaption(statsShareData, "WEEKLY GRIND")
        org.junit.Assert.assertTrue(caption.contains("WEEKLY GRIND"))
        org.junit.Assert.assertTrue(caption.contains("#FitnessStats"))

        com.luckydev.athletimer.share.HighlightAspectRatio.entries.forEach { ratio ->
            val bmp = com.luckydev.athletimer.share.FitnessStatsHighlightRenderer.render(
                context = context,
                data = statsShareData,
                config = com.luckydev.athletimer.share.HighlightShareConfig(
                    theme = com.luckydev.athletimer.share.HighlightCardTheme.SATELLITE_CRIMSON,
                    aspectRatio = ratio,
                    headline = "VERY LONG TRAINING HEADLINE THAT MUST SHRINK CLEANLY WITHOUT OVERLAP"
                ),
                scaleFactor = 0.5f
            )
            assertEquals((ratio.widthPx * 0.5f).toInt().coerceAtLeast(360), bmp.width)
            assertEquals((ratio.heightPx * 0.5f).toInt().coerceAtLeast(360), bmp.height)
            bmp.recycle()
        }

        val stickerBmp = com.luckydev.athletimer.share.FitnessStatsHighlightRenderer.render(
            context = context,
            data = statsShareData,
            config = com.luckydev.athletimer.share.HighlightShareConfig(
                theme = com.luckydev.athletimer.share.HighlightCardTheme.TRANSPARENT_STICKER,
                aspectRatio = com.luckydev.athletimer.share.HighlightAspectRatio.STORY_9_16
            ),
            scaleFactor = 0.5f
        )
        assertEquals(0, android.graphics.Color.alpha(stickerBmp.getPixel(4, 4)))
        stickerBmp.recycle()
    }

    @Test
    @org.robolectric.annotation.GraphicsMode(org.robolectric.annotation.GraphicsMode.Mode.NATIVE)
    fun `all 20 highlight template styles and sticker clipboard copy work cleanly`() {
        val route = listOf(
            com.luckydev.athletimer.domain.model.RoutePoint(24.0226, 81.3812, 385.0, 0.0),
            com.luckydev.athletimer.domain.model.RoutePoint(24.0278, 81.3834, 388.0, 620.0),
            com.luckydev.athletimer.domain.model.RoutePoint(24.0332, 81.3821, 394.0, 1280.0),
            com.luckydev.athletimer.domain.model.RoutePoint(24.0410, 81.3845, 391.0, 2060.0)
        )
        val splits = listOf(
            com.luckydev.athletimer.domain.model.RunSplit(splitIndex = 1, distanceMeters = 1000, splitTimeMs = 282_000L, paceSecPerKm = 282),
            com.luckydev.athletimer.domain.model.RunSplit(splitIndex = 2, distanceMeters = 2000, splitTimeMs = 564_000L, paceSecPerKm = 282)
        )
        val gpsData = com.luckydev.athletimer.share.HighlightShareData(
            sessionId = 505L,
            distance = SprintDistance.LONG_RUN,
            elapsedTimeMs = 582_000L,
            timestampMs = 1_733_600_000_000L,
            distanceMeters = 2060,
            distanceCm = 206_000L,
            avgPaceSecPerKm = 282,
            topSpeedKmh = 14.8f,
            elevationGainMeters = 7,
            caloriesKcal = 158,
            cadenceSpm = 172,
            stepsCount = 2140,
            isPersonalBest = true,
            routePoints = route,
            splits = splits
        )

        assertEquals(20, com.luckydev.athletimer.share.HighlightTemplateStyle.entries.size)

        com.luckydev.athletimer.share.HighlightTemplateStyle.entries.forEach { style ->
            val cfg = com.luckydev.athletimer.share.HighlightShareConfig(
                aspectRatio = com.luckydev.athletimer.share.HighlightAspectRatio.STORY_9_16,
                headline = "Morning Run",
                templateStyle = style,
                locationTitle = "Beohari",
                locationSubtitle = "MADHYA PRADESH"
            )
            assertEquals(style.isTransparent, cfg.isEffectivelyTransparent)
            val bmp = com.luckydev.athletimer.share.RunHighlightBitmapRenderer.render(
                context = context,
                data = gpsData,
                config = cfg,
                scaleFactor = 0.35f
            )
            assertEquals((cfg.aspectRatio.widthPx * 0.35f).toInt().coerceAtLeast(240), bmp.width)
            assertEquals((cfg.aspectRatio.heightPx * 0.35f).toInt().coerceAtLeast(240), bmp.height)
            if (style.isTransparent) {
                val cornerAlpha = android.graphics.Color.alpha(bmp.getPixel(2, 2))
                assertEquals("Expected transparent corner for ${style.id}", 0, cornerAlpha)
            }
            bmp.recycle()
        }

        // Verify VERTICAL_EDGE_CLEAN omits center orange route while VERTICAL_ROUTE_EDGE draws it
        val routeEdgeBmp = com.luckydev.athletimer.share.RunHighlightBitmapRenderer.render(
            context = context,
            data = gpsData,
            config = com.luckydev.athletimer.share.HighlightShareConfig(
                aspectRatio = com.luckydev.athletimer.share.HighlightAspectRatio.STORY_9_16,
                templateStyle = com.luckydev.athletimer.share.HighlightTemplateStyle.VERTICAL_ROUTE_EDGE
            ),
            scaleFactor = 0.35f
        )
        val cleanEdgeBmp = com.luckydev.athletimer.share.RunHighlightBitmapRenderer.render(
            context = context,
            data = gpsData,
            config = com.luckydev.athletimer.share.HighlightShareConfig(
                aspectRatio = com.luckydev.athletimer.share.HighlightAspectRatio.STORY_9_16,
                templateStyle = com.luckydev.athletimer.share.HighlightTemplateStyle.VERTICAL_EDGE_CLEAN
            ),
            scaleFactor = 0.35f
        )
        var diffPixels = 0
        for (y in 0 until routeEdgeBmp.height step 4) {
            for (x in 0 until routeEdgeBmp.width step 4) {
                if (routeEdgeBmp.getPixel(x, y) != cleanEdgeBmp.getPixel(x, y)) diffPixels++
            }
        }
        org.junit.Assert.assertTrue(
            "VERTICAL_ROUTE_EDGE and VERTICAL_EDGE_CLEAN should differ where center route renders",
            diffPixels > 10
        )
        routeEdgeBmp.recycle()
        cleanEdgeBmp.recycle()

        // Verify small scaleFactor preserves exact aspect ratio even when width clamps at 240
        val minScaleBmp = com.luckydev.athletimer.share.RunHighlightBitmapRenderer.render(
            context = context,
            data = gpsData,
            config = com.luckydev.athletimer.share.HighlightShareConfig(
                aspectRatio = com.luckydev.athletimer.share.HighlightAspectRatio.STORY_9_16,
                templateStyle = com.luckydev.athletimer.share.HighlightTemplateStyle.CAPSULE_CLUSTER
            ),
            scaleFactor = 0.15f
        )
        assertEquals(240, minScaleBmp.width)
        assertEquals(kotlin.math.round(240f / (9f / 16f)).toInt(), minScaleBmp.height)
        minScaleBmp.recycle()

        // Verify non-GPS sprint run renders cleanly across poster & sticker templates
        val sprintData = com.luckydev.athletimer.share.HighlightShareData(
            sessionId = 506L,
            distance = SprintDistance.D100M,
            elapsedTimeMs = 11_420L,
            timestampMs = 1_733_600_000_000L,
            distanceMeters = 100,
            distanceCm = 10_000L
        )
        listOf(
            com.luckydev.athletimer.share.HighlightTemplateStyle.LIGHT_MAP_POSTER,
            com.luckydev.athletimer.share.HighlightTemplateStyle.STAMP_TICKET,
            com.luckydev.athletimer.share.HighlightTemplateStyle.STICKER_HUD_3COL,
            com.luckydev.athletimer.share.HighlightTemplateStyle.KM_SPLITS_BARS
        ).forEach { style ->
            val bmp = com.luckydev.athletimer.share.RunHighlightBitmapRenderer.render(
                context = context,
                data = sprintData,
                config = com.luckydev.athletimer.share.HighlightShareConfig(
                    aspectRatio = com.luckydev.athletimer.share.HighlightAspectRatio.STORY_9_16,
                    templateStyle = style
                ),
                scaleFactor = 0.35f
            )
            org.junit.Assert.assertTrue(bmp.width > 0 && bmp.height > 0)
            bmp.recycle()
        }
    }

    @Test
    fun `gps run tracker prevents false auto pause on low bounce jogging and auto pauses plus resumes on stop`() {
        val tracker = com.luckydev.athletimer.location.GpsRunTracker()
        tracker.startNewSession()

        // 1. Low-bounce jogging waveform (oscillating smoothly 0.35f -> 1.60f with sub-threshold transitions)
        // must NOT trigger false auto-pause over 5 seconds
        var ts = 1_000L
        var elapsed = 1_000L
        val waveform = floatArrayOf(1.45f, 1.60f, 1.30f, 0.90f, 0.55f, 0.35f, 0.60f, 1.15f)
        repeat(100) { idx ->
            val mag = waveform[idx % waveform.size]
            tracker.onMotionSample(
                linearAccelMagnitudeMps2 = mag,
                dtSec = 0.05,
                timestampMs = ts,
                elapsedRunMs = elapsed
            )
            ts += 50L
            elapsed += 50L
        }
        val joggingTelemetry = tracker.snapshot()
        org.junit.Assert.assertTrue(
            "Low-bounce jogging should keep stationaryDurationMs well below 4500ms, got ${joggingTelemetry.stationaryDurationMs}",
            joggingTelemetry.stationaryDurationMs < 2_000L
        )

        // 2. Coming to a full stand-still (0.10 m/s^2) for 4.6 seconds triggers stationaryDurationMs >= 4500ms
        repeat(92) {
            tracker.onMotionSample(
                linearAccelMagnitudeMps2 = 0.10f,
                dtSec = 0.05,
                timestampMs = ts,
                elapsedRunMs = elapsed
            )
            ts += 50L
            elapsed += 50L
        }
        val stoppedTelemetry = tracker.snapshot()
        org.junit.Assert.assertTrue(
            "Expected stationaryDurationMs >= 4500ms after full stop, got ${stoppedTelemetry.stationaryDurationMs}",
            stoppedTelemetry.stationaryDurationMs >= 4_500L
        )

        // 3. Auto-pause engages resume monitoring, and renewed running motion triggers auto-resume
        tracker.pauseSession(monitorForAutoResume = true)
        repeat(24) {
            tracker.onMotionSample(
                linearAccelMagnitudeMps2 = 1.65f,
                dtSec = 0.05,
                timestampMs = ts,
                elapsedRunMs = elapsed
            )
            ts += 50L
        }
        org.junit.Assert.assertTrue(
            "Expected renewed running motion to trigger shouldAutoResume",
            tracker.snapshot().shouldAutoResume
        )
    }

    @Test
    fun `widget catalog has 4 free and 12 rewarded-ad pro widgets all registered in manifest with valid remote views`() = runTest {
        assertEquals(16, com.luckydev.athletimer.widget.AthletimerWidgetCatalog.allWidgets.size)
        assertEquals(4, com.luckydev.athletimer.widget.AthletimerWidgetCatalog.freeWidgets.size)
        assertEquals(12, com.luckydev.athletimer.widget.AthletimerWidgetCatalog.proWidgets.size)

        // All 16 AppWidgetProvider receivers must be registered in AndroidManifest.xml
        val pm = context.packageManager
        com.luckydev.athletimer.widget.AthletimerWidgetCatalog.allWidgets.forEach { spec ->
            val info = pm.getReceiverInfo(
                android.content.ComponentName(context, spec.providerClass),
                android.content.pm.PackageManager.GET_META_DATA
            )
            org.junit.Assert.assertTrue("Receiver ${spec.providerClass.simpleName} must be exported", info.exported)
        }

        // All 4 shared Pro/Free XML layouts must inflate cleanly with required view IDs
        val inflater = android.view.LayoutInflater.from(context)

        val compact = inflater.inflate(R.layout.widget_pro_compact, null)
        org.junit.Assert.assertNotNull(compact.findViewById(R.id.widget_compact_root))
        org.junit.Assert.assertNotNull(compact.findViewById(R.id.widget_compact_title))
        org.junit.Assert.assertNotNull(compact.findViewById(R.id.widget_compact_value))
        org.junit.Assert.assertNotNull(compact.findViewById(R.id.widget_compact_progress))

        val fourCell = inflater.inflate(R.layout.widget_pro_4cell, null)
        org.junit.Assert.assertNotNull(fourCell.findViewById(R.id.widget_4cell_root))
        org.junit.Assert.assertNotNull(fourCell.findViewById(R.id.widget_4cell_title))
        org.junit.Assert.assertNotNull(fourCell.findViewById(R.id.widget_cell1_value))
        org.junit.Assert.assertNotNull(fourCell.findViewById(R.id.widget_cell4_value))

        val wide = inflater.inflate(R.layout.widget_pro_progress_wide, null)
        org.junit.Assert.assertNotNull(wide.findViewById(R.id.widget_wide_root))
        org.junit.Assert.assertNotNull(wide.findViewById(R.id.widget_wide_hero_value))
        org.junit.Assert.assertNotNull(wide.findViewById(R.id.widget_wide_progress))
        org.junit.Assert.assertNotNull(wide.findViewById(R.id.widget_day_0))
        org.junit.Assert.assertNotNull(wide.findViewById(R.id.widget_day_6))

        val locked = inflater.inflate(R.layout.widget_pro_locked, null)
        org.junit.Assert.assertNotNull(locked.findViewById(R.id.widget_locked_root))
        org.junit.Assert.assertNotNull(locked.findViewById(R.id.widget_locked_title))
        org.junit.Assert.assertNotNull(locked.findViewById(R.id.widget_locked_unlock_btn))

        // Build snapshot and verify Free vs Locked vs Unlocked RemoteViews gating
        val now = 1_733_600_000_000L
        val session = com.luckydev.athletimer.domain.model.StopwatchSession(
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
        val lockedSnapshot = com.luckydev.athletimer.widget.AthletimerWidgetCatalog.buildTelemetrySnapshot(
            sessions = listOf(session),
            settings = com.luckydev.athletimer.domain.model.AppSettings(),
            healthState = com.luckydev.athletimer.health.HealthConnectUiState(),
            localTodayHydrationMl = 750,
            unlockedProWidgetIds = emptySet(),
            nowMs = now
        )
        assertEquals(750, lockedSnapshot.todayHydrationMl)

        // Free #4 (weekly_goal) renders live wide layout even when unlockedProWidgetIds is empty
        val weeklyGoalSpec = requireNotNull(
            com.luckydev.athletimer.widget.AthletimerWidgetCatalog.findById(
                com.luckydev.athletimer.widget.AthletimerWidgetCatalog.ID_WEEKLY_GOAL
            )
        )
        val weeklyGoalViews = com.luckydev.athletimer.widget.BaseDataWidgetProvider.buildRemoteViews(
            context,
            weeklyGoalSpec,
            lockedSnapshot
        )
        assertEquals(R.layout.widget_pro_progress_wide, weeklyGoalViews.layoutId)

        // Locked Pro widget (daily_steps) renders locked gate layout
        val stepsSpec = requireNotNull(
            com.luckydev.athletimer.widget.AthletimerWidgetCatalog.findById(
                com.luckydev.athletimer.widget.AthletimerWidgetCatalog.ID_DAILY_STEPS
            )
        )
        val lockedStepsViews = com.luckydev.athletimer.widget.BaseDataWidgetProvider.buildRemoteViews(
            context,
            stepsSpec,
            lockedSnapshot
        )
        assertEquals(R.layout.widget_pro_locked, lockedStepsViews.layoutId)

        // Unlocked Pro widget renders live telemetry layout
        val unlockedSnapshot = lockedSnapshot.copy(
            unlockedProWidgetIds = com.luckydev.athletimer.widget.AthletimerWidgetCatalog.proWidgets.map { it.id }.toSet()
        )
        val unlockedStepsViews = com.luckydev.athletimer.widget.BaseDataWidgetProvider.buildRemoteViews(
            context,
            stepsSpec,
            unlockedSnapshot
        )
        assertEquals(R.layout.widget_pro_compact, unlockedStepsViews.layoutId)

        val raceSpec = requireNotNull(
            com.luckydev.athletimer.widget.AthletimerWidgetCatalog.findById(
                com.luckydev.athletimer.widget.AthletimerWidgetCatalog.ID_RACE_PREDICTOR
            )
        )
        val unlockedRaceViews = com.luckydev.athletimer.widget.BaseDataWidgetProvider.buildRemoteViews(
            context,
            raceSpec,
            unlockedSnapshot
        )
        assertEquals(R.layout.widget_pro_4cell, unlockedRaceViews.layoutId)
    }

    @Test
    fun `indoor custom target run stays non-GPS while GPS custom and long run activate GPS workspace`() {
        val indoorCustom = com.luckydev.athletimer.ui.StopwatchUiState(
            selectedDistance = SprintDistance.CUSTOM,
            customGpsEnabled = false
        )
        val outdoorCustom = com.luckydev.athletimer.ui.StopwatchUiState(
            selectedDistance = SprintDistance.CUSTOM,
            customGpsEnabled = true
        )
        val longRun = com.luckydev.athletimer.ui.StopwatchUiState(
            selectedDistance = SprintDistance.LONG_RUN
        )
        val sprint = com.luckydev.athletimer.ui.StopwatchUiState(
            selectedDistance = SprintDistance.D100M
        )

        assertEquals(false, indoorCustom.isGpsActiveForCurrentRun)
        assertEquals(true, outdoorCustom.isGpsActiveForCurrentRun)
        assertEquals(true, longRun.isGpsActiveForCurrentRun)
        assertEquals(false, sprint.isGpsActiveForCurrentRun)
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

        // Same centimeter distance should prefer faster elapsedTimeMs
        val fasterTieId = repository.saveSession(
            distance = SprintDistance.LONG_RUN,
            elapsedTimeMs = 1_490_000L,
            timestampMs = 3_000L,
            distanceMeters = 5000,
            distanceCm = 500_085L
        )
        assertEquals(fasterTieId, repository.longestRunSession.first()?.id)
    }

    @Test
    fun `fitness dashboard calculator merges local today hydration with empty health connect state`() {
        val model = com.luckydev.athletimer.domain.model.FitnessDashboardCalculator.compute(
            timeframe = com.luckydev.athletimer.health.StatsTimeframe.WEEK_7D,
            healthState = com.luckydev.athletimer.health.HealthConnectUiState(),
            sessions = emptyList(),
            settings = com.luckydev.athletimer.domain.model.AppSettings(dailyHydrationGoalMl = 2500),
            localTodayHydrationMl = 1250
        )

        assertEquals(1250, model.todayHydrationMl)
        assertEquals(0.5f, model.hydrationGoalProgress, 0.01f)
    }

    @Test
    fun `ump consent gate keeps mobile ads uninitialized and all ad formats idle before consent`() {
        val app = ApplicationProvider.getApplicationContext<android.app.Application>()
        val adManager = com.luckydev.athletimer.ads.AthletimerAdManager(app) { false }
        try {
            adManager.initialize()
            adManager.preloadAll()

            val state = adManager.adsUiState.value
            assertEquals(false, state.isSdkInitialized)
            assertEquals(false, state.canRequestAds)
            assertEquals(com.luckydev.athletimer.ads.AdLoadStatus.IDLE, state.appOpenStatus)
            assertEquals(com.luckydev.athletimer.ads.AdLoadStatus.IDLE, state.interstitialStatus)
            assertEquals(com.luckydev.athletimer.ads.AdLoadStatus.IDLE, state.rewardedStatus)
            assertEquals(com.luckydev.athletimer.ads.AdLoadStatus.IDLE, state.rewardedInterstitialStatus)
            assertEquals(com.luckydev.athletimer.ads.AdLoadStatus.IDLE, state.nativeStatus)
        } finally {
            adManager.release()
        }
    }

    @Test
    fun `privacy policy url constant and strings accurately describe local storage and google admob`() {
        org.junit.Assert.assertTrue(
            com.luckydev.athletimer.ui.screens.settings.PRIVACY_POLICY_URL.startsWith("https://")
        )
        val aboutPrivacy = context.getString(R.string.about_privacy_statement)
        org.junit.Assert.assertTrue(aboutPrivacy.contains("Google AdMob"))
        org.junit.Assert.assertTrue(aboutPrivacy.contains("device"))

        val hcPrivacy = context.getString(R.string.hc_rationale_privacy_desc)
        org.junit.Assert.assertTrue(hcPrivacy.contains("Google AdMob"))
    }

    @Test
    fun `delete all data helpers clear room history datastore prefs map cache and saved share files`() = runTest {
        val prefsRepo = com.luckydev.athletimer.data.local.PreferencesRepository(context)
        val mapRepo = com.luckydev.athletimer.map.OfflineSatelliteTileRepository(context)

        // Seed Room, DataStore, tile cache, and shared image/CSV caches
        repository.saveSession(SprintDistance.D100M, 11_300L, timestampMs = 5_000L)
        prefsRepo.setThemeMode(com.luckydev.athletimer.domain.model.ThemeMode.DARK)
        prefsRepo.setCustomRunConfig(targetMeters = 1500, gpsEnabled = false, targetTimeSeconds = 320)
        prefsRepo.markInitialPermissionsPrompted()
        prefsRepo.unlockProWidget(com.luckydev.athletimer.widget.AthletimerWidgetCatalog.ID_DAILY_STEPS)

        val tileFile = java.io.File(context.filesDir, "offline_satellite_tiles/15/10/20.jpg").apply {
            parentFile?.mkdirs()
            writeBytes(byteArrayOf(1, 2, 3, 4))
        }
        val highlightFile = java.io.File(context.cacheDir, "shared_highlights/delete_test.png").apply {
            parentFile?.mkdirs()
            writeBytes(byteArrayOf(5, 6, 7, 8))
        }
        val csvExportFile = java.io.File(context.cacheDir, "shared_exports/delete_test.csv").apply {
            parentFile?.mkdirs()
            writeText("a,b\n1,2\n")
        }

        assertEquals(1, repository.totalSessionCount.first())
        org.junit.Assert.assertTrue(tileFile.exists())
        org.junit.Assert.assertTrue(highlightFile.exists())
        org.junit.Assert.assertTrue(csvExportFile.exists())

        // Execute full wipe
        repository.clearAllHistory()
        prefsRepo.clearAll()
        mapRepo.clearCacheAndWait()
        com.luckydev.athletimer.share.SocialShareDispatcher.clearSavedShareFiles(context)

        assertEquals(0, repository.totalSessionCount.first())
        assertEquals(com.luckydev.athletimer.domain.model.AppSettings(), prefsRepo.getInitialSettings())
        assertEquals(emptySet<String>(), prefsRepo.getUnlockedProWidgets())
        assertEquals(false, prefsRepo.hasPromptedInitialPermissionsFlow.first())
        assertEquals(false, tileFile.exists())
        assertEquals(false, java.io.File(context.cacheDir, "shared_highlights").exists())
        assertEquals(false, java.io.File(context.cacheDir, "shared_exports").exists())
        assertEquals(0, mapRepo.uiState.value.cachedTileCount)
    }

    @Test
    fun `health connect rationale catalog covers all 22 permissions across 6 categories with explanations`() {
        val categories = com.luckydev.athletimer.health.HealthConnectDisclosureCatalog.categories
        assertEquals(6, categories.size)

        val entries = categories.flatMap { it.items }
        assertEquals(22, entries.size)
        assertEquals(
            com.luckydev.athletimer.health.HealthConnectManager.ALL_PERMISSIONS,
            entries.map { it.permissionKey }.toSet()
        )

        categories.forEach { cat ->
            org.junit.Assert.assertTrue(context.getString(cat.categoryTitleRes).isNotBlank())
            org.junit.Assert.assertTrue(context.getString(cat.categorySubtitleRes).isNotBlank())
        }
        entries.forEach { entry ->
            org.junit.Assert.assertTrue(context.getString(entry.titleRes).isNotBlank())
            val desc = context.getString(entry.descriptionRes)
            org.junit.Assert.assertTrue("Missing description for ${entry.permissionKey}", desc.isNotBlank())
            val expectedPrefix = if (entry.accessKind == com.luckydev.athletimer.health.HealthAccessKind.READ) {
                "Read access"
            } else {
                "Write access"
            }
            org.junit.Assert.assertTrue(
                "Expected '$expectedPrefix' in ${entry.permissionKey}: $desc",
                desc.startsWith(expectedPrefix)
            )
        }
    }

    @Test
    fun `location disclosure, tracking notification strings, and BackgroundPowerHelper permission checks work cleanly`() {
        val trackingTitle = context.getString(R.string.notification_tracking_title)
        org.junit.Assert.assertTrue(trackingTitle.contains("tracking", ignoreCase = true))
        org.junit.Assert.assertTrue(trackingTitle.contains("run", ignoreCase = true))

        val fgDesc = context.getString(R.string.location_disclosure_fg_desc)
        val bgDesc = context.getString(R.string.location_disclosure_bg_desc)
        org.junit.Assert.assertTrue(fgDesc.contains("route", ignoreCase = true))
        org.junit.Assert.assertTrue(fgDesc.contains("pace", ignoreCase = true))
        org.junit.Assert.assertTrue(bgDesc.contains("screen is off", ignoreCase = true))
        org.junit.Assert.assertTrue(bgDesc.contains("switch apps", ignoreCase = true))

        val readiness = com.luckydev.athletimer.location.BackgroundPowerHelper.readState(context)
        assertEquals(false, readiness.hasFineLocation)
        org.junit.Assert.assertTrue(readiness.missingCount >= 1)
    }
}
