package com.luckydev.deltarun.location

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
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.luckydev.deltarun.DeltaRunApp
import com.luckydev.deltarun.MainActivity
import com.luckydev.deltarun.R
import com.luckydev.deltarun.domain.model.SprintDistance
import com.luckydev.deltarun.domain.model.StopwatchStatus
import com.luckydev.deltarun.util.DeltaRunLog
import com.luckydev.deltarun.util.TimeFormatter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

class RunTrackingService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var tickerJob: Job? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var isForegroundStarted: Boolean = false
    private var cachedLargeLogo: android.graphics.Bitmap? = null
    private var largeLogoAttempted: Boolean = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val app = applicationContext as? DeltaRunApp ?: run {
            stopSelf()
            return START_NOT_STICKY
        }

        when (intent?.action) {
            ACTION_STOP_SERVICE -> {
                ensureForegroundStartedBeforeStop(app)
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
                ensureForegroundStartedBeforeStop(app)
                app.container.stopwatchCoordinator.requestStop(fromVolume = false, respectConfirmation = false)
                tickerJob?.cancel()
                releaseWakeLock()
                stopForegroundCompat()
                stopSelf()
                return START_NOT_STICKY
            }
        }

        if (!hasLocationPermission()) {
            ensureForegroundStartedBeforeStop(app)
            releaseWakeLock()
            stopForegroundCompat()
            stopSelf()
            return START_NOT_STICKY
        }

        val notification = buildNotification(app)
        if (!enterForegroundSafely(notification)) {
            releaseWakeLock()
            stopSelf()
            return START_NOT_STICKY
        }

        val snapStatus = app.container.stopwatchEngine.snapshot().status
        val isAutoPaused = snapStatus == StopwatchStatus.PAUSED &&
            app.container.stopwatchCoordinator.state.value.autoPausedByInactivity
        if (snapStatus == StopwatchStatus.RUNNING || isAutoPaused) {
            acquireWakeLock()
            app.container.stopwatchCoordinator.ensureGpsUpdatesStarted()
            startNotificationUpdater(app)
        } else {
            releaseWakeLock()
            tickerJob?.cancel()
            tickerJob = null
        }
        return START_STICKY
    }

    override fun onDestroy() {
        tickerJob?.cancel()
        releaseWakeLock()
        cachedLargeLogo = null
        largeLogoAttempted = false
        isForegroundStarted = false
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun enterForegroundSafely(notification: Notification): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && hasLocationPermission()) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
            isForegroundStarted = true
            true
        } catch (t: Throwable) {
            DeltaRunLog.w("RunTrackingService", "Failed entering foreground tracking mode", t)
            false
        }
    }

    /**
     * Prevents Android 8+ ForegroundServiceDidNotStartInTimeException when a stop/permission-denied
     * path executes right after startForegroundService() was dispatched.
     */
    private fun ensureForegroundStartedBeforeStop(app: DeltaRunApp) {
        if (isForegroundStarted) return
        val minimal = runCatching { buildFallbackNotification(app) }.getOrNull() ?: return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && hasLocationPermission()) {
                startForeground(
                    NOTIFICATION_ID,
                    minimal,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
                )
            } else {
                startForeground(NOTIFICATION_ID, minimal)
            }
            isForegroundStarted = true
        }
    }

    private fun acquireWakeLock() {
        try {
            val existing = wakeLock
            if (existing?.isHeld == true) return
            val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return
            val lock = existing ?: pm.newWakeLock(
                PowerManager.PARTIAL_WAKE_LOCK,
                "DeltaRun::RunTrackingWakeLock"
            ).apply {
                setReferenceCounted(false)
            }
            wakeLock = lock
            lock.acquire(MAX_WAKELOCK_MS)
        } catch (t: Throwable) {
            DeltaRunLog.w("RunTrackingService", "Failed acquiring partial wake lock", t)
        }
    }

    private fun releaseWakeLock() {
        try {
            if (wakeLock?.isHeld == true) {
                wakeLock?.release()
            }
        } catch (t: Throwable) {
            DeltaRunLog.w("RunTrackingService", "Failed releasing partial wake lock", t)
        }
    }

    private fun startNotificationUpdater(app: DeltaRunApp) {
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
                if (canPostNotification()) {
                    runCatching {
                        manager?.notify(NOTIFICATION_ID, buildNotification(app))
                    }.onFailure { err ->
                        DeltaRunLog.w("RunTrackingService", "Failed refreshing live notification", err)
                    }
                }
                delay(if (snap.status == StopwatchStatus.PAUSED) 2500L else 1000L)
            }
        }
    }

    internal fun buildNotification(app: DeltaRunApp): Notification {
        return try {
            buildPremiumCustomNotification(app)
        } catch (t: Throwable) {
            DeltaRunLog.w("RunTrackingService", "Falling back to standard live notification", t)
            buildFallbackNotification(app)
        }
    }

    private fun buildPremiumCustomNotification(app: DeltaRunApp): Notification {
        val snap = app.container.stopwatchEngine.snapshot()
        val telemetry = app.container.gpsRunTracker.snapshot()
        val coordState = app.container.stopwatchCoordinator.state.value
        val isPaused = snap.status == StopwatchStatus.PAUSED
        val isAutoPaused = isPaused && coordState.autoPausedByInactivity

        val modeLabel = when {
            coordState.selectedDistance == SprintDistance.CUSTOM && coordState.customTargetMeters > 0 ->
                getString(R.string.distance_custom_title, coordState.customTargetMeters)
            coordState.selectedDistance == SprintDistance.CUSTOM && coordState.customTargetTimeSeconds > 0 ->
                getString(
                    R.string.distance_custom_time_title,
                    TimeFormatter.formatDurationCompact(coordState.customTargetTimeSeconds * 1000L)
                )
            else -> coordState.selectedDistance.title
        }
        val statusBadge = when {
            isAutoPaused -> getString(R.string.notification_badge_auto_paused)
            isPaused -> getString(R.string.notification_badge_paused)
            else -> getString(R.string.notification_badge_live)
        }
        val dotDrawable = if (isPaused) R.drawable.notif_dot_paused else R.drawable.notif_dot_live
        val badgeColor = ContextCompat.getColor(
            this,
            if (isPaused) R.color.notif_pause_amber else R.color.notif_accent
        )

        val duration = TimeFormatter.formatDurationCompact(snap.elapsedMs)
        val distanceText = if (telemetry.exactMeters >= 1000) {
            String.format(java.util.Locale.US, "%.2f km", telemetry.exactDistanceCm / 100_000.0)
        } else {
            TimeFormatter.formatCentimeterDistance(telemetry.exactDistanceCm)
        }
        val livePace = if (telemetry.currentPaceSecPerKm > 0) {
            "${TimeFormatter.formatPace(telemetry.currentPaceSecPerKm)} /km"
        } else {
            "--:-- /km"
        }
        val avgPaceRaw = if (telemetry.avgPaceSecPerKm > 0) {
            TimeFormatter.formatPace(telemetry.avgPaceSecPerKm)
        } else {
            "--:--"
        }
        val avgPace = "$avgPaceRaw /km"
        val speedText = TimeFormatter.formatSpeedKmh(telemetry.currentSpeedMps * 3.6f)

        val targetMeters = if (coordState.selectedDistance == SprintDistance.CUSTOM) {
            coordState.customTargetMeters.coerceAtLeast(0)
        } else {
            0
        }
        val targetTimeSeconds = if (coordState.selectedDistance == SprintDistance.CUSTOM) {
            coordState.customTargetTimeSeconds.coerceAtLeast(0)
        } else {
            0
        }
        val progressPercent: Int
        val progressLabel: String
        when {
            targetMeters > 0 -> {
                val targetCm = targetMeters.toLong() * 100L
                progressPercent = ((telemetry.exactDistanceCm.toDouble() / targetCm.toDouble()) * 100.0)
                    .roundToInt()
                    .coerceIn(0, 100)
                progressLabel = getString(R.string.notification_progress_target_format, targetMeters, progressPercent)
            }
            targetTimeSeconds > 0 -> {
                val targetMs = targetTimeSeconds.toLong() * 1000L
                progressPercent = ((snap.elapsedMs.toDouble() / targetMs.toDouble()) * 100.0)
                    .roundToInt()
                    .coerceIn(0, 100)
                progressLabel = getString(
                    R.string.notification_progress_target_time_format,
                    TimeFormatter.formatDurationCompact(targetMs),
                    progressPercent
                )
            }
            else -> {
                val splitRemainderM = (telemetry.exactMeters % 500).coerceIn(0, 499)
                progressPercent = ((splitRemainderM / 500.0) * 100.0).roundToInt().coerceIn(0, 100)
                progressLabel = getString(R.string.notification_progress_split_format, progressPercent)
            }
        }

        val compactView = RemoteViews(packageName, R.layout.notification_live_run_compact).apply {
            setImageViewResource(R.id.notif_status_dot, dotDrawable)
            setTextViewText(R.id.notif_status_badge, statusBadge)
            setTextColor(R.id.notif_status_badge, badgeColor)
            setTextViewText(R.id.notif_mode_chip, modeLabel)
            setTextViewText(R.id.notif_timer_text, duration)
            setTextViewText(R.id.notif_compact_distance, distanceText)
            setTextViewText(
                R.id.notif_compact_secondary,
                getString(R.string.notification_compact_secondary_format, avgPaceRaw, speedText)
            )
        }

        val expandedView = RemoteViews(packageName, R.layout.notification_live_run_expanded).apply {
            setImageViewResource(R.id.notif_status_dot, dotDrawable)
            setTextViewText(R.id.notif_status_badge, statusBadge)
            setTextColor(R.id.notif_status_badge, badgeColor)
            setTextViewText(R.id.notif_mode_chip, modeLabel)
            setTextViewText(R.id.notif_timer_text, duration)
            setTextViewText(R.id.notif_distance_value, distanceText)
            setTextViewText(R.id.notif_live_pace_value, livePace)
            setTextViewText(R.id.notif_avg_pace_value, avgPace)
            setProgressBar(R.id.notif_progress_bar, 100, progressPercent, false)
            setTextViewText(R.id.notif_progress_label, progressLabel)
            setTextViewText(
                R.id.notif_biomechanics_footer,
                getString(
                    R.string.notification_biomechanics_format,
                    speedText,
                    telemetry.cadenceSpm,
                    telemetry.caloriesKcal,
                    telemetry.stepsCount
                )
            )
        }

        val title = getString(
            when {
                isAutoPaused -> R.string.notification_tracking_auto_paused
                isPaused -> R.string.notification_tracking_paused
                else -> R.string.notification_tracking_title
            }
        )

        return baseNotificationBuilder(
            title = title,
            compactText = "$duration · $distanceText · $avgPace",
            subText = modeLabel,
            isPaused = isPaused,
            elapsedMs = snap.elapsedMs
        )
            .setCustomContentView(compactView)
            .setCustomBigContentView(expandedView)
            .setStyle(NotificationCompat.DecoratedCustomViewStyle())
            .build()
    }

    private fun buildFallbackNotification(app: DeltaRunApp): Notification {
        val snap = app.container.stopwatchEngine.snapshot()
        val telemetry = app.container.gpsRunTracker.snapshot()
        val coordState = app.container.stopwatchCoordinator.state.value
        val isPaused = snap.status == StopwatchStatus.PAUSED
        val isAutoPaused = isPaused && coordState.autoPausedByInactivity

        val modeLabel = when {
            coordState.selectedDistance == SprintDistance.CUSTOM && coordState.customTargetMeters > 0 ->
                getString(R.string.distance_custom_title, coordState.customTargetMeters)
            coordState.selectedDistance == SprintDistance.CUSTOM && coordState.customTargetTimeSeconds > 0 ->
                getString(
                    R.string.distance_custom_time_title,
                    TimeFormatter.formatDurationCompact(coordState.customTargetTimeSeconds * 1000L)
                )
            else -> coordState.selectedDistance.title
        }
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
        val speedText = TimeFormatter.formatSpeedKmh(telemetry.currentSpeedMps * 3.6f)
        val compactBody = "$duration  ·  $distance  ·  $avgPace /km"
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

        return baseNotificationBuilder(
            title = title,
            compactText = compactBody,
            subText = modeLabel,
            isPaused = isPaused,
            elapsedMs = snap.elapsedMs
        )
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .setBigContentTitle(title)
                    .setSummaryText(modeLabel)
                    .bigText(detailedBody)
            )
            .build()
    }

    private fun baseNotificationBuilder(
        title: String,
        compactText: String,
        subText: String,
        isPaused: Boolean,
        elapsedMs: Long
    ): NotificationCompat.Builder {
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

        val largeLogo = getOrLoadLargeLogo()
        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_runner)
            .apply { if (largeLogo != null) setLargeIcon(largeLogo) }
            .setColor(NOTIFICATION_ACCENT_COLOR)
            .setContentTitle(title)
            .setContentText(compactText)
            .setSubText(subText)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setCategory(NotificationCompat.CATEGORY_WORKOUT)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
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
                .setWhen(System.currentTimeMillis() - elapsedMs.coerceAtLeast(0L))
        } else {
            builder
                .setUsesChronometer(false)
                .setShowWhen(false)
        }
        return builder
    }

    internal fun getOrLoadLargeLogo(): android.graphics.Bitmap? {
        if (!largeLogoAttempted) {
            largeLogoAttempted = true
            cachedLargeLogo = runCatching {
                android.graphics.BitmapFactory.decodeResource(resources, R.drawable.deltarun_brand_logo_round)
            }.getOrNull()
        }
        return cachedLargeLogo
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.notification_channel_tracking),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                setShowBadge(false)
                setSound(null, null)
                enableVibration(false)
            }
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            runCatching { manager?.createNotificationChannel(channel) }
        }
    }

    private fun canPostNotification(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return false
        }
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        return manager?.areNotificationsEnabled() != false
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

    private fun stopForegroundCompat() {
        runCatching {
            stopForeground(STOP_FOREGROUND_REMOVE)
        }
        isForegroundStarted = false
    }

    companion object {
        private const val CHANNEL_ID = "deltarun_live_run_tracking"
        private const val NOTIFICATION_ID = 4401
        private const val NOTIFICATION_ACCENT_COLOR = 0xFFD93848.toInt()
        private const val MAX_WAKELOCK_MS = 6L * 60L * 60L * 1000L

        const val ACTION_START_OR_UPDATE = "com.luckydev.deltarun.location.START"
        const val ACTION_STOP_SERVICE = "com.luckydev.deltarun.location.STOP_SERVICE"
        const val ACTION_PAUSE_RUN = "com.luckydev.deltarun.location.PAUSE"
        const val ACTION_RESUME_RUN = "com.luckydev.deltarun.location.RESUME"
        const val ACTION_FINISH_RUN = "com.luckydev.deltarun.location.FINISH"

        fun startOrUpdate(context: Context) {
            val fine = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
            val coarse = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
            if (!fine && !coarse) return

            val intent = Intent(context, RunTrackingService::class.java).apply {
                action = ACTION_START_OR_UPDATE
            }
            try {
                ContextCompat.startForegroundService(context, intent)
            } catch (t: Throwable) {
                DeltaRunLog.w("RunTrackingService", "Unable to start foreground tracking service", t)
            }
        }

        fun stop(context: Context) {
            try {
                context.stopService(Intent(context, RunTrackingService::class.java))
            } catch (t: Throwable) {
                DeltaRunLog.w("RunTrackingService", "Unable to stop tracking service", t)
            }
        }
    }
}
