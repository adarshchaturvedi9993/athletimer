package com.luckydev.deltarun.health

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.ActiveCaloriesBurnedRecord
import androidx.health.connect.client.records.DistanceRecord
import androidx.health.connect.client.records.ElevationGainedRecord
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.HydrationRecord
import androidx.health.connect.client.records.RestingHeartRateRecord
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.SpeedRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.TotalCaloriesBurnedRecord
import androidx.health.connect.client.records.WeightRecord
import com.luckydev.deltarun.ads.suppressNextAppOpenFromContext
import com.luckydev.deltarun.util.DeltaRunLog

internal object HealthConnectPermissionCatalog {
    const val PROVIDER_PACKAGE_NAME = "com.google.android.apps.healthdata"

    val CORE_PERMISSIONS: Set<String> = setOf(
        HealthPermission.getReadPermission(ExerciseSessionRecord::class),
        HealthPermission.getWritePermission(ExerciseSessionRecord::class),
        HealthPermission.PERMISSION_WRITE_EXERCISE_ROUTE,
        HealthPermission.getReadPermission(StepsRecord::class),
        HealthPermission.getWritePermission(StepsRecord::class),
        HealthPermission.getReadPermission(DistanceRecord::class),
        HealthPermission.getWritePermission(DistanceRecord::class),
        HealthPermission.getReadPermission(SpeedRecord::class),
        HealthPermission.getWritePermission(SpeedRecord::class),
        HealthPermission.getReadPermission(TotalCaloriesBurnedRecord::class),
        HealthPermission.getWritePermission(TotalCaloriesBurnedRecord::class),
        HealthPermission.getReadPermission(ActiveCaloriesBurnedRecord::class),
        HealthPermission.getWritePermission(ActiveCaloriesBurnedRecord::class),
        HealthPermission.getReadPermission(ElevationGainedRecord::class),
        HealthPermission.getWritePermission(ElevationGainedRecord::class)
    )

    val WELLNESS_PERMISSIONS: Set<String> = setOf(
        HealthPermission.getReadPermission(HeartRateRecord::class),
        HealthPermission.getReadPermission(RestingHeartRateRecord::class),
        HealthPermission.getReadPermission(SleepSessionRecord::class),
        HealthPermission.getReadPermission(HydrationRecord::class),
        HealthPermission.getWritePermission(HydrationRecord::class),
        HealthPermission.getReadPermission(WeightRecord::class),
        HealthPermission.getWritePermission(WeightRecord::class)
    )

    val ALL_PERMISSIONS: Set<String> = CORE_PERMISSIONS + WELLNESS_PERMISSIONS
}

internal fun readHealthConnectAvailability(appContext: Context): HealthConnectAvailability {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
        return HealthConnectAvailability.NOT_SUPPORTED
    }
    return try {
        when (HealthConnectClient.getSdkStatus(appContext, HealthConnectPermissionCatalog.PROVIDER_PACKAGE_NAME)) {
            HealthConnectClient.SDK_AVAILABLE -> HealthConnectAvailability.AVAILABLE
            HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED ->
                HealthConnectAvailability.PROVIDER_UPDATE_REQUIRED
            else -> HealthConnectAvailability.NOT_SUPPORTED
        }
    } catch (t: Throwable) {
        DeltaRunLog.w("HealthConnectManager", "Failed checking Health Connect SDK status", t)
        HealthConnectAvailability.NOT_SUPPORTED
    }
}

internal fun obtainHealthConnectClient(appContext: Context): HealthConnectClient? {
    if (readHealthConnectAvailability(appContext) != HealthConnectAvailability.AVAILABLE) return null
    return try {
        HealthConnectClient.getOrCreate(appContext)
    } catch (t: Throwable) {
        DeltaRunLog.w("HealthConnectManager", "Failed obtaining HealthConnectClient", t)
        null
    }
}

internal fun launchHealthConnectSettingsOrInstall(appContext: Context, context: Context) {
    val availability = readHealthConnectAvailability(appContext)
    if (availability == HealthConnectAvailability.PROVIDER_UPDATE_REQUIRED) {
        val providerPkg = HealthConnectPermissionCatalog.PROVIDER_PACKAGE_NAME
        val marketUri = Uri.parse(
            "market://details?id=$providerPkg&url=healthconnect%3A%2F%2Fonboarding"
        )
        val marketIntent = Intent(Intent.ACTION_VIEW, marketUri).apply {
            setPackage("com.android.vending")
            putExtra("overlay", true)
            putExtra("callerId", context.packageName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            suppressNextAppOpenFromContext(context)
            context.startActivity(marketIntent)
            return
        } catch (e: ActivityNotFoundException) {
            DeltaRunLog.w("HealthConnectManager", "Play Store unavailable for Health Connect update; trying web URI", e)
            val webIntent = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("https://play.google.com/store/apps/details?id=$providerPkg")
            ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
            try {
                suppressNextAppOpenFromContext(context)
                context.startActivity(webIntent)
                return
            } catch (t: Throwable) {
                DeltaRunLog.w("HealthConnectManager", "Failed opening Health Connect Play Store web fallback", t)
            }
        }
    }

    val settingsIntent = Intent("androidx.health.ACTION_HEALTH_CONNECT_SETTINGS").apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        suppressNextAppOpenFromContext(context)
        context.startActivity(settingsIntent)
    } catch (t: Throwable) {
        DeltaRunLog.w("HealthConnectManager", "Failed opening Health Connect settings activity", t)
    }
}
