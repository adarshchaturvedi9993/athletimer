package com.luckydev.deltarun.ui.screens.history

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Notes
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Flag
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.luckydev.deltarun.R
import com.luckydev.deltarun.domain.model.SprintDistance
import com.luckydev.deltarun.domain.model.StopwatchSession
import com.luckydev.deltarun.ui.components.DeltaRunMark
import com.luckydev.deltarun.ui.components.RouteTraceCanvas
import com.luckydev.deltarun.ui.theme.SoraFontFamily
import com.luckydev.deltarun.ui.theme.LocalDeltaRunColors
import com.luckydev.deltarun.util.TimeFormatter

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
    val colors = LocalDeltaRunColors.current
    val isTargetMode = session.distance == SprintDistance.CUSTOM
    val cardBg = if (colors.isDark) com.luckydev.deltarun.ui.components.ReferenceModalFillDark else colors.cardBackground
    val cardBorder = when {
        isPersonalBest -> com.luckydev.deltarun.ui.components.ReferenceAmber.copy(alpha = 0.9f)
        colors.isDark -> com.luckydev.deltarun.ui.components.ReferenceModalBorderDark
        else -> colors.hairline
    }
    val titleColor = if (colors.isDark) androidx.compose.ui.graphics.Color(0xFFF6ECE8) else colors.primaryText
    val mutedColor = if (colors.isDark) com.luckydev.deltarun.ui.components.ReferenceBodyMutedDark else colors.secondaryText
    val pillBg = when {
        isTargetMode -> com.luckydev.deltarun.ui.components.ReferenceAmberSolid
        colors.isDark -> com.luckydev.deltarun.ui.components.ReferenceBadgeBgDark
        else -> colors.surfaceSubtle
    }
    val pillInk = if (isTargetMode) com.luckydev.deltarun.ui.components.ReferenceAmberInk else mutedColor

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(22.dp),
        color = cardBg,
        border = BorderStroke(1.dp, cardBorder)
    ) {
        Column(
            modifier = Modifier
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
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        color = pillBg,
                        shape = CircleShape
                    ) {
                        Text(
                            text = when {
                                isTargetMode -> "TARGET"
                                session.distance == SprintDistance.LONG_RUN -> "LONG RUN"
                                else -> session.distance.code.uppercase()
                            },
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = pillInk,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.6.sp,
                                fontSize = 10.sp
                            ),
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                        )
                    }
                    Text(
                        text = session.notes?.takeIf { session.distance == SprintDistance.LONG_RUN && it.isNotBlank() }
                            ?.lineSequence()?.firstOrNull()?.trim()?.uppercase()
                            ?: stringResource(R.string.session_number_format, sessionNumber).uppercase(),
                        style = MaterialTheme.typography.labelLarge.copy(
                            color = titleColor,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp,
                            fontSize = 13.sp
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val targetAchieved = isTargetRunAchieved(session)
                    if (targetAchieved) {
                        Surface(
                            color = com.luckydev.deltarun.ui.components.ReferenceEmeraldBright,
                            shape = CircleShape
                        ) {
                            Text(
                                text = stringResource(R.string.history_pb_on_target),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = com.luckydev.deltarun.ui.components.ReferenceEmeraldInk,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 9.5.sp,
                                    letterSpacing = 0.4.sp
                                ),
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                            )
                        }
                    }

                    AnimatedVisibility(visible = isPersonalBest, enter = fadeIn()) {
                        Surface(
                            color = com.luckydev.deltarun.ui.components.ReferenceAmberSolid,
                            shape = CircleShape
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.EmojiEvents,
                                    contentDescription = stringResource(R.string.personal_best_badge),
                                    tint = com.luckydev.deltarun.ui.components.ReferenceAmberInk,
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = stringResource(R.string.personal_best_badge).uppercase(),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = com.luckydev.deltarun.ui.components.ReferenceAmberInk,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 9.5.sp,
                                        letterSpacing = 0.4.sp
                                    )
                                )
                            }
                        }
                    }

                    if (!isPersonalBest && !targetAchieved) {
                        Text(
                            text = TimeFormatter.formatDateUpper(session.sessionTimestamp),
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = mutedColor,
                                fontSize = 10.sp,
                                letterSpacing = 0.4.sp
                            )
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
                                fontFamily = SoraFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 25.sp,
                                letterSpacing = (-0.5).sp,
                                fontFeatureSettings = "tnum",
                                color = titleColor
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
                                color = mutedColor,
                                fontSize = 12.sp
                            ),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(
                                R.string.two_part_dot_format,
                                TimeFormatter.formatDateUpper(session.sessionTimestamp),
                                TimeFormatter.formatTimeOfDay(session.sessionTimestamp)
                            ),
                            style = MaterialTheme.typography.bodyMedium.copy(
                                color = mutedColor.copy(alpha = 0.85f),
                                fontSize = 11.sp
                            )
                        )
                    }

                    if (session.routePoints.isNotEmpty()) {
                        Spacer(modifier = Modifier.width(10.dp))
                        Box(
                            modifier = Modifier
                                .size(width = 86.dp, height = 62.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (colors.isDark) com.luckydev.deltarun.ui.components.ReferenceInsetFillDark
                                    else colors.surfaceSubtle
                                )
                                .border(0.75.dp, cardBorder.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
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
                            fontFamily = SoraFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 27.sp,
                            letterSpacing = (-0.5).sp,
                            fontFeatureSettings = "tnum",
                            color = titleColor
                        )
                    )

                    Text(
                        text = if (isPersonalBest || isTargetRunAchieved(session)) {
                            stringResource(
                                R.string.two_part_dot_format,
                                TimeFormatter.formatDateUpper(session.sessionTimestamp),
                                TimeFormatter.formatTimeOfDay(session.sessionTimestamp)
                            )
                        } else {
                            TimeFormatter.formatTimeOfDay(session.sessionTimestamp)
                        },
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = mutedColor,
                            fontSize = 11.5.sp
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
                        tint = mutedColor,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = session.notes,
                        style = MaterialTheme.typography.bodyMedium.copy(color = mutedColor),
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
    val colors = LocalDeltaRunColors.current
    com.luckydev.deltarun.ui.components.GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 18.dp),
        shape = RoundedCornerShape(22.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 36.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            DeltaRunMark(
                accentColor = colors.accent,
                secondaryColor = colors.secondaryAccent,
                sweepDegrees = 210f,
                modifier = Modifier.size(72.dp)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(
                    if (hasAnySessions) R.string.history_filtered_empty_title else R.string.history_empty_title
                ),
                style = MaterialTheme.typography.headlineMedium.copy(
                    color = colors.primaryText
                ),
                textAlign = TextAlign.Center
            )
            Text(
                text = stringResource(
                    if (hasAnySessions) R.string.history_filtered_empty_subtitle else R.string.history_empty_subtitle
                ),
                style = MaterialTheme.typography.bodyMedium.copy(color = colors.secondaryText),
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            if (hasAnySessions) {
                OutlinedButton(
                    onClick = onShowAll,
                    border = BorderStroke(0.5.dp, colors.hairline),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(stringResource(R.string.filter_all))
                }
            } else {
                Button(
                    onClick = onStartRunning,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accent,
                        contentColor = colors.onAccent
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
    val colors = LocalDeltaRunColors.current
    com.luckydev.deltarun.ui.components.GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 14.dp)
            .testTag("history_loading_card"),
        shape = RoundedCornerShape(22.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CircularProgressIndicator(
                    color = colors.accent,
                    strokeWidth = 2.5.dp,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = stringResource(R.string.history_loading_label),
                    style = MaterialTheme.typography.bodyMedium.copy(color = colors.secondaryText)
                )
            }
            repeat(2) {
                Surface(
                    color = colors.surfaceSubtle,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.35f)
                                .height(10.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .background(colors.divider.copy(alpha = 0.6f))
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.65f)
                                .height(18.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(colors.divider.copy(alpha = 0.45f))
                        )
                    }
                }
            }
        }
    }
}

internal fun isTargetRunAchieved(session: StopwatchSession): Boolean {
    if (session.distance != SprintDistance.CUSTOM) return false
    val distGoal = session.targetMeters
    val timeGoalSec = session.targetTimeSeconds
    val distOk = if (distGoal > 0) {
        if (session.distanceMeters > 0) session.distanceMeters >= distGoal else timeGoalSec > 0
    } else {
        true
    }
    val timeOk = if (timeGoalSec > 0) {
        if (distGoal > 0) session.elapsedTimeMs <= timeGoalSec * 1000L
        else session.elapsedTimeMs >= timeGoalSec * 1000L
    } else {
        true
    }
    return (distGoal > 0 || timeGoalSec > 0) && distOk && timeOk
}
