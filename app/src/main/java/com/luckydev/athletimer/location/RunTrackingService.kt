package com.luckydev.athletimer.location

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.luckydev.athletimer.AthletimerApp
import com.luckydev.athletimer.MainActivity
import com.luckydev.athletimer.R
import com.luckydev.athletimer.domain.model.StopwatchStatus
import com.luckydev.athletimer.util.AthletimerLog
import com.luckydev.athletimer.util.TimeFormatter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class RunTrackingService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var tickerJob: Job? = null
    private var wakeLock: PowerManager.WakeLock? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val app = applicationContext as? AthletimerApp ?: run {
            stopSelf()
            return START_NOT_STICKY
        }

        when (intent?.action) {
            ACTION_STOP_SERVICE -> {
                tickerJob?.cancel()
                releaseWakeLock()
                stopForegroundCompat()
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_PAUSE_RUN -> {
                app.container.stopwatchCoordinator.pause(fromVolume = false)
            }
            ACTION_RESUME_RUN -> {
                app.container.stopwatchCoordinator.startOrResume(fromVolume = false)
            }
            ACTION_FINISH_RUN -> {
                app.container.stopwatchCoordinator.requestStop(fromVolume = false, respectConfirmation = false)
                tickerJob?.cancel()
                releaseWakeLock()
                stopForegroundCompat()
                stopSelf()
                return START_NOT_STICKY
            }
        }

        if (!hasLocationPermission()) {
            releaseWakeLock()
            stopSelf()
            return START_NOT_STICKY
        }

        val notification = buildNotification(app)
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
        } catch (t: Throwable) {
            AthletimerLog.w("RunTrackingService", "Failed entering foreground location mode", t)
            releaseWakeLock()
            stopSelf()
            return START_NOT_STICKY
        }

        val snapStatus = app.container.stopwatchEngine.snapshot().status
        val isAutoPaused = snapStatus == StopwatchStatus.PAUSED &&
            app.container.stopwatchCoordinator.state.value.autoPausedByInactivity
        if (snapStatus == StopwatchStatus.RUNNING || isAutoPaused) {
            acquireWakeLock()
        } else {
            releaseWakeLock()
        }
        app.container.stopwatchCoordinator.ensureGpsUpdatesStarted()
        startNotificationUpdater(app)
        return START_STICKY
    }

    override fun onDestroy() {
        tickerJob?.cancel()
        releaseWakeLock()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun acquireWakeLock() {
        try {
            val existing = wakeLock
            if (existing?.isHeld == true) return
            val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return
            val lock = existing ?: pm.newWakeLock(
                PowerManager.PARTIAL_WAKE_LOCK,
                "Athletimer::RunTrackingWakeLock"
            ).apply {
                setReferenceCounted(false)
            }
            wakeLock = lock
            lock.acquire(MAX_WAKELOCK_MS)
        } catch (t: Throwable) {
            AthletimerLog.w("RunTrackingService", "Failed acquiring partial wake lock", t)
        }
    }

    private fun releaseWakeLock() {
        try {
            if (wakeLock?.isHeld == true) {
                wakeLock?.release()
            }
        } catch (t: Throwable) {
            AthletimerLog.w("RunTrackingService", "Failed releasing partial wake lock", t)
        }
    }

    private fun startNotificationUpdater(app: AthletimerApp) {
        if (tickerJob?.isActive == true) return
        tickerJob = serviceScope.launch {
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            while (isActive) {
                val snap = app.container.stopwatchEngine.snapshot()
                if (!app.container.stopwatchCoordinator.isCurrentSessionGpsTracked() ||
                    (snap.status != StopwatchStatus.RUNNING && snap.status != StopwatchStatus.PAUSED)
                ) {
                    releaseWakeLock()
                    stopForegroundCompat()
                    stopSelf()
                    break
                }
                manager?.notify(NOTIFICATION_ID, buildNotification(app))
                delay(1000L)
            }
        }
    }

    private fun buildNotification(app: AthletimerApp): Notification {
        val snap = app.container.stopwatchEngine.snapshot()
        val telemetry = app.container.gpsRunTracker.snapshot()
        val isPaused = snap.status == StopwatchStatus.PAUSED

        val openAppIntent = PendingIntent.getActivity(
            this,
            200,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val toggleActionIntent = PendingIntent.getService(
            this,
            201,
            Intent(this, RunTrackingService::class.java).apply {
                action = if (isPaused) ACTION_RESUME_RUN else ACTION_PAUSE_RUN
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val finishActionIntent = PendingIntent.getService(
            this,
            202,
            Intent(this, RunTrackingService::class.java).apply {
                action = ACTION_FINISH_RUN
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val coordState = app.container.stopwatchCoordinator.state.value
        val modeLabel = when (coordState.selectedDistance) {
            com.luckydev.athletimer.domain.model.SprintDistance.CUSTOM ->
                getString(R.string.distance_custom_title, coordState.customTargetMeters)
            else -> coordState.selectedDistance.title
        }
        val isAutoPaused = isPaused && coordState.autoPausedByInactivity
        val title = getString(
            when {
                isAutoPaused -> R.string.notification_tracking_auto_paused
                isPaused -> R.string.notification_tracking_paused
                else -> R.string.notification_tracking_title
            }
        )
        val duration = TimeFormatter.formatDurationCompact(snap.elapsedMs)
        val distance = TimeFormatter.formatCentimeterDistance(telemetry.exactDistanceCm)
        val livePace = if (telemetry.currentPaceSecPerKm > 0) {
            TimeFormatter.formatPace(telemetry.currentPaceSecPerKm)
        } else {
            "--:--"
        }
        val avgPace = if (telemetry.avgPaceSecPerKm > 0) {
            TimeFormatter.formatPace(telemetry.avgPaceSecPerKm)
        } else {
            "--:--"
        }
        val paceSummary = "$avgPace /km"
        val speedText = TimeFormatter.formatSpeedKmh(telemetry.currentSpeedMps * 3.6f)
        val compactBody = "$duration  ·  $distance  ·  $paceSummary"
        val detailedBody = getString(
            R.string.notification_tracking_detail_format,
            modeLabel,
            duration,
            distance,
            livePace,
            avgPace,
            speedText,
            telemetry.caloriesKcal,
            telemetry.stepsCount
        )

        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setColor(NOTIFICATION_ACCENT_COLOR)
            .setContentTitle(title)
            .setContentText(compactBody)
            .setSubText(modeLabel)
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .setBigContentTitle(title)
                    .setSummaryText(modeLabel)
                    .bigText(detailedBody)
            )
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setCategory(NotificationCompat.CATEGORY_WORKOUT)
            .setContentIntent(openAppIntent)
            .addAction(
                0,
                if (isPaused) getString(R.string.action_resume) else getString(R.string.action_pause),
                toggleActionIntent
            )
            .addAction(0, getString(R.string.action_stop), finishActionIntent)

        if (!isPaused) {
            builder
                .setUsesChronometer(true)
                .setShowWhen(true)
                .setWhen(System.currentTimeMillis() - snap.elapsedMs.coerceAtLeast(0L))
        } else {
            builder
                .setUsesChronometer(false)
                .setShowWhen(false)
        }

        return builder.build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.notification_channel_tracking),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                setShowBadge(false)
            }
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            manager?.createNotificationChannel(channel)
        }
    }

    private fun hasLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    @Suppress("DEPRECATION")
    private fun stopForegroundCompat() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
            stopForeground(true)
        }
    }

    companion object {
        private const val CHANNEL_ID = "athletimer_live_run_tracking"
        private const val NOTIFICATION_ID = 4401
        private const val NOTIFICATION_ACCENT_COLOR = 0xFFD93848.toInt()
        private const val MAX_WAKELOCK_MS = 6L * 60L * 60L * 1000L

        const val ACTION_START_OR_UPDATE = "com.luckydev.stopwatch.location.START"
        const val ACTION_STOP_SERVICE = "com.luckydev.stopwatch.location.STOP_SERVICE"
        const val ACTION_PAUSE_RUN = "com.luckydev.stopwatch.location.PAUSE"
        const val ACTION_RESUME_RUN = "com.luckydev.stopwatch.location.RESUME"
        const val ACTION_FINISH_RUN = "com.luckydev.stopwatch.location.FINISH"

        fun startOrUpdate(context: Context) {
            val intent = Intent(context, RunTrackingService::class.java).apply {
                action = ACTION_START_OR_UPDATE
            }
            try {
                ContextCompat.startForegroundService(context, intent)
            } catch (t: Throwable) {
                AthletimerLog.w("RunTrackingService", "Unable to start foreground tracking service", t)
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, RunTrackingService::class.java).apply {
                action = ACTION_STOP_SERVICE
            }
            try {
                context.startService(intent)
            } catch (t: Throwable) {
                AthletimerLog.w("RunTrackingService", "Unable to stop tracking service", t)
            }
        }
    }
}
