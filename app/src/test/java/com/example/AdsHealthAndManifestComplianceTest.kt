package com.example

import android.app.Application
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.provider.Settings
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.ActiveCaloriesBurnedRecord
import androidx.health.connect.client.records.DistanceRecord
import androidx.health.connect.client.records.ElevationGainedRecord
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.SpeedRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.TotalCaloriesBurnedRecord
import androidx.test.core.app.ApplicationProvider
import com.example.ads.AthletimerAdManager
import com.example.ads.ConsentManager
import com.example.domain.model.RoutePoint
import com.example.domain.model.SprintDistance
import com.example.domain.model.StopwatchSession
import com.example.health.HealthConnectManager
import com.example.health.HealthConnectRecordMapper
import com.example.location.BackgroundPowerHelper
import com.example.location.RunTrackingService
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AdsHealthAndManifestComplianceTest {

    private lateinit var application: Application
    private lateinit var context: Context

    @Before
    fun setup() {
        application = ApplicationProvider.getApplicationContext()
        context = application
    }

    @Test
    fun `manifest enforces Play policy least privilege component export flags and backup exclusions`() {
        val pm = context.packageManager
        val pkgInfo = pm.getPackageInfo(context.packageName, PackageManager.GET_PERMISSIONS)
        val requestedPerms = pkgInfo.requestedPermissions?.toSet().orEmpty()

        // Prohibited / unnecessary broad permissions must never appear in merged manifest
        assertFalse(
            "REQUEST_IGNORE_BATTERY_OPTIMIZATIONS must not be requested",
            "android.permission.REQUEST_IGNORE_BATTERY_OPTIMIZATIONS" in requestedPerms
        )
        assertFalse(
            "READ_EXTERNAL_STORAGE must not be requested",
            "android.permission.READ_EXTERNAL_STORAGE" in requestedPerms
        )
        assertFalse(
            "READ_MEDIA_IMAGES must not be requested",
            "android.permission.READ_MEDIA_IMAGES" in requestedPerms
        )

        //Foreground location service must remain private (exported=false) with location foregroundServiceType
        val serviceInfo = pm.getServiceInfo(
            ComponentName(context, RunTrackingService::class.java),
            PackageManager.GET_META_DATA
        )
        assertFalse(serviceInfo.exported)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            assertTrue((serviceInfo.foregroundServiceType and ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION) != 0)
        }

        // FileProvider must remain private with URI grant permission enabled
        val providerAuthority = "${context.packageName}.fileprovider"
        val providerInfo = pm.resolveContentProvider(providerAuthority, PackageManager.GET_META_DATA)
        assertNotNull(providerInfo)
        assertFalse(providerInfo!!.exported)
        assertTrue(providerInfo.grantUriPermissions)

        // file_paths.xml must scope exclusively to subdirectories (no broad ".")
        val xml = context.resources.getXml(R.xml.file_paths)
        val exposedPaths = mutableListOf<String>()
        var event = xml.eventType
        while (event != org.xmlpull.v1.XmlPullParser.END_DOCUMENT) {
            if (event == org.xmlpull.v1.XmlPullParser.START_TAG) {
                xml.getAttributeValue(null, "path")?.let { exposedPaths += it }
            }
            event = xml.next()
        }
        assertFalse("." in exposedPaths)
        assertTrue("shared_highlights/" in exposedPaths)
        assertTrue("shared_exports/" in exposedPaths)

        // Play title length compliance (<= 30 chars, clean title)
        val appName = context.getString(R.string.app_name)
        assertTrue(appName.length in 1..30)
        assertEquals("Athletimer", appName)

        // Backup & data extraction XML rules parse cleanly and exclude sensitive DB/tiles/Ad SDK prefs
        val backupParser = context.resources.getXml(R.xml.backup_rules)
        val backupExcluded = mutableListOf<String>()
        while (backupParser.next() != org.xmlpull.v1.XmlPullParser.END_DOCUMENT) {
            if (backupParser.eventType == org.xmlpull.v1.XmlPullParser.START_TAG &&
                backupParser.name == "exclude"
            ) {
                backupParser.getAttributeValue(null, "path")?.let { backupExcluded += it }
            }
        }
        assertTrue("athletimer_database" in backupExcluded)
        assertTrue("offline_satellite_tiles" in backupExcluded)
        assertTrue("admob.xml" in backupExcluded)
        assertTrue("__GOOGLE_FUNDING_CHOICE_SDK_INTERNAL__.xml" in backupExcluded)
    }

    @Test
    fun `background power helper opens battery optimization list settings without restricted intent`() {
        BackgroundPowerHelper.requestBatteryOptimizationExemption(context)
        val startedIntent = Shadows.shadowOf(application).nextStartedActivity
        assertNotNull(startedIntent)
        val allowedActions = setOf(
            Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS,
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS
        )
        assertTrue("Unexpected settings action: ${startedIntent.action}", startedIntent.action in allowedActions)
        assertFalse(startedIntent.action == Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS)
    }

    @Test
    fun `consent manager gates ads initially and ad manager enforces cooldowns and lifecycle safety`() {
        val consentManager = ConsentManager(context)
        consentManager.refreshState()
        assertFalse("Fresh UMP state must gate ads until consent completes", consentManager.canRequestAds.value)

        val adManager = AthletimerAdManager(
            application = application,
            shouldBlockInterruptiveAd = { false }
        )
        adManager.initialize()
        assertFalse(adManager.adsUiState.value.canRequestAds)
        assertFalse("Runs under 5 seconds must not trigger post-run ads", adManager.canShowAutoRunAd(runElapsedMs = 3_500L))
        assertTrue("Completed runs >= 5 seconds allowed outside cooldown/focus", adManager.canShowAutoRunAd(runElapsedMs = 12_000L))
        adManager.release()
    }

    @Test
    fun `health connect record mapper gates on permissions filters bad coordinates and emits full metric suite`() {
        val session = StopwatchSession(
            id = 77L,
            distance = SprintDistance.LONG_RUN,
            elapsedTimeMs = 1_500_000L, // 25 min -> resting BMR ~30 kcal
            sessionDate = "2026-12-09",
            sessionTimestamp = 1_733_700_000_000L,
            createdAt = 1_733_700_000_000L,
            distanceMeters = 5_000,
            distanceCm = 500_000L,
            avgPaceSecPerKm = 300,
            topSpeedKmh = 16.2f,
            elevationGainMeters = 48,
            caloriesKcal = 340,
            cadenceSpm = 176,
            stepsCount = 4_250,
            routePoints = listOf(
                RoutePoint(28.6139, 77.2090, 210.0, 0.0),
                RoutePoint(95.0, 77.2095, 212.0, 100.0), // invalid latitude -> must be filtered
                RoutePoint(Double.NaN, 77.2100, 214.0, 200.0), // NaN -> must be filtered
                RoutePoint(28.6160, 77.2110, 218.0, 320.0)
            )
        )

        // Without WRITE_EXERCISE permission -> no Health Connect records written
        assertTrue(HealthConnectRecordMapper.buildSessionRecords(emptySet(), session).isEmpty())

        // With all required Health Connect permissions -> complete workout + metrics + filtered GPS route
        val records = HealthConnectRecordMapper.buildSessionRecords(
            granted = HealthConnectManager.REQUIRED_PERMISSIONS,
            session = session
        )
        val exercise = records.filterIsInstance<ExerciseSessionRecord>().single()
        val distance = records.filterIsInstance<DistanceRecord>().single()
        val steps = records.filterIsInstance<StepsRecord>().single()
        val activeCalories = records.filterIsInstance<ActiveCaloriesBurnedRecord>().single()
        val totalCalories = records.filterIsInstance<TotalCaloriesBurnedRecord>().single()
        val elevation = records.filterIsInstance<ElevationGainedRecord>().single()
        val speed = records.filterIsInstance<SpeedRecord>().single()

        assertEquals(7, records.size)
        assertEquals(5_000.0, distance.distance.inMeters, 0.01)
        assertEquals(4_250L, steps.count)
        assertEquals(340.0, activeCalories.energy.inKilocalories, 0.01)
        assertTrue(
            "Total calories (${totalCalories.energy.inKilocalories}) should exceed active burn (340)",
            totalCalories.energy.inKilocalories > activeCalories.energy.inKilocalories
        )
        assertEquals(48.0, elevation.elevation.inMeters, 0.01)
        assertEquals(3, speed.samples.size)

        // Only 2 valid coordinates remain in ExerciseRoute
        val route = (exercise.exerciseRouteResult as? androidx.health.connect.client.records.ExerciseRouteResult.Data)
            ?.exerciseRoute
        assertNotNull(route)
        assertEquals(2, route!!.route.size)
        assertEquals(28.6139, route.route.first().latitude, 0.0001)
        assertEquals(28.6160, route.route.last().latitude, 0.0001)
    }
}
