package com.virgees.deltarun.ui.screens.runtracking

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
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.virgees.deltarun.R
import com.virgees.deltarun.domain.model.GpsRunTelemetry
import com.virgees.deltarun.domain.model.StopwatchStatus
import com.virgees.deltarun.ui.StopwatchUiState
import com.virgees.deltarun.ui.VolumeBannerType
import com.virgees.deltarun.ui.components.ReferenceAmber
import com.virgees.deltarun.ui.components.ReferenceAmberBgDark
import com.virgees.deltarun.ui.components.ReferenceBadgeBgDark
import com.virgees.deltarun.ui.components.ReferenceBadgeBorderDark
import com.virgees.deltarun.ui.components.ReferenceBodyMutedDark
import com.virgees.deltarun.ui.components.ReferenceDangerRed
import com.virgees.deltarun.ui.components.ReferenceEmeraldBright
import com.virgees.deltarun.ui.components.ReferenceRoseAccent
import com.virgees.deltarun.ui.theme.LocalDeltaRunColors
import com.virgees.deltarun.ui.theme.RobotoCondensedFontFamily
import com.virgees.deltarun.ui.theme.SoraFontFamily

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
    val isDark = colors.isDark
    val pillFill = if (isDark) ReferenceBadgeBgDark else colors.surfaceSubtle
    val pillBorder = if (isDark) ReferenceBadgeBorderDark else colors.hairline
    val titleColor = if (isDark) Color(0xFFF6ECE8) else colors.primaryText
    val subtitleColor = if (isDark) ReferenceBodyMutedDark else colors.secondaryText
    val iconTint = if (isDark) ReferenceRoseAccent else colors.accent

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
                text = screenTitle.uppercase(),
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = RobotoCondensedFontFamily,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.6.sp,
                    fontSize = if (isCompactScreen) 18.sp else 21.sp,
                    color = titleColor
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = screenSubtitle,
                style = MaterialTheme.typography.labelSmall.copy(
                    color = subtitleColor,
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
                color = pillFill,
                shape = CircleShape,
                border = BorderStroke(1.dp, pillBorder),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .clickable { onExitToHome(distanceLockedMsg) }
                    .testTag("${tagPrefix}_home_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Home,
                        contentDescription = stringResource(R.string.nav_home),
                        tint = iconTint,
                        modifier = Modifier.size(16.dp)
                    )
                    if (!isCompactScreen) {
                        Text(
                            text = stringResource(R.string.nav_home).uppercase(),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = RobotoCondensedFontFamily,
                                color = titleColor,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp,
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
    val isDark = colors.isDark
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
        val amberTone = if (isDark) ReferenceAmber else colors.warning
        val bannerBg = if (isDark) ReferenceAmberBgDark else colors.warning.copy(alpha = 0.14f)
        val bannerBorder = amberTone.copy(alpha = if (isDark) 0.55f else 0.5f)
        val bannerInk = if (isDark) ReferenceAmber else colors.primaryText
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = bannerBg,
            shape = CircleShape,
            border = BorderStroke(1.dp, bannerBorder)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (uiState.volumeBanner == null && showHydrationCue) {
                    Icon(
                        imageVector = Icons.Filled.WaterDrop,
                        contentDescription = null,
                        tint = amberTone,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                } else if (uiState.volumeBanner?.type == VolumeBannerType.TARGET_REACHED) {
                    Icon(
                        imageVector = Icons.Filled.Flag,
                        contentDescription = null,
                        tint = amberTone,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Text(
                    text = msg,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = RobotoCondensedFontFamily,
                        color = bannerInk,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.4.sp
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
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
    val isDark = colors.isDark
    val pillFill = if (isDark) ReferenceBadgeBgDark else colors.surfaceSubtle
    val pillBorder = if (isDark) ReferenceBadgeBorderDark else colors.hairline
    val iconTint = if (isDark) ReferenceRoseAccent else colors.accent
    val textColor = if (isDark) Color(0xFFF6ECE8) else colors.primaryText

    Surface(
        color = pillFill,
        shape = CircleShape,
        border = BorderStroke(1.dp, pillBorder),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = if (isCompact) 8.dp else 11.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = iconTint,
                modifier = Modifier.size(14.dp)
            )
            if (!isCompact) {
                Text(
                    text = label.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = RobotoCondensedFontFamily,
                        color = textColor,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.4.sp,
                        fontSize = 10.5.sp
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
    val isDark = colors.isDark
    var showDiagnostics by remember { mutableStateOf(false) }

    val acc = gpsTelemetry.accuracyMeters
    val (text, tint) = when {
        !gpsTelemetry.hasPermission ->
            stringResource(R.string.gps_chip_enable) to (if (isDark) ReferenceDangerRed else colors.danger)
        gpsTelemetry.hasFix && acc != null ->
            formatCompactAccuracyText(acc) to accuracyTierColor(acc, isDark)
        else ->
            stringResource(R.string.gps_chip_acquiring) to (if (isDark) ReferenceAmber else colors.secondaryAccent)
    }

    val pillFill = if (isDark) ReferenceBadgeBgDark else colors.surfaceSubtle
    val pillBorder = when {
        !gpsTelemetry.hasPermission -> (if (isDark) ReferenceDangerRed else colors.danger).copy(alpha = 0.65f)
        gpsTelemetry.hasFix && acc != null -> tint.copy(alpha = 0.45f)
        isDark -> ReferenceBadgeBorderDark
        else -> colors.hairline
    }

    Surface(
        color = pillFill,
        shape = CircleShape,
        border = BorderStroke(width = 1.dp, color = pillBorder),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(CircleShape)
            .clickable(
                onClick = {
                    if (!gpsTelemetry.hasPermission) {
                        onRequestPermission()
                    } else {
                        showDiagnostics = true
                    }
                }
            )
            .testTag("unified_gps_chip")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.GpsFixed,
                contentDescription = if (gpsTelemetry.hasPermission) {
                    stringResource(R.string.gnss_diag_open_desc)
                } else {
                    text
                },
                tint = tint,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = SoraFontFamily,
                    fontFeatureSettings = "tnum",
                    color = tint,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 10.5.sp
                ),
                maxLines = 1
            )
            if (gpsTelemetry.hasFix && gpsTelemetry.hasDualFrequencyL5) {
                Text(
                    text = stringResource(R.string.gps_chip_l5_badge),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = RobotoCondensedFontFamily,
                        color = if (isDark) ReferenceEmeraldBright else colors.accent,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.5.sp,
                        letterSpacing = 0.4.sp
                    ),
                    maxLines = 1
                )
            }
        }
    }

    if (showDiagnostics) {
        GnssPrecisionDialog(
            gpsTelemetry = gpsTelemetry,
            onDismiss = { showDiagnostics = false }
        )
    }
}
