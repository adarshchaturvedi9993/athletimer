package com.luckydev.deltarun.ui.screens.runtracking

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.luckydev.deltarun.R
import com.luckydev.deltarun.domain.model.GpsRunTelemetry
import com.luckydev.deltarun.domain.model.StopwatchStatus
import com.luckydev.deltarun.ui.StopwatchUiState
import com.luckydev.deltarun.ui.VolumeBannerType
import com.luckydev.deltarun.ui.theme.JetBrainsMonoFontFamily
import com.luckydev.deltarun.ui.theme.LocalDeltaRunColors
import kotlin.math.roundToInt

@Composable
internal fun RunTrackingHeader(
    tagPrefix: String,
    screenTitle: String,
    screenSubtitle: String,
    isLocked: Boolean,
    isCompactScreen: Boolean,
    gpsTelemetry: GpsRunTelemetry,
    distanceLockedMsg: String,
    onOpenWarmUp: () -> Unit,
    onEditTargetClick: (() -> Unit)?,
    onRequestLocationPermission: () -> Unit,
    onExitToHome: (String) -> Unit
) {
    val colors = LocalDeltaRunColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp)
        ) {
            Text(
                text = screenTitle,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontSize = if (isCompactScreen) 18.sp else 20.sp,
                    color = colors.primaryText
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = screenSubtitle,
                style = MaterialTheme.typography.labelSmall.copy(
                    color = colors.secondaryText,
                    fontSize = if (isCompactScreen) 10.sp else 11.sp
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (!isLocked) {
                HeaderActionPill(
                    icon = Icons.Filled.SelfImprovement,
                    label = stringResource(R.string.run_tracking_warmup_short),
                    onClick = onOpenWarmUp,
                    isCompact = isCompactScreen,
                    testTag = "${tagPrefix}_warmup_button"
                )
            }

            if (onEditTargetClick != null && !isLocked) {
                HeaderActionPill(
                    icon = Icons.Filled.Tune,
                    label = stringResource(R.string.custom_run_edit_target),
                    onClick = onEditTargetClick,
                    isCompact = isCompactScreen,
                    testTag = "${tagPrefix}_edit_button"
                )
            }

            UnifiedGpsChip(
                gpsTelemetry = gpsTelemetry,
                onRequestPermission = onRequestLocationPermission
            )

            Surface(
                color = colors.surfaceSubtle,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(0.5.dp, colors.hairline),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onExitToHome(distanceLockedMsg) }
                    .testTag("${tagPrefix}_home_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Home,
                        contentDescription = stringResource(R.string.nav_home),
                        tint = colors.accent,
                        modifier = Modifier.size(16.dp)
                    )
                    if (!isCompactScreen) {
                        Text(
                            text = stringResource(R.string.nav_home),
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = colors.primaryText,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 11.5.sp
                            ),
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun RunTrackingStatusBanner(
    uiState: StopwatchUiState,
    showHydrationCue: Boolean
) {
    val colors = LocalDeltaRunColors.current
    val showAutoPausedBanner = uiState.status == StopwatchStatus.PAUSED && uiState.autoPausedByInactivity
    AnimatedVisibility(visible = uiState.volumeBanner != null || showAutoPausedBanner || showHydrationCue) {
        val msg = when (uiState.volumeBanner?.type) {
            VolumeBannerType.STARTED -> stringResource(R.string.volume_started_notice)
            VolumeBannerType.PAUSED -> stringResource(R.string.volume_paused_notice)
            VolumeBannerType.RESUMED -> stringResource(R.string.volume_resumed_notice)
            VolumeBannerType.STOPPED -> stringResource(R.string.volume_stopped_notice)
            VolumeBannerType.AUTO_PAUSED -> stringResource(R.string.auto_paused_notice)
            VolumeBannerType.AUTO_RESUMED -> stringResource(R.string.auto_resumed_notice)
            VolumeBannerType.TARGET_REACHED -> stringResource(R.string.target_reached_notice)
            VolumeBannerType.SEQUENCE_CANCELLED -> stringResource(R.string.volume_seq_cancelled_notice)
            null -> if (showAutoPausedBanner) {
                stringResource(R.string.auto_paused_notice)
            } else {
                stringResource(R.string.long_run_hydration_cue)
            }
        }
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = colors.accent.copy(alpha = 0.12f),
            shape = RoundedCornerShape(12.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (uiState.volumeBanner == null && showHydrationCue) {
                    Icon(
                        imageVector = Icons.Filled.WaterDrop,
                        contentDescription = null,
                        tint = colors.accent,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                } else if (uiState.volumeBanner?.type == VolumeBannerType.TARGET_REACHED) {
                    Icon(
                        imageVector = Icons.Filled.Flag,
                        contentDescription = null,
                        tint = colors.accent,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                }
                Text(
                    text = msg,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = if (colors.isDark) colors.accent else colors.primaryText,
                        fontWeight = FontWeight.SemiBold
                    )
                )
            }
        }
    }
}

@Composable
internal fun HeaderActionPill(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    isCompact: Boolean,
    testTag: String
) {
    val colors = LocalDeltaRunColors.current
    Surface(
        color = colors.surfaceSubtle,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(0.5.dp, colors.hairline),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = if (isCompact) 7.dp else 9.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = colors.accent,
                modifier = Modifier.size(13.dp)
            )
            if (!isCompact) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = colors.primaryText,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 10.sp
                    ),
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
internal fun UnifiedGpsChip(
    gpsTelemetry: GpsRunTelemetry,
    onRequestPermission: () -> Unit
) {
    val colors = LocalDeltaRunColors.current
    val accuracy = gpsTelemetry.accuracyMeters?.roundToInt()

    val (text, tint) = when {
        !gpsTelemetry.hasPermission -> stringResource(R.string.gps_chip_enable) to colors.danger
        gpsTelemetry.hasFix && accuracy != null ->
            stringResource(R.string.gps_chip_accuracy_format, accuracy) to colors.accent
        else -> stringResource(R.string.gps_chip_acquiring) to colors.secondaryAccent
    }

    Surface(
        color = colors.surfaceSubtle,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(
            width = 0.5.dp,
            color = if (!gpsTelemetry.hasPermission) colors.danger.copy(alpha = 0.6f) else colors.hairline
        ),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(10.dp))
            .clickable(enabled = !gpsTelemetry.hasPermission, onClick = onRequestPermission)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.GpsFixed,
                contentDescription = text,
                tint = tint,
                modifier = Modifier.size(12.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontFeatureSettings = "tnum",
                    color = tint,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 10.sp
                )
            )
        }
    }
}
