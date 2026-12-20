package com.luckydev.deltarun.ui.screens.history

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
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.luckydev.deltarun.R
import com.luckydev.deltarun.domain.model.StopwatchSession
import com.luckydev.deltarun.ui.HistoryFilter
import com.luckydev.deltarun.ui.theme.SoraFontFamily
import com.luckydev.deltarun.ui.theme.LocalDeltaRunColors
import com.luckydev.deltarun.util.TimeFormatter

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
    val colors = LocalDeltaRunColors.current
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            PersonalBestCard(
                label = stringResource(R.string.best_100m_label),
                session = best100m,
                showCentiseconds = showCentiseconds,
                isHighlightedAmber = best100m != null,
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
                    .clip(RoundedCornerShape(20.dp))
                    .then(
                        if (longestRunSession != null) {
                            Modifier.clickable { onSelectSession(longestRunSession) }
                        } else {
                            Modifier
                        }
                    )
                    .testTag("history_best_long"),
                shape = RoundedCornerShape(20.dp),
                color = colors.glassFill,
                shadowElevation = if (colors.isDark) 0.dp else 3.dp,
                border = BorderStroke(
                    width = if (longestRunSession != null) 1.1.dp else 0.85.dp,
                    brush = com.luckydev.deltarun.ui.components.rememberGlassBorderBrush(
                        highlighted = longestRunSession != null
                    )
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.surfaceSubtle),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.DirectionsRun,
                                contentDescription = null,
                                tint = colors.accent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = stringResource(R.string.best_long_label),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = colors.secondaryAccent,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 0.8.sp
                                )
                            )
                            Text(
                                text = stringResource(
                                    R.string.history_total_long_format,
                                    TimeFormatter.formatKilometers(totalLongRunMeters)
                                ),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = colors.secondaryText,
                                    fontSize = 11.sp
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
                                fontFamily = SoraFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 19.sp,
                                letterSpacing = (-0.3).sp,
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
                                style = TextStyle(
                                    fontFamily = SoraFontFamily,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 10.sp,
                                    fontFeatureSettings = "tnum",
                                    color = colors.secondaryText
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
    modifier: Modifier = Modifier,
    isHighlightedAmber: Boolean = false
) {
    val colors = LocalDeltaRunColors.current
    val cardBg = if (colors.isDark) com.luckydev.deltarun.ui.components.ReferenceModalFillDark else colors.cardBackground
    val borderColor = when {
        isHighlightedAmber && session != null -> com.luckydev.deltarun.ui.components.ReferenceAmber
        colors.isDark -> com.luckydev.deltarun.ui.components.ReferenceModalBorderDark
        else -> colors.hairline
    }
    val titleColor = if (colors.isDark) androidx.compose.ui.graphics.Color(0xFFF6ECE8) else colors.primaryText
    val mutedColor = if (colors.isDark) com.luckydev.deltarun.ui.components.ReferenceBodyMutedDark else colors.secondaryText

    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(enabled = session != null, onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = cardBg,
        border = BorderStroke(1.dp, borderColor)
    ) {
        BoxWithConstraints {
            val isTight = maxWidth < 104.dp
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = if (isTight) 9.dp else 12.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (isHighlightedAmber && session != null) {
                    Surface(
                        color = com.luckydev.deltarun.ui.components.ReferenceAmberSolid,
                        shape = androidx.compose.foundation.shape.CircleShape
                    ) {
                        Text(
                            text = label.uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = com.luckydev.deltarun.ui.components.ReferenceAmberInk,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp,
                                fontSize = if (isTight) 8.5.sp else 9.5.sp
                            ),
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                } else {
                    Text(
                        text = label.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = mutedColor,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.6.sp,
                            fontSize = if (isTight) 9.sp else 10.sp
                        ),
                        maxLines = 1
                    )
                }
                Text(
                    text = if (session != null) {
                        TimeFormatter.formatStopwatch(session.elapsedTimeMs, showCentiseconds)
                    } else {
                        stringResource(R.string.empty_time_placeholder)
                    },
                    style = TextStyle(
                        fontFamily = SoraFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = if (isTight) 15.sp else 17.sp,
                        letterSpacing = (-0.4).sp,
                        fontFeatureSettings = "tnum",
                        color = if (session != null) titleColor else mutedColor.copy(alpha = 0.5f)
                    ),
                    maxLines = 1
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
    val colors = LocalDeltaRunColors.current
    val unselectedBg = if (colors.isDark) com.luckydev.deltarun.ui.components.ReferenceModalFillDark else colors.surfaceSubtle
    val unselectedBorder = if (colors.isDark) com.luckydev.deltarun.ui.components.ReferenceModalBorderDark else colors.hairline
    val selectedBg = if (colors.isDark) com.luckydev.deltarun.ui.components.ReferencePrimaryBtnTopDark else colors.accent

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        HistoryFilter.entries.forEach { filter ->
            val isSelected = activeFilter == filter
            val bgColor by animateColorAsState(
                targetValue = if (isSelected) selectedBg else unselectedBg,
                animationSpec = tween(160),
                label = "filter_bg"
            )
            val textColor = if (isSelected) {
                androidx.compose.ui.graphics.Color.White
            } else if (colors.isDark) {
                com.luckydev.deltarun.ui.components.ReferenceBodyMutedDark
            } else {
                colors.secondaryText
            }
            val borderColor = if (isSelected) {
                if (colors.isDark) com.luckydev.deltarun.ui.components.ReferencePrimaryBtnBorderDark else colors.accent
            } else {
                unselectedBorder
            }

            Surface(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(androidx.compose.foundation.shape.CircleShape)
                    .clickable { onSelectFilter(filter) }
                    .testTag("history_filter_${filter.label.lowercase()}"),
                shape = androidx.compose.foundation.shape.CircleShape,
                color = bgColor,
                border = BorderStroke(1.dp, borderColor)
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = filter.label.uppercase(),
                        style = MaterialTheme.typography.labelLarge.copy(
                            color = textColor,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.7.sp,
                            fontSize = 12.sp
                        )
                    )
                }
            }
        }
    }
}
