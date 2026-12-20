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
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.outlined.Route
import androidx.compose.material.icons.outlined.TrackChanges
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.luckydev.deltarun.R
import com.luckydev.deltarun.domain.model.SprintDistance
import com.luckydev.deltarun.ui.StopwatchUiState
import com.luckydev.deltarun.ui.components.ReferenceAmberSolid
import com.luckydev.deltarun.ui.components.ReferenceBodyMutedDark
import com.luckydev.deltarun.ui.components.ReferenceModalBorderDark
import com.luckydev.deltarun.ui.components.ReferenceModalFillDark
import com.luckydev.deltarun.ui.components.ReferencePrimaryBtnBorderDark
import com.luckydev.deltarun.ui.components.ReferencePrimaryBtnBottomDark
import com.luckydev.deltarun.ui.components.ReferencePrimaryBtnTopDark
import com.luckydev.deltarun.ui.components.ReferenceRoseAccent
import com.luckydev.deltarun.ui.theme.LocalDeltaRunColors
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import com.luckydev.deltarun.util.TimeFormatter

@Composable
internal fun HomeDistanceSelector(
    uiState: StopwatchUiState,
    isLocked: Boolean,
    animationsEnabled: Boolean,
    distanceLockedMsg: String,
    onSelectDistance: (SprintDistance, String) -> Unit,
    onOpenTargetConfig: () -> Unit,
    useSingleRow: Boolean = false,
    onLockedAttempt: (() -> Unit)? = null
) {
    if (useSingleRow) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SprintDistance.sprintDistances.forEach { distance ->
                val isSelected = uiState.selectedDistance == distance
                SprintSegmentPill(
                    distance = distance,
                    isSelected = isSelected,
                    isLocked = isLocked && !isSelected,
                    animationsEnabled = animationsEnabled,
                    showLockIcon = false,
                    onClick = {
                        if (isLocked && !isSelected) onLockedAttempt?.invoke()
                        onSelectDistance(distance, distanceLockedMsg)
                    },
                    modifier = Modifier.testTag("distance_card_${distance.code.lowercase()}")
                )
            }
            CompactModePill(
                label = stringResource(R.string.distance_custom).uppercase(),
                isSelected = uiState.selectedDistance == SprintDistance.CUSTOM,
                animationsEnabled = animationsEnabled,
                onClick = {
                    if (isLocked && uiState.selectedDistance != SprintDistance.CUSTOM) {
                        onLockedAttempt?.invoke()
                        onSelectDistance(uiState.selectedDistance, distanceLockedMsg)
                    } else if (isLocked) {
                        onLockedAttempt?.invoke()
                    } else {
                        onOpenTargetConfig()
                    }
                },
                modifier = Modifier.testTag("distance_card_custom")
            )
            CompactModePill(
                label = stringResource(R.string.distance_long_run).uppercase(),
                isSelected = uiState.selectedDistance == SprintDistance.LONG_RUN,
                animationsEnabled = animationsEnabled,
                onClick = {
                    if (isLocked && uiState.selectedDistance != SprintDistance.LONG_RUN) {
                        onLockedAttempt?.invoke()
                    }
                    onSelectDistance(SprintDistance.LONG_RUN, distanceLockedMsg)
                },
                modifier = Modifier.testTag("distance_card_long")
            )
        }
        return
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 3-column Sprint Distance Pills (100M | 200M | 400M)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SprintDistance.sprintDistances.forEach { distance ->
                val isSelected = uiState.selectedDistance == distance
                SprintSegmentPill(
                    distance = distance,
                    isSelected = isSelected,
                    isLocked = isLocked && !isSelected,
                    animationsEnabled = animationsEnabled,
                    onClick = {
                        if (isLocked && !isSelected) onLockedAttempt?.invoke()
                        onSelectDistance(distance, distanceLockedMsg)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("distance_card_${distance.code.lowercase()}")
                )
            }
        }

        // 2-column Mode Quick Cards (TARGET RUN | LONG RUN)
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
                RunModeQuickCard(
                    title = stringResource(R.string.distance_custom).uppercase(),
                    subtitle = targetSubtitle.uppercase(),
                    icon = if (isLocked && uiState.selectedDistance != SprintDistance.CUSTOM) {
                        Icons.Filled.Lock
                    } else {
                        Icons.Outlined.TrackChanges
                    },
                    iconTint = ReferenceAmberSolid,
                    isSelected = uiState.selectedDistance == SprintDistance.CUSTOM,
                    isCompact = isCompact,
                    animationsEnabled = animationsEnabled,
                    onClick = {
                        if (isLocked) {
                            onLockedAttempt?.invoke()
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

                RunModeQuickCard(
                    title = stringResource(R.string.distance_long_run).uppercase(),
                    subtitle = stringResource(R.string.distance_long_run_desc).uppercase(),
                    icon = if (isLocked && uiState.selectedDistance != SprintDistance.LONG_RUN) {
                        Icons.Filled.Lock
                    } else {
                        Icons.Outlined.Route
                    },
                    iconTint = ReferenceRoseAccent,
                    isSelected = uiState.selectedDistance == SprintDistance.LONG_RUN,
                    isCompact = isCompact,
                    animationsEnabled = animationsEnabled,
                    onClick = {
                        if (isLocked && uiState.selectedDistance != SprintDistance.LONG_RUN) {
                            onLockedAttempt?.invoke()
                        }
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
private fun CompactModePill(
    label: String,
    isSelected: Boolean,
    animationsEnabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalDeltaRunColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && animationsEnabled) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 520f),
        label = "compact_mode_pill_scale"
    )
    val bgBrush = if (isSelected) {
        if (colors.isDark) {
            Brush.verticalGradient(listOf(ReferencePrimaryBtnTopDark, ReferencePrimaryBtnBottomDark))
        } else {
            Brush.verticalGradient(listOf(colors.accent, colors.maroonSurface))
        }
    } else {
        val fill = if (colors.isDark) ReferenceModalFillDark else colors.cardBackground
        Brush.verticalGradient(listOf(fill, fill))
    }
    val borderColor = if (isSelected) {
        if (colors.isDark) ReferencePrimaryBtnBorderDark else colors.accent
    } else {
        if (colors.isDark) ReferenceModalBorderDark else colors.hairline
    }
    val textColor = when {
        isSelected -> Color.White
        colors.isDark -> ReferenceBodyMutedDark
        else -> colors.primaryText
    }
    Surface(
        modifier = modifier
            .scale(scale)
            .minimumInteractiveComponentSize()
            .height(42.dp)
            .clip(CircleShape)
            .background(bgBrush)
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(),
                onClick = onClick
            ),
        shape = CircleShape,
        color = Color.Transparent,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 16.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    color = textColor,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.5.sp,
                    letterSpacing = 0.7.sp
                ),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun SprintSegmentPill(
    distance: SprintDistance,
    isSelected: Boolean,
    isLocked: Boolean,
    animationsEnabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showLockIcon: Boolean = true
) {
    val colors = LocalDeltaRunColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && animationsEnabled) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 520f),
        label = "sprint_pill_scale"
    )
    val textColor by animateColorAsState(
        targetValue = when {
            isSelected -> Color.White
            isLocked && showLockIcon -> if (colors.isDark) ReferenceBodyMutedDark.copy(alpha = 0.45f) else colors.secondaryText.copy(alpha = 0.5f)
            colors.isDark -> ReferenceBodyMutedDark
            else -> colors.primaryText
        },
        animationSpec = tween(if (animationsEnabled) 180 else 0),
        label = "sprint_pill_text"
    )

    val backgroundBrush = if (isSelected) {
        if (colors.isDark) {
            Brush.verticalGradient(listOf(ReferencePrimaryBtnTopDark, ReferencePrimaryBtnBottomDark))
        } else {
            Brush.verticalGradient(listOf(colors.accent, colors.maroonSurface))
        }
    } else {
        val fill = if (colors.isDark) ReferenceModalFillDark else colors.cardBackground
        Brush.verticalGradient(listOf(fill, fill))
    }

    val borderColor = if (isSelected) {
        if (colors.isDark) ReferencePrimaryBtnBorderDark else colors.accent
    } else {
        if (colors.isDark) ReferenceModalBorderDark else colors.hairline
    }

    Surface(
        modifier = modifier
            .scale(scale)
            .minimumInteractiveComponentSize()
            .height(if (showLockIcon) 48.dp else 42.dp)
            .clip(CircleShape)
            .background(backgroundBrush)
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(),
                onClick = onClick
            ),
        shape = CircleShape,
        color = Color.Transparent,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = if (showLockIcon) 12.dp else 16.dp)
        ) {
            Text(
                text = distance.code.uppercase(),
                style = MaterialTheme.typography.labelLarge.copy(
                    color = textColor,
                    fontWeight = FontWeight.Bold,
                    fontSize = if (showLockIcon) 13.sp else 12.5.sp,
                    letterSpacing = 0.8.sp
                ),
                maxLines = 1
            )
            if (showLockIcon && isLocked && !isSelected) {
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = stringResource(R.string.home_locked_while_running),
                    tint = textColor,
                    modifier = Modifier
                        .padding(start = 4.dp)
                        .size(11.dp)
                )
            }
        }
    }
}

@Composable
private fun RunModeQuickCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconTint: Color,
    isSelected: Boolean,
    isCompact: Boolean,
    animationsEnabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalDeltaRunColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && animationsEnabled) 0.97f else 1f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 520f),
        label = "mode_card_scale"
    )
    val bgColor = if (colors.isDark) ReferenceModalFillDark else colors.cardBackground
    val borderColor = if (isSelected) {
        iconTint.copy(alpha = 0.9f)
    } else {
        if (colors.isDark) ReferenceModalBorderDark else colors.hairline
    }
    val titleColor = if (colors.isDark) Color(0xFFF6ECE8) else colors.primaryText
    val subColor = if (colors.isDark) ReferenceBodyMutedDark else colors.secondaryText

    Surface(
        modifier = modifier
            .scale(scale)
            .defaultMinSize(minHeight = 58.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(),
                onClick = onClick
            ),
        shape = RoundedCornerShape(18.dp),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (isCompact) 12.dp else 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge.copy(
                        color = titleColor,
                        fontWeight = FontWeight.Bold,
                        fontSize = if (isCompact) 12.sp else 13.sp,
                        letterSpacing = 0.5.sp
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = subColor,
                        fontSize = 10.sp,
                        letterSpacing = 0.4.sp
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = iconTint,
                modifier = Modifier
                    .padding(start = 8.dp)
                    .size(18.dp)
            )
        }
    }
}
