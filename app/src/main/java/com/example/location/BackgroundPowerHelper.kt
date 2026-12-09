package com.example.location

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
    val requiresNotificationPermission: Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
) {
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

        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val ignoringBattery = if (powerManager != null) {
            try {
                powerManager.isIgnoringBatteryOptimizations(context.packageName)
            } catch (_: Throwable) {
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
            isIgnoringBatteryOptimizations = ignoringBattery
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

    fun openAppSettings(context: Context): Boolean {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return tryStartActivity(context, intent)
    }

    private fun tryStartActivity(context: Context, intent: Intent): Boolean {
        return try {
            context.startActivity(intent)
            true
        } catch (_: ActivityNotFoundException) {
            false
        } catch (_: SecurityException) {
            false
        }
    }
}
