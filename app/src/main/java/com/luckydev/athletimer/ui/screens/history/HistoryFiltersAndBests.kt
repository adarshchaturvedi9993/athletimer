package com.luckydev.athletimer.ui.screens.history

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DirectionsRun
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.luckydev.athletimer.R
import com.luckydev.athletimer.domain.model.StopwatchSession
import com.luckydev.athletimer.ui.HistoryFilter
import com.luckydev.athletimer.ui.theme.BebasNeueFontFamily
import com.luckydev.athletimer.ui.theme.LocalAthletimerColors
import com.luckydev.athletimer.util.TimeFormatter

@Composable
internal fun HistoryPersonalBestSection(
    best100m: StopwatchSession?,
    best200m: StopwatchSession?,
    best400m: StopwatchSession?,
    longestRunSession: StopwatchSession?,
    totalLongRunMeters: Int,
    showCentiseconds: Boolean,
    onSelectSession: (StopwatchSession) -> Unit
) {
    val colors = LocalAthletimerColors.current
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            PersonalBestCard(
                label = stringResource(R.string.best_100m_label),
                session = best100m,
                showCentiseconds = showCentiseconds,
                onClick = { best100m?.let(onSelectSession) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("history_best_100m")
            )
            PersonalBestCard(
                label = stringResource(R.string.best_200m_label),
                session = best200m,
                showCentiseconds = showCentiseconds,
                onClick = { best200m?.let(onSelectSession) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("history_best_200m")
            )
            PersonalBestCard(
                label = stringResource(R.string.best_400m_label),
                session = best400m,
                showCentiseconds = showCentiseconds,
                onClick = { best400m?.let(onSelectSession) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("history_best_400m")
            )
        }

        if (longestRunSession != null || totalLongRunMeters > 0) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .then(
                        if (longestRunSession != null) {
                            Modifier.clickable { onSelectSession(longestRunSession) }
                        } else {
                            Modifier
                        }
                    )
                    .testTag("history_best_long"),
                shape = RoundedCornerShape(16.dp),
                color = colors.cardBackground,
                border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.45f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DirectionsRun,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(18.dp)
                        )
                        Column {
                            Text(
                                text = stringResource(R.string.best_long_label),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = colors.secondaryAccent,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            Text(
                                text = stringResource(
                                    R.string.history_total_long_format,
                                    TimeFormatter.formatKilometers(totalLongRunMeters)
                                ),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = colors.secondaryText,
                                    fontSize = 10.sp
                                )
                            )
                        }
                    }

                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = if (longestRunSession != null) {
                                TimeFormatter.formatCentimeterDistance(longestRunSession.effectiveDistanceCm)
                            } else {
                                stringResource(R.string.dash_placeholder)
                            },
                            style = TextStyle(
                                fontFamily = BebasNeueFontFamily,
                                fontSize = 24.sp,
                                letterSpacing = 1.sp,
                                fontFeatureSettings = "tnum",
                                color = colors.primaryText
                            )
                        )
                        if (longestRunSession != null && longestRunSession.avgPaceSecPerKm > 0) {
                            Text(
                                text = stringResource(
                                    R.string.pace_per_km_spaced_format,
                                    TimeFormatter.formatPace(longestRunSession.avgPaceSecPerKm)
                                ),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = colors.secondaryText,
                                    fontSize = 10.sp
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun PersonalBestCard(
    label: String,
    session: StopwatchSession?,
    showCentiseconds: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalAthletimerColors.current
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(enabled = session != null, onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = colors.cardBackground,
        border = BorderStroke(
            1.dp,
            if (session != null) colors.accent.copy(alpha = 0.45f) else colors.divider
        )
    ) {
        BoxWithConstraints {
            val isTight = maxWidth < 104.dp
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                if (session != null) {
                                    colors.accent.copy(alpha = 0.09f)
                                } else {
                                    colors.maroonSurface.copy(alpha = if (colors.isDark) 0.12f else 0.03f)
                                },
                                Color.Transparent
                            )
                        )
                    )
                    .padding(horizontal = if (isTight) 7.dp else 10.dp, vertical = 11.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = colors.secondaryAccent,
                        fontWeight = FontWeight.Bold,
                        fontSize = if (isTight) 10.sp else 11.sp
                    ),
                    maxLines = 1
                )
                Text(
                    text = if (session != null) {
                        TimeFormatter.formatStopwatch(session.elapsedTimeMs, showCentiseconds)
                    } else {
                        stringResource(R.string.empty_time_placeholder)
                    },
                    style = TextStyle(
                        fontFamily = BebasNeueFontFamily,
                        fontSize = if (isTight) 19.sp else 24.sp,
                        letterSpacing = 0.7.sp,
                        fontFeatureSettings = "tnum",
                        color = if (session != null) colors.primaryText else colors.secondaryText.copy(alpha = 0.6f)
                    ),
                    maxLines = 1
                )
                Text(
                    text = if (session != null) {
                        TimeFormatter.formatDateUpper(session.sessionTimestamp)
                    } else {
                        stringResource(R.string.dash_placeholder)
                    },
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = colors.secondaryText,
                        fontSize = 9.sp
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
internal fun HistoryFiltersRow(
    activeFilter: HistoryFilter,
    onSelectFilter: (HistoryFilter) -> Unit
) {
    val colors = LocalAthletimerColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        HistoryFilter.entries.forEach { filter ->
            val isSelected = activeFilter == filter
            val bgColor by animateColorAsState(
                targetValue = if (isSelected) colors.accent else colors.cardBackground,
                animationSpec = tween(160),
                label = "filter_bg"
            )
            val textColor = when {
                isSelected && colors.isDark -> colors.background
                isSelected -> Color.White
                else -> colors.secondaryText
            }

            Surface(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onSelectFilter(filter) }
                    .testTag("history_filter_${filter.label.lowercase()}"),
                shape = RoundedCornerShape(12.dp),
                color = bgColor,
                border = BorderStroke(
                    1.dp,
                    if (isSelected) colors.accent else colors.divider
                )
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = filter.label,
                        style = MaterialTheme.typography.labelLarge.copy(
                            color = textColor,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }
        }
    }
}
