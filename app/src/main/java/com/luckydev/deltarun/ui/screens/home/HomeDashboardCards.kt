package com.luckydev.deltarun.ui.screens.home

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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.GppGood
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.SecurityUpdateWarning
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.luckydev.deltarun.R
import com.luckydev.deltarun.domain.model.AppSettings
import com.luckydev.deltarun.domain.model.StopwatchStatus
import com.luckydev.deltarun.health.HealthConnectAvailability
import com.luckydev.deltarun.health.HealthConnectUiState
import com.luckydev.deltarun.location.BackgroundReadinessState
import com.luckydev.deltarun.location.isMandatoryRunSetupComplete
import com.luckydev.deltarun.ui.VolumeBannerType
import com.luckydev.deltarun.ui.components.DeltaRunMark
import com.luckydev.deltarun.ui.theme.BebasNeueFontFamily
import com.luckydev.deltarun.ui.theme.LocalDeltaRunColors

@Composable
internal fun HomeHeaderBar(
    onNavigateToSettings: () -> Unit,
    settings: AppSettings = AppSettings(),
    backgroundReadiness: BackgroundReadinessState = BackgroundReadinessState(),
    healthConnectState: HealthConnectUiState = HealthConnectUiState(),
    isMusicPlaying: Boolean = false,
    isRunning: Boolean = false,
    onOpenBackgroundPermissions: () -> Unit = {},
    onOpenVolumeMusicPrompt: () -> Unit = onNavigateToSettings
) {
    val colors = LocalDeltaRunColors.current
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
            Icons.AutoMirrored.Filled.VolumeUp
        )
        isMusicPlaying && !settings.volumeAllowWhenMusicPlaying -> Triple(
            stringResource(R.string.home_sprint_vol_paused_music),
            colors.secondaryAccent,
            Icons.Filled.MusicNote
        )
        else -> Triple(
            stringResource(R.string.home_sprint_vol_active),
            colors.accent,
            Icons.AutoMirrored.Filled.VolumeUp
        )
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(11.dp)
            ) {
                DeltaRunMark(
                    accentColor = colors.accent,
                    secondaryColor = colors.secondaryAccent,
                    isActive = isRunning,
                    animationsEnabled = settings.animationsEnabled,
                    modifier = Modifier.size(40.dp)
                )
                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(
                        text = stringResource(R.string.app_name).uppercase(),
                        style = TextStyle(
                            fontFamily = BebasNeueFontFamily,
                            fontSize = 24.sp,
                            letterSpacing = 2.2.sp,
                            color = colors.primaryText
                        )
                    )
                    Text(
                        text = stringResource(R.string.header_status_label),
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = colors.secondaryText,
                            letterSpacing = 1.2.sp,
                            fontSize = 10.sp
                        )
                    )
                }
            }

            Surface(
                color = colors.glassFillSubtle,
                shape = CircleShape,
                border = BorderStroke(
                    0.85.dp,
                    com.luckydev.deltarun.ui.components.rememberGlassBorderBrush()
                ),
                shadowElevation = if (colors.isDark) 0.dp else 2.dp,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                IconButton(
                    onClick = onNavigateToSettings,
                    modifier = Modifier.testTag("header_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Settings,
                        contentDescription = stringResource(R.string.nav_settings),
                        tint = colors.primaryText,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        val animatedPermTint by animateColorAsState(
            targetValue = permTint,
            animationSpec = tween(if (settings.animationsEnabled) 220 else 0),
            label = "perm_pill_tint"
        )
        val animatedVolTint by animateColorAsState(
            targetValue = volTint,
            animationSpec = tween(if (settings.animationsEnabled) 220 else 0),
            label = "vol_pill_tint"
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = animatedPermTint.copy(alpha = if (colors.isDark) 0.16f else 0.12f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(
                    0.85.dp,
                    androidx.compose.ui.graphics.Brush.linearGradient(
                        colors = listOf(
                            animatedPermTint.copy(alpha = 0.55f),
                            animatedPermTint.copy(alpha = 0.16f)
                        )
                    )
                ),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onOpenBackgroundPermissions)
                    .testTag("home_permission_status_pill")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = if (allReady) Icons.Filled.GppGood else Icons.Filled.SecurityUpdateWarning,
                        contentDescription = permLabel,
                        tint = animatedPermTint,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = permLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = if (allReady && !colors.isDark) colors.primaryText else animatedPermTint,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 10.5.sp,
                            letterSpacing = 0.4.sp
                        ),
                        maxLines = 1
                    )
                }
            }

            Surface(
                color = colors.glassFillSubtle,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(
                    0.85.dp,
                    com.luckydev.deltarun.ui.components.rememberGlassBorderBrush()
                ),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onOpenVolumeMusicPrompt)
                    .testTag("home_volume_status_pill")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = volIcon,
                        contentDescription = volLabel,
                        tint = animatedVolTint,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = volLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = colors.primaryText.copy(alpha = 0.92f),
                            fontWeight = FontWeight.Medium,
                            fontSize = 10.5.sp,
                            letterSpacing = 0.3.sp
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
    val colors = LocalDeltaRunColors.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(34.dp),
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
                color = colors.glassFillElevated,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(
                    0.9.dp,
                    com.luckydev.deltarun.ui.components.rememberGlassBorderBrush(highlighted = true)
                ),
                shadowElevation = if (colors.isDark) 0.dp else 3.dp,
                modifier = Modifier.testTag("volume_feedback_banner")
            ) {
                Text(
                    text = bannerText,
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = colors.primaryText,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.3.sp
                    ),
                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 5.dp)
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
            colors.secondaryText,
            colors.glassFillSubtle
        )
        StopwatchStatus.RUNNING -> Triple(
            stringResource(R.string.status_running),
            colors.success,
            colors.success.copy(alpha = if (colors.isDark) 0.18f else 0.14f)
        )
        StopwatchStatus.PAUSED -> Triple(
            stringResource(R.string.status_paused),
            colors.warning,
            colors.warning.copy(alpha = if (colors.isDark) 0.18f else 0.14f)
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
            shape = CircleShape,
            border = BorderStroke(
                0.8.dp,
                androidx.compose.ui.graphics.Brush.linearGradient(
                    colors = listOf(
                        dotColor.copy(alpha = 0.55f),
                        colors.glassRimBottom
                    )
                )
            ),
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
                        .background(
                            androidx.compose.ui.graphics.Brush.horizontalGradient(
                                colors = listOf(
                                    colors.goldMedal,
                                    colors.warning
                                )
                            )
                        )
                        .padding(horizontal = 11.dp, vertical = 4.dp)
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
