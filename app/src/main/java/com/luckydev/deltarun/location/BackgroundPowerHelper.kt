package com.luckydev.deltarun.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.luckydev.deltarun.ads.suppressNextAppOpenFromContext
import com.luckydev.deltarun.health.HealthConnectAvailability
import com.luckydev.deltarun.health.HealthConnectUiState
import com.luckydev.deltarun.util.DeltaRunLog

enum class BackgroundReadinessStatus {
    UNLIMITED_READY,
    PARTIAL_LIMITED,
    BLOCKED
}

data class BackgroundReadinessState(
    val hasFineLocation: Boolean = false,
    val hasBackgroundLocation: Boolean = false,
    val hasActivityRecognition: Boolean = false,
    val hasNotifications: Boolean = false,
    val isIgnoringBatteryOptimizations: Boolean = false,
    val requiresBackgroundLocationPermission: Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q,
    val requiresActivityRecognitionPermission: Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q,
    val requiresNotificationPermission: Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU,
    val hasCoarseLocation: Boolean = false,
    val hasVibratePermission: Boolean = true,
    val hasWakeLockPermission: Boolean = true,
    val hasInternetPermission: Boolean = true,
    val hasForegroundServiceLocation: Boolean = true
) {
    val hasAnyLocation: Boolean
        get() = hasFineLocation || hasCoarseLocation

    val missingCount: Int
        get() = listOf(
            hasFineLocation,
            hasBackgroundLocation,
            hasActivityRecognition,
            hasNotifications,
            isIgnoringBatteryOptimizations
        ).count { !it }

    val status: BackgroundReadinessStatus
        get() = when {
            !hasFineLocation -> BackgroundReadinessStatus.BLOCKED
            missingCount == 0 -> BackgroundReadinessStatus.UNLIMITED_READY
            else -> BackgroundReadinessStatus.PARTIAL_LIMITED
        }

    val isFullyUnrestricted: Boolean
        get() = status == BackgroundReadinessStatus.UNLIMITED_READY
}

fun isMandatoryRunSetupComplete(
    readiness: BackgroundReadinessState,
    healthConnectState: HealthConnectUiState
): Boolean {
    val hcOk = healthConnectState.availability != HealthConnectAvailability.AVAILABLE ||
        healthConnectState.hasCorePermissions
    return readiness.hasFineLocation &&
        readiness.hasBackgroundLocation &&
        readiness.hasActivityRecognition &&
        readiness.hasNotifications &&
        readiness.isIgnoringBatteryOptimizations &&
        hcOk
}

object BackgroundPowerHelper {

    fun readState(context: Context): BackgroundReadinessState {
        val fineGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarseGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        val backgroundGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_BACKGROUND_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            fineGranted || coarseGranted
        }

        val activityGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACTIVITY_RECOGNITION
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }

        val notificationsGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }

        val vibrateGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.VIBRATE
        ) == PackageManager.PERMISSION_GRANTED

        val wakeLockGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.WAKE_LOCK
        ) == PackageManager.PERMISSION_GRANTED

        val internetGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.INTERNET
        ) == PackageManager.PERMISSION_GRANTED &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_NETWORK_STATE
            ) == PackageManager.PERMISSION_GRANTED

        val baseFgGranted = Build.VERSION.SDK_INT < Build.VERSION_CODES.P ||
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.FOREGROUND_SERVICE
            ) == PackageManager.PERMISSION_GRANTED
        val locationFgGranted = Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE ||
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.FOREGROUND_SERVICE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        val fgServiceGranted = baseFgGranted && locationFgGranted

        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val ignoringBattery = if (powerManager != null) {
            try {
                powerManager.isIgnoringBatteryOptimizations(context.packageName)
            } catch (t: Throwable) {
                DeltaRunLog.w("BackgroundPowerHelper", "Failed reading battery optimization state", t)
                false
            }
        } else {
            false
        }

        return BackgroundReadinessState(
            hasFineLocation = fineGranted,
            hasBackgroundLocation = backgroundGranted,
            hasActivityRecognition = activityGranted,
            hasNotifications = notificationsGranted,
            isIgnoringBatteryOptimizations = ignoringBattery,
            hasCoarseLocation = coarseGranted,
            hasVibratePermission = vibrateGranted,
            hasWakeLockPermission = wakeLockGranted,
            hasInternetPermission = internetGranted,
            hasForegroundServiceLocation = fgServiceGranted
        )
    }

    @SuppressLint("BatteryLife")
    fun requestBatteryOptimizationExemption(context: Context): Boolean {
        val directIntent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (tryStartActivity(context, directIntent)) return true

        val listIntent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (tryStartActivity(context, listIntent)) return true

        return openAppSettings(context)
    }

    fun openBatteryOptimizationSettings(context: Context, currentlyExempt: Boolean): Boolean {
        if (!currentlyExempt) {
            return requestBatteryOptimizationExemption(context)
        }
        val listIntent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (tryStartActivity(context, listIntent)) return true
        return openAppSettings(context)
    }

    fun openNotificationSettings(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (tryStartActivity(context, intent)) return true
        }
        return openAppSettings(context)
    }

    fun openSoundVibrationSettings(context: Context): Boolean {
        val intent = Intent(Settings.ACTION_SOUND_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (tryStartActivity(context, intent)) return true
        return openAppSettings(context)
    }

    fun openNetworkSettings(context: Context): Boolean {
        val intent = Intent(Settings.ACTION_WIRELESS_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (tryStartActivity(context, intent)) return true
        return openAppSettings(context)
    }

    fun openAppSettings(context: Context): Boolean {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return tryStartActivity(context, intent)
    }

    private fun tryStartActivity(context: Context, intent: Intent): Boolean {
        return try {
            suppressNextAppOpenFromContext(context)
            context.startActivity(intent)
            true
        } catch (e: ActivityNotFoundException) {
            DeltaRunLog.w("BackgroundPowerHelper", "No activity found for action=${intent.action}", e)
            false
        } catch (e: SecurityException) {
            DeltaRunLog.w("BackgroundPowerHelper", "SecurityException launching action=${intent.action}", e)
            false
        }
    }
}
