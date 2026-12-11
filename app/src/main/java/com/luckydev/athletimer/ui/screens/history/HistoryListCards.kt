package com.luckydev.athletimer.ui.screens.history

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Notes
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.luckydev.athletimer.R
import com.luckydev.athletimer.domain.model.SprintDistance
import com.luckydev.athletimer.domain.model.StopwatchSession
import com.luckydev.athletimer.ui.components.AthletimerMark
import com.luckydev.athletimer.ui.components.RouteTraceCanvas
import com.luckydev.athletimer.ui.theme.BebasNeueFontFamily
import com.luckydev.athletimer.ui.theme.LocalAthletimerColors
import com.luckydev.athletimer.util.TimeFormatter

@Composable
internal fun HistoryRecordCard(
    session: StopwatchSession,
    sessionNumber: Int,
    isPersonalBest: Boolean,
    showCentiseconds: Boolean,
    onClick: () -> Unit,
    onShareClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalAthletimerColors.current

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = colors.cardBackground,
        border = BorderStroke(
            width = if (isPersonalBest) 1.5.dp else 1.dp,
            color = if (isPersonalBest) colors.accent.copy(alpha = 0.55f) else colors.divider
        )
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            if (isPersonalBest) {
                                colors.accent.copy(alpha = 0.09f)
                            } else {
                                colors.maroonSurface.copy(alpha = if (colors.isDark) 0.14f else 0.03f)
                            },
                            Color.Transparent
                        )
                    )
                )
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (session.distance == SprintDistance.CUSTOM && session.targetMeters > 0) {
                            stringResource(R.string.distance_target_upper_format, session.targetMeters)
                        } else {
                            session.distance.title
                        },
                        style = MaterialTheme.typography.labelLarge.copy(
                            color = colors.secondaryAccent,
                            letterSpacing = 1.2.sp
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stringResource(R.string.session_number_format, sessionNumber),
                        style = MaterialTheme.typography.labelSmall.copy(color = colors.secondaryText)
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    AnimatedVisibility(visible = isPersonalBest, enter = fadeIn()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(colors.accent.copy(alpha = 0.16f))
                                .padding(horizontal = 9.dp, vertical = 3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.EmojiEvents,
                                contentDescription = stringResource(R.string.personal_best_badge),
                                tint = if (colors.isDark) colors.accent else colors.primaryText,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = stringResource(R.string.personal_best_badge),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = if (colors.isDark) colors.accent else colors.primaryText,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }

                    IconButton(
                        onClick = onShareClick,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("history_share_${session.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = if (session.routePoints.size >= 2) {
                                stringResource(R.string.share_highlight_cta)
                            } else {
                                stringResource(R.string.share_run_highlight_cta)
                            },
                            tint = colors.accent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                if (session.distance.isGpsTracked && session.effectiveDistanceCm > 0L) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = TimeFormatter.formatCentimeterDistance(session.effectiveDistanceCm),
                            style = TextStyle(
                                fontFamily = BebasNeueFontFamily,
                                fontSize = 34.sp,
                                letterSpacing = 1.4.sp,
                                fontFeatureSettings = "tnum",
                                color = colors.primaryText
                            )
                        )
                        Text(
                            text = if (session.cadenceSpm > 0) {
                                stringResource(
                                    R.string.history_gps_subline_cadence_format,
                                    TimeFormatter.formatDurationCompact(session.elapsedTimeMs),
                                    TimeFormatter.formatPace(session.avgPaceSecPerKm),
                                    session.cadenceSpm
                                )
                            } else {
                                stringResource(
                                    R.string.history_gps_subline_base_format,
                                    TimeFormatter.formatDurationCompact(session.elapsedTimeMs),
                                    TimeFormatter.formatPace(session.avgPaceSecPerKm)
                                )
                            },
                            style = MaterialTheme.typography.bodyMedium.copy(
                                color = colors.secondaryAccent,
                                fontSize = 12.sp
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(
                                R.string.two_part_dot_format,
                                TimeFormatter.formatDateUpper(session.sessionTimestamp),
                                TimeFormatter.formatTimeOfDay(session.sessionTimestamp)
                            ),
                            style = MaterialTheme.typography.bodyMedium.copy(
                                color = colors.secondaryText,
                                fontSize = 11.sp
                            )
                        )
                    }

                    if (session.routePoints.isNotEmpty()) {
                        Spacer(modifier = Modifier.width(10.dp))
                        Box(
                            modifier = Modifier
                                .size(width = 86.dp, height = 62.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .border(1.dp, colors.divider, RoundedCornerShape(12.dp))
                        ) {
                            RouteTraceCanvas(
                                points = session.routePoints,
                                isActive = false,
                                animationsEnabled = false,
                                compact = true,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                } else {
                    Text(
                        text = TimeFormatter.formatStopwatch(session.elapsedTimeMs, showCentiseconds),
                        style = TextStyle(
                            fontFamily = BebasNeueFontFamily,
                            fontSize = 36.sp,
                            letterSpacing = 1.5.sp,
                            fontFeatureSettings = "tnum",
                            color = colors.primaryText
                        )
                    )

                    Text(
                        text = stringResource(
                            R.string.two_part_dot_format,
                            TimeFormatter.formatDateUpper(session.sessionTimestamp),
                            TimeFormatter.formatTimeOfDay(session.sessionTimestamp)
                        ),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = colors.secondaryText,
                            fontSize = 12.sp
                        )
                    )
                }
            }

            if (!session.notes.isNullOrBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.Notes,
                        contentDescription = null,
                        tint = colors.secondaryText,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = session.notes,
                        style = MaterialTheme.typography.bodyMedium.copy(color = colors.secondaryText),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
internal fun EmptyHistoryState(
    hasAnySessions: Boolean,
    onStartRunning: () -> Unit,
    onShowAll: () -> Unit
) {
    val colors = LocalAthletimerColors.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 18.dp),
        shape = RoundedCornerShape(22.dp),
        color = colors.cardBackground,
        border = BorderStroke(1.dp, colors.divider)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 36.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AthletimerMark(
                accentColor = colors.accent,
                secondaryColor = colors.secondaryAccent,
                sweepDegrees = 210f,
                modifier = Modifier.size(74.dp)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.history_empty_title),
                style = TextStyle(
                    fontFamily = BebasNeueFontFamily,
                    fontSize = 28.sp,
                    letterSpacing = 1.5.sp,
                    color = colors.primaryText
                ),
                textAlign = TextAlign.Center
            )
            Text(
                text = stringResource(R.string.history_empty_subtitle),
                style = MaterialTheme.typography.bodyMedium.copy(color = colors.secondaryText),
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            if (hasAnySessions) {
                OutlinedButton(
                    onClick = onShowAll,
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(stringResource(R.string.filter_all))
                }
            } else {
                Button(
                    onClick = onStartRunning,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accent,
                        contentColor = if (colors.isDark) colors.background else Color.White
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("empty_start_running_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.action_start_running),
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
internal fun LoadingHistoryState() {
    val colors = LocalAthletimerColors.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 14.dp)
            .testTag("history_loading_card"),
        shape = RoundedCornerShape(22.dp),
        color = colors.cardBackground,
        border = BorderStroke(1.dp, colors.divider)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CircularProgressIndicator(
                color = colors.accent,
                strokeWidth = 2.5.dp,
                modifier = Modifier.size(30.dp)
            )
            Text(
                text = stringResource(R.string.history_loading_label),
                style = MaterialTheme.typography.bodyMedium.copy(color = colors.secondaryText)
            )
        }
    }
}
