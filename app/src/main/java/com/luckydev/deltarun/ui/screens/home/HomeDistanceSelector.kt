package com.luckydev.deltarun.ui.screens.home

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.luckydev.deltarun.R
import com.luckydev.deltarun.domain.model.SprintDistance
import com.luckydev.deltarun.ui.StopwatchUiState
import com.luckydev.deltarun.ui.theme.JetBrainsMonoFontFamily
import com.luckydev.deltarun.ui.theme.LocalDeltaRunColors
import com.luckydev.deltarun.ui.theme.PlusJakartaFontFamily
import com.luckydev.deltarun.util.TimeFormatter

@Composable
internal fun HomeDistanceSelector(
    uiState: StopwatchUiState,
    isLocked: Boolean,
    animationsEnabled: Boolean,
    distanceLockedMsg: String,
    onSelectDistance: (SprintDistance, String) -> Unit,
    onOpenTargetConfig: () -> Unit
) {
    val colors = LocalDeltaRunColors.current

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Unified Track Sprint Segmented Deck (100m | 200m | 400m)
        com.luckydev.deltarun.ui.components.GlassCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            elevated = false
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(5.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                SprintDistance.sprintDistances.forEach { distance ->
                    val isSelected = uiState.selectedDistance == distance
                    SprintSegmentTab(
                        distance = distance,
                        isSelected = isSelected,
                        isLocked = isLocked && !isSelected,
                        animationsEnabled = animationsEnabled,
                        onClick = { onSelectDistance(distance, distanceLockedMsg) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("distance_card_${distance.code.lowercase()}")
                    )
                }
            }
        }

        // Secondary Mode Deck (Target Run | Long Run)
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val pillWidth = (maxWidth - 10.dp) / 2f
            val isCompact = pillWidth < 164.dp
            val targetSubtitle = when {
                uiState.customTargetMeters > 0 && uiState.customTargetTimeSeconds > 0 -> stringResource(
                    R.string.home_target_pill_time_format,
                    uiState.customTargetMeters,
                    TimeFormatter.formatDurationCompact(uiState.customTargetTimeSeconds * 1000L)
                )
                uiState.customTargetMeters > 0 -> stringResource(
                    R.string.home_target_meters_goal_format,
                    uiState.customTargetMeters
                )
                uiState.customTargetTimeSeconds > 0 -> stringResource(
                    R.string.home_target_time_goal_format,
                    TimeFormatter.formatDurationCompact(uiState.customTargetTimeSeconds * 1000L)
                )
                else -> stringResource(R.string.custom_run_screen_title)
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                RunModeCard(
                    title = stringResource(R.string.distance_custom),
                    subtitle = targetSubtitle,
                    icon = if (isLocked && uiState.selectedDistance != SprintDistance.CUSTOM) {
                        Icons.Filled.Lock
                    } else {
                        Icons.Filled.Flag
                    },
                    trailingActionIcon = if (uiState.selectedDistance == SprintDistance.CUSTOM && !isLocked) {
                        Icons.Filled.Tune
                    } else {
                        null
                    },
                    isSelected = uiState.selectedDistance == SprintDistance.CUSTOM,
                    isLocked = isLocked && uiState.selectedDistance != SprintDistance.CUSTOM,
                    isCompact = isCompact,
                    animationsEnabled = animationsEnabled,
                    onClick = {
                        if (isLocked) {
                            onSelectDistance(uiState.selectedDistance, distanceLockedMsg)
                        } else {
                            onOpenTargetConfig()
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .testTag("distance_card_custom")
                )

                RunModeCard(
                    title = stringResource(R.string.distance_long_run),
                    subtitle = stringResource(R.string.distance_long_run_desc),
                    icon = if (isLocked && uiState.selectedDistance != SprintDistance.LONG_RUN) {
                        Icons.Filled.Lock
                    } else {
                        Icons.AutoMirrored.Filled.DirectionsRun
                    },
                    trailingActionIcon = null,
                    isSelected = uiState.selectedDistance == SprintDistance.LONG_RUN,
                    isLocked = isLocked && uiState.selectedDistance != SprintDistance.LONG_RUN,
                    isCompact = isCompact,
                    animationsEnabled = animationsEnabled,
                    onClick = {
                        onSelectDistance(SprintDistance.LONG_RUN, distanceLockedMsg)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .testTag("distance_card_long")
                )
            }
        }
    }
}

@Composable
private fun SprintSegmentTab(
    distance: SprintDistance,
    isSelected: Boolean,
    isLocked: Boolean,
    animationsEnabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalDeltaRunColors.current
    val containerColor by animateColorAsState(
        targetValue = if (isSelected) colors.accent else Color.Transparent,
        animationSpec = tween(if (animationsEnabled) 180 else 0),
        label = "sprint_segment_bg"
    )
    val titleColor by animateColorAsState(
        targetValue = when {
            isSelected -> colors.onAccent
            isLocked -> colors.primaryText.copy(alpha = 0.45f)
            else -> colors.primaryText
        },
        animationSpec = tween(if (animationsEnabled) 180 else 0),
        label = "sprint_segment_title"
    )
    val subColor by animateColorAsState(
        targetValue = when {
            isSelected -> colors.onAccent.copy(alpha = 0.78f)
            else -> colors.secondaryText
        },
        animationSpec = tween(if (animationsEnabled) 180 else 0),
        label = "sprint_segment_sub"
    )

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && animationsEnabled) 0.97f else 1f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 520f),
        label = "sprint_segment_scale"
    )

    Surface(
        modifier = modifier
            .scale(scale)
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(12.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(),
                onClick = onClick
            ),
        shape = RoundedCornerShape(12.dp),
        color = containerColor
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 9.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = distance.code,
                    style = TextStyle(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        letterSpacing = 0.3.sp,
                        fontFeatureSettings = "tnum",
                        color = titleColor
                    ),
                    maxLines = 1
                )
                if (isLocked && !isSelected) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = stringResource(R.string.home_locked_while_running),
                        tint = colors.secondaryText.copy(alpha = 0.6f),
                        modifier = Modifier.size(11.dp)
                    )
                }
            }
            Text(
                text = distance.description,
                style = MaterialTheme.typography.labelSmall.copy(
                    color = subColor,
                    fontSize = 10.sp,
                    letterSpacing = 0.1.sp
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun RunModeCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    trailingActionIcon: ImageVector?,
    isSelected: Boolean,
    isLocked: Boolean,
    isCompact: Boolean,
    animationsEnabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalDeltaRunColors.current
    val bgColor by animateColorAsState(
        targetValue = if (isSelected) {
            colors.accent.copy(alpha = if (colors.isDark) 0.20f else 0.14f)
        } else {
            colors.glassFill
        },
        animationSpec = tween(if (animationsEnabled) 180 else 0),
        label = "mode_card_bg"
    )
    val iconContainerColor by animateColorAsState(
        targetValue = if (isSelected) colors.accent else colors.glassFillSubtle,
        animationSpec = tween(if (animationsEnabled) 180 else 0),
        label = "mode_card_icon_bg"
    )
    val iconTint by animateColorAsState(
        targetValue = when {
            isSelected -> colors.onAccent
            isLocked -> colors.secondaryText.copy(alpha = 0.55f)
            else -> colors.accent
        },
        animationSpec = tween(if (animationsEnabled) 180 else 0),
        label = "mode_card_icon_tint"
    )

    val modeInteractionSource = remember { MutableInteractionSource() }
    val modePressed by modeInteractionSource.collectIsPressedAsState()
    val modeScale by animateFloatAsState(
        targetValue = if (modePressed && animationsEnabled) 0.97f else 1f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 520f),
        label = "mode_card_scale"
    )

    Surface(
        modifier = modifier
            .scale(modeScale)
            .defaultMinSize(minHeight = 62.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(
                interactionSource = modeInteractionSource,
                indication = androidx.compose.material3.ripple(),
                onClick = onClick
            ),
        shape = RoundedCornerShape(18.dp),
        color = bgColor,
        shadowElevation = if (colors.isDark) 0.dp else if (isSelected) 4.dp else 2.dp,
        border = BorderStroke(
            width = if (isSelected) 1.25.dp else 0.85.dp,
            brush = com.luckydev.deltarun.ui.components.rememberGlassBorderBrush(highlighted = isSelected)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (isCompact) 10.dp else 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (isCompact) 8.dp else 10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(if (isCompact) 32.dp else 34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(iconContainerColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = iconTint,
                    modifier = Modifier.size(17.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = title,
                        style = TextStyle(
                            fontFamily = PlusJakartaFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = if (isCompact) 13.sp else 14.sp,
                            letterSpacing = (-0.1).sp,
                            color = when {
                                isSelected && colors.isDark -> colors.accent
                                isLocked -> colors.primaryText.copy(alpha = 0.55f)
                                else -> colors.primaryText
                            }
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (trailingActionIcon != null) {
                        Icon(
                            imageVector = trailingActionIcon,
                            contentDescription = null,
                            tint = colors.accent.copy(alpha = 0.8f),
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
                Text(
                    text = subtitle,
                    style = TextStyle(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = if (isCompact) 10.sp else 11.sp,
                        fontFeatureSettings = "tnum",
                        color = colors.secondaryText
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
