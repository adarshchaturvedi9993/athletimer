package com.luckydev.athletimer.ui.screens.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.GppGood
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.SecurityUpdateWarning
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.clickable
import com.luckydev.athletimer.R
import com.luckydev.athletimer.domain.model.AppSettings
import com.luckydev.athletimer.domain.model.GpsRunTelemetry
import com.luckydev.athletimer.domain.model.StopwatchStatus
import com.luckydev.athletimer.health.HealthConnectAvailability
import com.luckydev.athletimer.health.HealthConnectUiState
import com.luckydev.athletimer.location.BackgroundReadinessState
import com.luckydev.athletimer.location.isMandatoryRunSetupComplete
import com.luckydev.athletimer.map.MapVisualStyle
import com.luckydev.athletimer.map.OfflineMapUiState
import com.luckydev.athletimer.ui.StopwatchUiState
import com.luckydev.athletimer.ui.VolumeBannerType
import com.luckydev.athletimer.ui.components.AthletimerMark
import com.luckydev.athletimer.ui.components.RunMapView
import com.luckydev.athletimer.ui.theme.BebasNeueFontFamily
import com.luckydev.athletimer.ui.theme.LocalAthletimerColors
import com.luckydev.athletimer.util.TimeFormatter

@Composable
internal fun HomeHeaderBar(
    onNavigateToSettings: () -> Unit,
    settings: AppSettings = AppSettings(),
    backgroundReadiness: BackgroundReadinessState = BackgroundReadinessState(),
    healthConnectState: HealthConnectUiState = HealthConnectUiState(),
    isMusicPlaying: Boolean = false,
    onOpenBackgroundPermissions: () -> Unit = {},
    onOpenVolumeMusicPrompt: () -> Unit = onNavigateToSettings
) {
    val colors = LocalAthletimerColors.current
    val hcRequired = healthConnectState.availability == HealthConnectAvailability.AVAILABLE
    val hcMissing = if (hcRequired && !healthConnectState.hasCorePermissions) 1 else 0
    val totalChecks = 5 + if (hcRequired) 1 else 0
    val missingChecks = backgroundReadiness.missingCount + hcMissing
    val grantedChecks = (totalChecks - missingChecks).coerceIn(0, totalChecks)
    val allReady = isMandatoryRunSetupComplete(backgroundReadiness, healthConnectState)

    val permTint = if (allReady) colors.success else colors.danger
    val permLabel = if (allReady) {
        stringResource(R.string.home_perm_ready_pill)
    } else {
        stringResource(R.string.home_perm_setup_pill_format, grantedChecks, totalChecks)
    }

    val (volLabel, volTint, volIcon) = when {
        !settings.volumeControlsEnabled -> Triple(
            stringResource(R.string.home_sprint_vol_off),
            colors.secondaryText,
            Icons.Filled.VolumeUp
        )
        isMusicPlaying && !settings.volumeAllowWhenMusicPlaying -> Triple(
            stringResource(R.string.home_sprint_vol_paused_music),
            colors.secondaryAccent,
            Icons.Filled.MusicNote
        )
        else -> Triple(
            stringResource(R.string.home_sprint_vol_active),
            colors.accent,
            Icons.Filled.VolumeUp
        )
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.accent.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.35f)),
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        AthletimerMark(
                            accentColor = colors.accent,
                            secondaryColor = colors.secondaryAccent,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
                Column {
                    Text(
                        text = stringResource(R.string.app_name).uppercase(),
                        style = TextStyle(
                            fontFamily = BebasNeueFontFamily,
                            fontSize = 25.sp,
                            letterSpacing = 2.4.sp,
                            color = colors.primaryText
                        )
                    )
                    Text(
                        text = stringResource(R.string.header_status_label),
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = colors.secondaryAccent,
                            letterSpacing = 1.4.sp
                        )
                    )
                }
            }

            Surface(
                color = colors.cardBackground,
                shape = CircleShape,
                border = BorderStroke(1.dp, colors.divider)
            ) {
                IconButton(
                    onClick = onNavigateToSettings,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("header_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Settings,
                        contentDescription = stringResource(R.string.nav_settings),
                        tint = colors.primaryText
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = permTint.copy(alpha = 0.13f),
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, permTint.copy(alpha = 0.45f)),
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onOpenBackgroundPermissions)
                    .testTag("home_permission_status_pill")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Icon(
                        imageVector = if (allReady) Icons.Filled.GppGood else Icons.Filled.SecurityUpdateWarning,
                        contentDescription = permLabel,
                        tint = permTint,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = permLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = if (allReady && !colors.isDark) colors.primaryText else permTint,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            letterSpacing = 0.6.sp
                        ),
                        maxLines = 1
                    )
                }
            }

            Surface(
                color = volTint.copy(alpha = 0.12f),
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, volTint.copy(alpha = 0.4f)),
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onOpenVolumeMusicPrompt)
                    .testTag("home_volume_status_pill")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Icon(
                        imageVector = volIcon,
                        contentDescription = volLabel,
                        tint = volTint,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = volLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = if (colors.isDark) volTint else colors.primaryText,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            letterSpacing = 0.5.sp
                        ),
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
internal fun VolumeFeedbackBanner(
    bannerType: VolumeBannerType?
) {
    val colors = LocalAthletimerColors.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(32.dp),
        contentAlignment = Alignment.Center
    ) {
        AnimatedVisibility(
            visible = bannerType != null,
            enter = fadeIn(tween(150)) + slideInVertically { -it / 2 },
            exit = fadeOut(tween(220)) + slideOutVertically { -it / 2 }
        ) {
            val bannerText = when (bannerType) {
                VolumeBannerType.STARTED -> stringResource(R.string.volume_started_notice)
                VolumeBannerType.PAUSED -> stringResource(R.string.volume_paused_notice)
                VolumeBannerType.RESUMED -> stringResource(R.string.volume_resumed_notice)
                VolumeBannerType.STOPPED -> stringResource(R.string.volume_stopped_notice)
                VolumeBannerType.AUTO_PAUSED -> stringResource(R.string.auto_paused_notice)
                VolumeBannerType.AUTO_RESUMED -> stringResource(R.string.auto_resumed_notice)
                VolumeBannerType.TARGET_REACHED -> stringResource(R.string.target_reached_notice)
                null -> ""
            }
            Surface(
                color = colors.accent.copy(alpha = 0.16f),
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.55f)),
                modifier = Modifier.testTag("volume_feedback_banner")
            ) {
                Text(
                    text = bannerText,
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = if (colors.isDark) colors.accent else colors.primaryText,
                        fontWeight = FontWeight.Bold
                    ),
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
internal fun StatusPill(
    status: StopwatchStatus,
    isPersonalBest: Boolean,
    animationsEnabled: Boolean
) {
    val colors = LocalAthletimerColors.current
    val dotAlpha: Float = if (status == StopwatchStatus.RUNNING && animationsEnabled) {
        val infiniteTransition = rememberInfiniteTransition(label = "dot_pulse")
        val animDot by infiniteTransition.animateFloat(
            initialValue = 0.3f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(550),
                repeatMode = RepeatMode.Reverse
            ),
            label = "dot_alpha"
        )
        animDot
    } else {
        1f
    }

    val (label, dotColor, containerColor) = when (status) {
        StopwatchStatus.READY -> Triple(
            stringResource(R.string.status_ready),
            colors.secondaryText,
            colors.cardBackground
        )
        StopwatchStatus.RUNNING -> Triple(
            stringResource(R.string.status_running),
            colors.accent,
            colors.accent.copy(alpha = 0.14f)
        )
        StopwatchStatus.PAUSED -> Triple(
            stringResource(R.string.status_paused),
            colors.secondaryAccent,
            colors.secondaryAccent.copy(alpha = 0.14f)
        )
        StopwatchStatus.COMPLETED -> Triple(
            stringResource(R.string.status_completed),
            colors.accent,
            colors.accent.copy(alpha = 0.16f)
        )
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Surface(
            color = containerColor,
            shape = RoundedCornerShape(50),
            border = BorderStroke(1.dp, dotColor.copy(alpha = 0.45f)),
            modifier = Modifier.testTag("stopwatch_status_pill")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(
                            dotColor.copy(
                                alpha = if (status == StopwatchStatus.RUNNING && animationsEnabled) dotAlpha else 1f
                            )
                        )
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = colors.primaryText,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
        }

        AnimatedVisibility(
            visible = isPersonalBest,
            enter = fadeIn(tween(220)) + scaleIn(
                initialScale = 0.78f,
                animationSpec = spring(dampingRatio = 0.6f, stiffness = 420f)
            ),
            exit = fadeOut(tween(150)) + scaleOut(targetScale = 0.85f)
        ) {
            Column {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(colors.accent)
                        .padding(horizontal = 10.dp, vertical = 3.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.EmojiEvents,
                        contentDescription = stringResource(R.string.personal_best_badge),
                        tint = if (colors.isDark) colors.background else Color.White,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = stringResource(R.string.personal_best_badge),
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = if (colors.isDark) colors.background else Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }
        }
    }
}

@Composable
internal fun HomeTelemetryMetricsCard(
    uiState: StopwatchUiState,
    gpsTelemetry: GpsRunTelemetry,
    showCentiseconds: Boolean,
    isRunning: Boolean
) {
    val colors = LocalAthletimerColors.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = colors.cardBackground,
        border = BorderStroke(1.dp, colors.divider)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min)
            ) {
                TelemetryStatCell(
                    label = stringResource(R.string.telemetry_duration_label),
                    value = TimeFormatter.formatStopwatch(uiState.elapsedMs, showCentiseconds),
                    highlight = isRunning,
                    modifier = Modifier.weight(1f)
                )
                VerticalDivider(color = colors.divider.copy(alpha = 0.65f))
                TelemetryStatCell(
                    label = stringResource(R.string.gps_pace_label),
                    value = stringResource(
                        R.string.pace_per_km_spaced_format,
                        TimeFormatter.formatPace(gpsTelemetry.currentPaceSecPerKm)
                    ),
                    highlight = gpsTelemetry.currentPaceSecPerKm > 0,
                    modifier = Modifier.weight(1f)
                )
                VerticalDivider(color = colors.divider.copy(alpha = 0.65f))
                TelemetryStatCell(
                    label = stringResource(R.string.gps_avg_pace_label),
                    value = stringResource(
                        R.string.pace_per_km_spaced_format,
                        TimeFormatter.formatPace(gpsTelemetry.avgPaceSecPerKm)
                    ),
                    highlight = false,
                    modifier = Modifier.weight(1f)
                )
            }

            HorizontalDivider(color = colors.divider.copy(alpha = 0.65f))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min)
            ) {
                TelemetryStatCell(
                    label = stringResource(R.string.gps_speed_label),
                    value = TimeFormatter.formatSpeedKmh(gpsTelemetry.currentSpeedMps * 3.6f),
                    highlight = false,
                    modifier = Modifier.weight(1f)
                )
                VerticalDivider(color = colors.divider.copy(alpha = 0.65f))
                TelemetryStatCell(
                    label = if (gpsTelemetry.stepsCount > 0) {
                        stringResource(R.string.telemetry_cadence_steps_format, gpsTelemetry.stepsCount)
                    } else {
                        stringResource(R.string.gps_cadence_label)
                    },
                    value = TimeFormatter.formatCadence(gpsTelemetry.cadenceSpm),
                    highlight = gpsTelemetry.cadenceSpm > 0,
                    modifier = Modifier.weight(1f)
                )
                VerticalDivider(color = colors.divider.copy(alpha = 0.65f))
                TelemetryStatCell(
                    label = stringResource(R.string.telemetry_elev_kcal_label),
                    value = stringResource(
                        R.string.telemetry_elev_kcal_value_format,
                        gpsTelemetry.elevationGainMeters,
                        gpsTelemetry.caloriesKcal
                    ),
                    highlight = false,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun TelemetryStatCell(
    label: String,
    value: String,
    highlight: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = LocalAthletimerColors.current
    BoxWithConstraints(modifier = modifier) {
        val isTight = maxWidth < 106.dp
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (isTight) 6.dp else 10.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    color = colors.secondaryText,
                    fontSize = if (isTight) 8.sp else 9.sp,
                    letterSpacing = 0.5.sp
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = TextStyle(
                    fontFamily = BebasNeueFontFamily,
                    fontSize = if (isTight) 18.sp else 21.sp,
                    letterSpacing = 0.6.sp,
                    fontFeatureSettings = "tnum",
                    color = if (highlight && colors.isDark) colors.accent else colors.primaryText
                ),
                maxLines = 1
            )
        }
    }
}

@Composable
internal fun HomeLiveMapCard(
    gpsTelemetry: GpsRunTelemetry,
    isRunning: Boolean,
    animationsEnabled: Boolean,
    offlineMapState: OfflineMapUiState,
    mapVisualStyle: MapVisualStyle = MapVisualStyle.AUTO,
    onDownloadMap: () -> Unit,
    onCancelMapDownload: () -> Unit,
    onExpandMap: () -> Unit
) {
    val colors = LocalAthletimerColors.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = colors.cardBackground,
        border = BorderStroke(1.dp, colors.divider)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(190.dp)
                    .clip(RoundedCornerShape(18.dp))
            ) {
                RunMapView(
                    points = gpsTelemetry.routePoints,
                    currentLat = gpsTelemetry.currentLatitude,
                    currentLon = gpsTelemetry.currentLongitude,
                    currentBearingDeg = gpsTelemetry.currentBearingDeg,
                    isActive = isRunning,
                    animationsEnabled = animationsEnabled,
                    mapState = offlineMapState,
                    onDownloadMap = onDownloadMap,
                    onCancelDownload = onCancelMapDownload,
                    interactiveGestures = true,
                    onExpandClick = onExpandMap,
                    compactHud = true,
                    visualStyleOverride = mapVisualStyle,
                    modifier = Modifier.fillMaxSize()
                )
            }

            if (gpsTelemetry.splits.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(start = 12.dp, end = 12.dp, bottom = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    gpsTelemetry.splits.forEach { split ->
                        Surface(
                            color = colors.secondaryBackground,
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, colors.divider)
                        ) {
                            Text(
                                text = stringResource(
                                    R.string.split_chip_format,
                                    split.distanceMeters,
                                    TimeFormatter.formatPace(split.paceSecPerKm)
                                ),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = colors.primaryText,
                                    fontWeight = FontWeight.Bold
                                ),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
