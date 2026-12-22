package com.virgees.deltarun.ui.screens.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.outlined.Contrast
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.virgees.deltarun.R
import com.virgees.deltarun.domain.model.AppSettings
import com.virgees.deltarun.domain.model.SprintDistance
import com.virgees.deltarun.domain.model.StopwatchSession
import com.virgees.deltarun.domain.model.StopwatchStatus
import com.virgees.deltarun.health.HealthConnectAvailability
import com.virgees.deltarun.health.HealthConnectUiState
import com.virgees.deltarun.location.BackgroundReadinessState
import com.virgees.deltarun.location.isMandatoryRunSetupComplete
import com.virgees.deltarun.ui.VolumeBannerType
import com.virgees.deltarun.ui.components.ReferenceAmber
import com.virgees.deltarun.ui.components.ReferenceAmberSolid
import com.virgees.deltarun.ui.components.ReferenceAppIconBadge
import com.virgees.deltarun.ui.components.ReferenceBodyMutedDark
import com.virgees.deltarun.ui.components.ReferenceCircularIconButton
import com.virgees.deltarun.ui.components.ReferenceEmeraldBright
import com.virgees.deltarun.ui.components.ReferenceEmeraldInk
import com.virgees.deltarun.ui.components.ReferenceModalBorderDark
import com.virgees.deltarun.ui.components.ReferenceBadgeBgDark
import com.virgees.deltarun.ui.components.ReferenceModalFillDark
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import com.virgees.deltarun.domain.model.GpsRunTelemetry
import com.virgees.deltarun.ui.components.ReferenceDangerRed
import com.virgees.deltarun.ui.theme.LocalDeltaRunColors
import kotlin.math.roundToInt

@Composable
internal fun HomeHeaderBar(
    onNavigateToSettings: () -> Unit,
    settings: AppSettings = AppSettings(),
    status: StopwatchStatus = StopwatchStatus.READY,
    selectedDistance: SprintDistance = SprintDistance.D100M,
    isGpsMode: Boolean = false,
    gpsTelemetry: GpsRunTelemetry? = null,
    backgroundReadiness: BackgroundReadinessState = BackgroundReadinessState(),
    healthConnectState: HealthConnectUiState = HealthConnectUiState(),
    isMusicPlaying: Boolean = false,
    isRunning: Boolean = false,
    onOpenBackgroundPermissions: () -> Unit = {},
    onOpenVolumeMusicPrompt: () -> Unit = onNavigateToSettings,
    onRequestGpsPermission: (() -> Unit)? = null,
    onToggleTheme: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = LocalDeltaRunColors.current
    val titleColor = if (colors.isDark) Color(0xFFF6ECE8) else colors.primaryText
    val mutedColor = if (colors.isDark) ReferenceBodyMutedDark else colors.secondaryText

    val hcRequired = healthConnectState.availability == HealthConnectAvailability.AVAILABLE
    val hcMissing = if (hcRequired && !healthConnectState.hasCorePermissions) 1 else 0
    val totalChecks = 5 + if (hcRequired) 1 else 0
    val missingChecks = backgroundReadiness.missingCount + hcMissing
    val grantedChecks = (totalChecks - missingChecks).coerceIn(0, totalChecks)
    val allReady = isMandatoryRunSetupComplete(backgroundReadiness, healthConnectState)

    val isCompleted = status == StopwatchStatus.COMPLETED
    val isPaused = status == StopwatchStatus.PAUSED
    val isActiveRun = status == StopwatchStatus.RUNNING
    val showSprintTitle = isCompleted || (!isGpsMode && (isActiveRun || isPaused))

    val headerTitle = if (showSprintTitle) {
        selectedDistance.title.uppercase()
    } else {
        stringResource(R.string.app_name).uppercase()
    }

    val gpsAccuracy = gpsTelemetry?.accuracyMeters?.roundToInt()
    val (pillBg, pillInk, pillText, showCheckIcon) = when {
        isCompleted -> Quad(
            ReferenceEmeraldBright,
            ReferenceEmeraldInk,
            stringResource(R.string.status_completed).uppercase(),
            true
        )
        isGpsMode && status == StopwatchStatus.READY && gpsTelemetry != null -> when {
            !gpsTelemetry.hasPermission -> Quad(
                if (colors.isDark) ReferenceModalFillDark else colors.surfaceSubtle,
                if (colors.isDark) ReferenceBodyMutedDark else colors.secondaryText,
                stringResource(R.string.home_gps_off_pill),
                false
            )
            gpsTelemetry.hasFix && gpsAccuracy != null -> Quad(
                ReferenceEmeraldBright,
                ReferenceEmeraldInk,
                stringResource(R.string.home_gps_accuracy_pill_format, gpsAccuracy),
                false
            )
            else -> Quad(
                ReferenceAmberSolid,
                Color(0xFF18080D),
                stringResource(R.string.home_gps_searching_pill),
                false
            )
        }
        isActiveRun -> Quad(
            ReferenceDangerRed,
            Color.White,
            stringResource(R.string.status_running).uppercase(),
            false
        )
        isPaused -> Quad(
            ReferenceAmberSolid,
            Color(0xFF18080D),
            stringResource(R.string.status_paused).uppercase(),
            false
        )
        allReady -> Quad(
            ReferenceEmeraldBright,
            ReferenceEmeraldInk,
            stringResource(R.string.status_ready).uppercase(),
            false
        )
        else -> Quad(
            ReferenceAmberSolid,
            Color(0xFF18080D),
            stringResource(R.string.home_perm_setup_pill_format, grantedChecks, totalChecks),
            false
        )
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f)
        ) {
            ReferenceAppIconBadge(size = 38.dp)
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = headerTitle,
                    style = MaterialTheme.typography.titleLarge.copy(
                        color = titleColor,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        letterSpacing = 0.8.sp
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!showSprintTitle) {
                    Text(
                        text = stringResource(R.string.header_status_label).uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = mutedColor,
                            letterSpacing = 0.7.sp,
                            fontSize = 10.sp
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (onToggleTheme != null) {
                ReferenceCircularIconButton(
                    icon = Icons.Outlined.Contrast,
                    contentDescription = stringResource(R.string.cooldown_toggle_theme_desc),
                    onClick = onToggleTheme,
                    visualSize = 36.dp
                )
            }

            Surface(
                color = pillBg,
                shape = CircleShape,
                border = if (isGpsMode && status == StopwatchStatus.READY && gpsTelemetry?.hasPermission == false) {
                    BorderStroke(1.dp, if (colors.isDark) ReferenceModalBorderDark else colors.hairline)
                } else {
                    null
                },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .clickable(
                        onClick = {
                            if (isGpsMode && status == StopwatchStatus.READY && gpsTelemetry?.hasPermission == false && onRequestGpsPermission != null) {
                                onRequestGpsPermission()
                            } else if (!allReady) {
                                onOpenBackgroundPermissions()
                            } else if (isMusicPlaying) {
                                onOpenVolumeMusicPrompt()
                            } else {
                                onOpenBackgroundPermissions()
                            }
                        }
                    )
                    .testTag("home_permission_status_pill")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                ) {
                    if (showCheckIcon) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = pillInk,
                            modifier = Modifier.size(13.dp)
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(pillInk)
                        )
                    }
                    Text(
                        text = pillText,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = pillInk,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.6.sp,
                            fontSize = 10.5.sp
                        ),
                        maxLines = 1
                    )
                }
            }
        }
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

@Composable
internal fun VolumeFeedbackBanner(
    bannerType: VolumeBannerType?
) {
    val colors = LocalDeltaRunColors.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 34.dp),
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
                VolumeBannerType.SEQUENCE_CANCELLED -> stringResource(R.string.volume_seq_cancelled_notice)
                null -> ""
            }
            Surface(
                color = if (colors.isDark) ReferenceModalFillDark else colors.glassFillElevated,
                shape = CircleShape,
                border = BorderStroke(
                    1.dp,
                    if (colors.isDark) ReferenceModalBorderDark else colors.hairline
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("volume_feedback_banner")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = null,
                        tint = if (colors.isDark) Color(0xFFF6ECE8) else colors.primaryText,
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .size(16.dp)
                    )
                    Text(
                        text = bannerText.uppercase(),
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = if (colors.isDark) Color(0xFFF6ECE8) else colors.primaryText,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.7.sp,
                            fontSize = 11.5.sp
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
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
    val colors = LocalDeltaRunColors.current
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
            if (colors.isDark) ReferenceBodyMutedDark else colors.secondaryText,
            if (colors.isDark) ReferenceBadgeBgDark else colors.surfaceSubtle
        )
        StopwatchStatus.RUNNING -> Triple(
            stringResource(R.string.status_running),
            ReferenceEmeraldBright,
            ReferenceEmeraldBright.copy(alpha = 0.16f)
        )
        StopwatchStatus.PAUSED -> Triple(
            stringResource(R.string.status_paused),
            ReferenceAmberSolid,
            ReferenceAmberSolid.copy(alpha = 0.18f)
        )
        StopwatchStatus.COMPLETED -> Triple(
            stringResource(R.string.status_completed),
            ReferenceEmeraldBright,
            ReferenceEmeraldBright.copy(alpha = 0.16f)
        )
    }

    val animatedContainer by animateColorAsState(
        targetValue = containerColor,
        animationSpec = tween(if (animationsEnabled) 200 else 0),
        label = "status_pill_bg"
    )

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Surface(
            color = animatedContainer,
            shape = CircleShape,
            border = BorderStroke(0.8.dp, dotColor.copy(alpha = 0.55f)),
            modifier = Modifier.testTag("stopwatch_status_pill")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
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
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = colors.primaryText,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                )
            }
        }

        AnimatedVisibility(
            visible = isPersonalBest,
            enter = fadeIn(tween(220)) + scaleIn(
                initialScale = 0.84f,
                animationSpec = spring(dampingRatio = 0.65f, stiffness = 420f)
            ),
            exit = fadeOut(tween(150)) + scaleOut(targetScale = 0.88f)
        ) {
            Column {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(ReferenceAmberSolid)
                        .padding(horizontal = 11.dp, vertical = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.EmojiEvents,
                        contentDescription = stringResource(R.string.personal_best_badge),
                        tint = Color(0xFF18080D),
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = stringResource(R.string.personal_best_badge).uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = Color(0xFF18080D),
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }
        }
    }
}

@Composable
internal fun HomeStudioQuickDeck(
    best100m: StopwatchSession?,
    best200m: StopwatchSession?,
    best400m: StopwatchSession?,
    showCentiseconds: Boolean,
    onOpenWarmUpGuide: () -> Unit,
    onOpenCoolDownGuide: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalDeltaRunColors.current
    val cardBg = if (colors.isDark) ReferenceModalFillDark else colors.cardBackground
    val cardBorder = if (colors.isDark) ReferenceModalBorderDark else colors.hairline
    val titleColor = if (colors.isDark) Color(0xFFF6ECE8) else colors.primaryText
    val mutedColor = if (colors.isDark) ReferenceBodyMutedDark else colors.secondaryText

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        CoachQuickCard(
            title = stringResource(R.string.home_quick_warmup_title).uppercase(),
            subtitle = stringResource(R.string.home_quick_warmup_sub).uppercase(),
            iconTint = if (colors.isDark) ReferenceAmberSolid else colors.warning,
            icon = Icons.AutoMirrored.Filled.DirectionsRun,
            cardBg = cardBg,
            cardBorder = cardBorder,
            titleColor = titleColor,
            mutedColor = mutedColor,
            onClick = onOpenWarmUpGuide,
            modifier = Modifier
                .weight(1f)
                .testTag("home_open_warmup_card")
        )

        CoachQuickCard(
            title = stringResource(R.string.home_quick_cooldown_title).uppercase(),
            subtitle = stringResource(R.string.home_quick_cooldown_sub).uppercase(),
            iconTint = if (colors.isDark) ReferenceEmeraldBright else colors.success,
            icon = Icons.Filled.SelfImprovement,
            cardBg = cardBg,
            cardBorder = cardBorder,
            titleColor = titleColor,
            mutedColor = mutedColor,
            onClick = onOpenCoolDownGuide,
            modifier = Modifier
                .weight(1f)
                .testTag("home_open_cooldown_card")
        )
    }
}

@Composable
private fun CoachQuickCard(
    title: String,
    subtitle: String,
    iconTint: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    cardBg: Color,
    cardBorder: Color,
    titleColor: Color,
    mutedColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = cardBg,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, cardBorder),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(18.dp))
            .clickable(role = Role.Button, onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = iconTint,
                    modifier = Modifier.size(18.dp)
                )
                Icon(
                    imageVector = Icons.Filled.ChevronRight,
                    contentDescription = null,
                    tint = mutedColor.copy(alpha = 0.7f),
                    modifier = Modifier.size(16.dp)
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge.copy(
                        color = titleColor,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        letterSpacing = 0.4.sp
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = mutedColor,
                        fontSize = 10.sp,
                        letterSpacing = 0.4.sp
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
