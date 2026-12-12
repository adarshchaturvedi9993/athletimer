package com.luckydev.athletimer.ui.screens.home

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Lock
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.luckydev.athletimer.R
import com.luckydev.athletimer.domain.model.SprintDistance
import com.luckydev.athletimer.ui.StopwatchUiState
import com.luckydev.athletimer.ui.theme.BebasNeueFontFamily
import com.luckydev.athletimer.ui.theme.LocalAthletimerColors
import com.luckydev.athletimer.util.TimeFormatter

@Composable
internal fun HomeDistanceSelector(
    uiState: StopwatchUiState,
    isLocked: Boolean,
    animationsEnabled: Boolean,
    distanceLockedMsg: String,
    onSelectDistance: (SprintDistance, String) -> Unit,
    onOpenTargetConfig: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        SprintDistance.sprintDistances.forEach { distance ->
            val isSelected = uiState.selectedDistance == distance
            DistanceCard(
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

    Spacer(modifier = Modifier.height(12.dp))

    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val pillWidth = (maxWidth - 10.dp) / 2f
        val isCompactPill = pillWidth < 164.dp
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            TargetRunPillCard(
                targetMeters = uiState.customTargetMeters,
                targetTimeSeconds = uiState.customTargetTimeSeconds,
                isSelected = uiState.selectedDistance == SprintDistance.CUSTOM,
                isLocked = isLocked && uiState.selectedDistance != SprintDistance.CUSTOM,
                isCompact = isCompactPill,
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

            LongRunPillCard(
                isSelected = uiState.selectedDistance == SprintDistance.LONG_RUN,
                isLocked = isLocked && uiState.selectedDistance != SprintDistance.LONG_RUN,
                isCompact = isCompactPill,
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

@Composable
private fun DistanceCard(
    distance: SprintDistance,
    isSelected: Boolean,
    isLocked: Boolean,
    animationsEnabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalAthletimerColors.current
    val scale by animateFloatAsState(
        targetValue = if (isSelected && animationsEnabled) 1.02f else 1f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 420f),
        label = "distance_scale"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isSelected) colors.accent else colors.divider,
        animationSpec = tween(180),
        label = "distance_border"
    )
    val bgColor by animateColorAsState(
        targetValue = if (isSelected) colors.accent.copy(alpha = 0.12f) else colors.cardBackground,
        animationSpec = tween(180),
        label = "distance_bg"
    )

    Surface(
        modifier = modifier
            .scale(scale)
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = bgColor,
        border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, borderColor)
    ) {
        BoxWithConstraints {
            val isTight = maxWidth < 104.dp
            val codeSize = if (isTight) 22.sp else 26.sp
            val padH = if (isTight) 9.dp else 12.dp
            Column(
                modifier = Modifier
                    .background(
                        Brush.verticalGradient(
                            colors = if (isSelected) {
                                listOf(colors.accent.copy(alpha = 0.16f), Color.Transparent)
                            } else {
                                listOf(colors.maroonSurface.copy(alpha = if (colors.isDark) 0.14f else 0.04f), Color.Transparent)
                            }
                        )
                    )
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .background(
                            if (isSelected) colors.accent else colors.divider.copy(alpha = 0.4f)
                        )
                )
                Column(
                    modifier = Modifier
                        .padding(horizontal = padH, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = distance.code,
                        style = TextStyle(
                            fontFamily = BebasNeueFontFamily,
                            fontSize = codeSize,
                            letterSpacing = 0.9.sp,
                            color = if (isSelected) {
                                if (colors.isDark) colors.accent else colors.primaryText
                            } else {
                                colors.primaryText.copy(alpha = if (isLocked) 0.55f else 1f)
                            }
                        ),
                        maxLines = 1
                    )
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = stringResource(R.string.home_selected_distance_format, distance.code),
                            tint = colors.accent,
                            modifier = Modifier.size(if (isTight) 14.dp else 16.dp)
                        )
                    } else if (isLocked) {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = stringResource(R.string.home_locked_while_running),
                            tint = colors.secondaryText.copy(alpha = 0.6f),
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }

                Text(
                    text = distance.description,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = colors.secondaryText,
                        fontSize = if (isTight) 10.sp else 11.sp,
                        letterSpacing = 0.2.sp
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
private fun TargetRunPillCard(
    targetMeters: Int,
    targetTimeSeconds: Int,
    isSelected: Boolean,
    isLocked: Boolean,
    isCompact: Boolean,
    animationsEnabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalAthletimerColors.current
    val scale by animateFloatAsState(
        targetValue = if (isSelected && animationsEnabled) 1.015f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
        label = "target_pill_scale"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isSelected) colors.accent else colors.divider,
        animationSpec = tween(180),
        label = "target_pill_border"
    )
    val bgColor by animateColorAsState(
        targetValue = if (isSelected) colors.accent.copy(alpha = 0.14f) else colors.cardBackground,
        animationSpec = tween(180),
        label = "target_pill_bg"
    )
    val subtitleText = if (targetTimeSeconds > 0) {
        stringResource(
            R.string.home_target_pill_time_format,
            targetMeters,
            TimeFormatter.formatDurationCompact(targetTimeSeconds * 1000L)
        )
    } else {
        stringResource(R.string.home_target_meters_goal_format, targetMeters)
    }

    Surface(
        modifier = modifier
            .scale(scale)
            .defaultMinSize(minHeight = 64.dp)
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(50),
        color = bgColor,
        border = BorderStroke(if (isSelected) 2.dp else 1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (isCompact) 10.dp else 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (isCompact) 8.dp else 10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(if (isCompact) 32.dp else 36.dp)
                    .clip(CircleShape)
                    .background(if (isSelected) colors.accent else colors.secondaryBackground),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isLocked) Icons.Filled.Lock else Icons.Filled.Flag,
                    contentDescription = stringResource(R.string.distance_custom),
                    tint = if (isSelected) {
                        if (colors.isDark) colors.background else Color.White
                    } else {
                        colors.accent
                    },
                    modifier = Modifier.size(if (isCompact) 16.dp else 18.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    text = stringResource(R.string.distance_custom),
                    style = TextStyle(
                        fontFamily = BebasNeueFontFamily,
                        fontSize = if (isCompact) 17.sp else 20.sp,
                        letterSpacing = 0.9.sp,
                        color = if (isSelected && colors.isDark) colors.accent else colors.primaryText
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitleText,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = colors.secondaryText,
                        fontSize = if (isCompact) 10.sp else 11.sp
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun LongRunPillCard(
    isSelected: Boolean,
    isLocked: Boolean,
    isCompact: Boolean,
    animationsEnabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalAthletimerColors.current
    val scale by animateFloatAsState(
        targetValue = if (isSelected && animationsEnabled) 1.015f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
        label = "long_pill_scale"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isSelected) colors.accent else colors.divider,
        animationSpec = tween(180),
        label = "long_pill_border"
    )
    val bgColor by animateColorAsState(
        targetValue = if (isSelected) colors.accent.copy(alpha = 0.12f) else colors.cardBackground,
        animationSpec = tween(180),
        label = "long_pill_bg"
    )

    Surface(
        modifier = modifier
            .scale(scale)
            .defaultMinSize(minHeight = 64.dp)
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(50),
        color = bgColor,
        border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (isCompact) 10.dp else 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (isCompact) 8.dp else 10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(if (isCompact) 32.dp else 36.dp)
                    .clip(CircleShape)
                    .background(if (isSelected) colors.accent else colors.secondaryBackground),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isLocked) Icons.Filled.Lock else Icons.Filled.DirectionsRun,
                    contentDescription = stringResource(R.string.distance_long_run),
                    tint = if (isSelected) {
                        if (colors.isDark) colors.background else Color.White
                    } else {
                        colors.accent
                    },
                    modifier = Modifier.size(if (isCompact) 16.dp else 18.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    text = stringResource(R.string.distance_long_run),
                    style = TextStyle(
                        fontFamily = BebasNeueFontFamily,
                        fontSize = if (isCompact) 17.sp else 20.sp,
                        letterSpacing = 0.9.sp,
                        color = if (isSelected && colors.isDark) colors.accent else colors.primaryText
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = stringResource(R.string.distance_long_run_desc),
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = colors.secondaryText,
                        fontSize = if (isCompact) 10.sp else 11.sp
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
