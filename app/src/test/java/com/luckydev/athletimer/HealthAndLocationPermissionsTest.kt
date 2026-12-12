package com.luckydev.athletimer

import android.content.Context
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.ActiveCaloriesBurnedRecord
import androidx.health.connect.client.records.DistanceRecord
import androidx.health.connect.client.records.ElevationGainedRecord
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.HydrationRecord
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.SpeedRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.TotalCaloriesBurnedRecord
import androidx.health.connect.client.records.WeightRecord
import androidx.test.core.app.ApplicationProvider
import com.luckydev.athletimer.health.HealthAccessKind
import com.luckydev.athletimer.health.HealthConnectAvailability
import com.luckydev.athletimer.health.HealthConnectDisclosureCatalog
import com.luckydev.athletimer.health.HealthConnectManager
import com.luckydev.athletimer.health.HealthConnectUiState
import com.luckydev.athletimer.location.BackgroundPowerHelper
import com.luckydev.athletimer.location.BackgroundReadinessState
import com.luckydev.athletimer.location.isMandatoryRunSetupComplete
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class HealthAndLocationPermissionsTest {

    private lateinit var context: Context

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
    }

    @Test
    fun `health connect permissions and availability states configure cleanly`() {
        val perms = HealthConnectManager.REQUIRED_PERMISSIONS
        val allPerms = HealthConnectManager.ALL_PERMISSIONS
        assertEquals(15, perms.size)
        assertEquals(22, allPerms.size)
        assertTrue(HealthPermission.getReadPermission(ExerciseSessionRecord::class) in perms)
        assertTrue(HealthPermission.getWritePermission(ExerciseSessionRecord::class) in perms)
        assertTrue(HealthPermission.PERMISSION_WRITE_EXERCISE_ROUTE in perms)
        assertTrue(HealthPermission.getReadPermission(StepsRecord::class) in perms)
        assertTrue(HealthPermission.getWritePermission(DistanceRecord::class) in perms)
        assertTrue(HealthPermission.getWritePermission(SpeedRecord::class) in perms)
        assertTrue(HealthPermission.getWritePermission(TotalCaloriesBurnedRecord::class) in perms)
        assertTrue(HealthPermission.getReadPermission(ActiveCaloriesBurnedRecord::class) in perms)
        assertTrue(HealthPermission.getWritePermission(ElevationGainedRecord::class) in perms)
        assertTrue(HealthPermission.getReadPermission(HeartRateRecord::class) in allPerms)
        assertTrue(HealthPermission.getReadPermission(SleepSessionRecord::class) in allPerms)
        assertTrue(HealthPermission.getWritePermission(HydrationRecord::class) in allPerms)
        assertTrue(HealthPermission.getWritePermission(WeightRecord::class) in allPerms)

        val availableUi = HealthConnectUiState(
            availability = HealthConnectAvailability.AVAILABLE,
            grantedPermissionsCount = 22,
            hasAllPermissions = true,
            hasCorePermissions = true,
            hasCheckedPermissions = true
        )
        assertEquals(true, availableUi.canLaunchPermissionFlow)
        assertEquals(false, availableUi.needsInstallOrUpdate)
        assertEquals(true, availableUi.hasCheckedPermissions)

        val updateUi = HealthConnectUiState(
            availability = HealthConnectAvailability.PROVIDER_UPDATE_REQUIRED
        )
        assertEquals(false, updateUi.canLaunchPermissionFlow)
        assertEquals(true, updateUi.needsInstallOrUpdate)
        assertEquals(false, updateUi.hasCheckedPermissions)
    }

    @Test
    fun `health connect rationale catalog covers all 22 permissions across 6 categories with explanations`() {
        val categories = HealthConnectDisclosureCatalog.categories
        assertEquals(6, categories.size)

        val entries = categories.flatMap { it.items }
        assertEquals(22, entries.size)
        assertEquals(
            HealthConnectManager.ALL_PERMISSIONS,
            entries.map { it.permissionKey }.toSet()
        )

        categories.forEach { cat ->
            assertTrue(context.getString(cat.categoryTitleRes).isNotBlank())
            assertTrue(context.getString(cat.categorySubtitleRes).isNotBlank())
        }
        entries.forEach { entry ->
            assertTrue(context.getString(entry.titleRes).isNotBlank())
            val desc = context.getString(entry.descriptionRes)
            assertTrue("Missing description for ${entry.permissionKey}", desc.isNotBlank())
            val expectedPrefix = if (entry.accessKind == HealthAccessKind.READ) {
                "Read access"
            } else {
                "Write access"
            }
            assertTrue(
                "Expected '$expectedPrefix' in ${entry.permissionKey}: $desc",
                desc.startsWith(expectedPrefix)
            )
        }
    }

    @Test
    fun `location disclosure tracking notification strings and BackgroundPowerHelper checks work cleanly`() {
        val trackingTitle = context.getString(R.string.notification_tracking_title)
        assertTrue(trackingTitle.contains("tracking", ignoreCase = true))
        assertTrue(trackingTitle.contains("run", ignoreCase = true))

        val fgDesc = context.getString(R.string.location_disclosure_fg_desc)
        val bgDesc = context.getString(R.string.location_disclosure_bg_desc)
        assertTrue(fgDesc.contains("route", ignoreCase = true))
        assertTrue(fgDesc.contains("pace", ignoreCase = true))
        assertTrue(bgDesc.contains("screen is off", ignoreCase = true))
        assertTrue(bgDesc.contains("switch apps", ignoreCase = true))

        val readiness = BackgroundPowerHelper.readState(context)
        assertEquals(false, readiness.hasFineLocation)
        assertTrue(readiness.missingCount >= 1)
    }

    @Test
    fun `isMandatoryRunSetupComplete requires all runtime permissions and core Health Connect access when available`() {
        val fullReadiness = BackgroundReadinessState(
            hasFineLocation = true,
            hasBackgroundLocation = true,
            hasActivityRecognition = true,
            hasNotifications = true,
            isIgnoringBatteryOptimizations = true
        )
        val hcUnsupported = HealthConnectUiState(
            availability = HealthConnectAvailability.NOT_SUPPORTED,
            hasCorePermissions = false
        )
        assertTrue(isMandatoryRunSetupComplete(fullReadiness, hcUnsupported))

        val hcAvailableMissing = HealthConnectUiState(
            availability = HealthConnectAvailability.AVAILABLE,
            hasCorePermissions = false
        )
        assertFalse(isMandatoryRunSetupComplete(fullReadiness, hcAvailableMissing))

        val hcAvailableGranted = hcAvailableMissing.copy(hasCorePermissions = true)
        assertTrue(isMandatoryRunSetupComplete(fullReadiness, hcAvailableGranted))

        assertFalse(isMandatoryRunSetupComplete(fullReadiness.copy(hasFineLocation = false), hcAvailableGranted))
        assertFalse(isMandatoryRunSetupComplete(fullReadiness.copy(hasBackgroundLocation = false), hcAvailableGranted))
        assertFalse(isMandatoryRunSetupComplete(fullReadiness.copy(hasActivityRecognition = false), hcAvailableGranted))
        assertFalse(isMandatoryRunSetupComplete(fullReadiness.copy(hasNotifications = false), hcAvailableGranted))
        assertFalse(isMandatoryRunSetupComplete(fullReadiness.copy(isIgnoringBatteryOptimizations = false), hcAvailableGranted))
    }
}
