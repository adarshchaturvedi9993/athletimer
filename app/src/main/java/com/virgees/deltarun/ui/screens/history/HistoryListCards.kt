package com.virgees.deltarun.ui.screens.history

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import com.virgees.deltarun.R
import com.virgees.deltarun.domain.model.SessionLogMetadata
import com.virgees.deltarun.domain.model.SprintDistance
import com.virgees.deltarun.domain.model.StopwatchSession
import com.virgees.deltarun.ui.components.DeltaRunMark
import com.virgees.deltarun.ui.components.ReferenceInsetBorderDark
import com.virgees.deltarun.ui.components.ReferenceInsetFillDark
import com.virgees.deltarun.ui.components.ReferenceModalCard
import com.virgees.deltarun.ui.components.ReferencePrimaryPillButton
import com.virgees.deltarun.ui.components.ReferenceSecondaryPillButton
import com.virgees.deltarun.ui.components.RouteTraceCanvas
import com.virgees.deltarun.ui.theme.RobotoCondensedFontFamily
import com.virgees.deltarun.ui.theme.SoraFontFamily
import com.virgees.deltarun.ui.theme.LocalDeltaRunColors
import com.virgees.deltarun.util.TimeFormatter

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun HistoryRecordCard(
    session: StopwatchSession,
    sessionNumber: Int,
    isPersonalBest: Boolean,
    showCentiseconds: Boolean,
    onClick: () -> Unit,
    onShareClick: () -> Unit,
    onReplayClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = LocalDeltaRunColors.current
    val isTargetMode = session.distance == SprintDistance.CUSTOM
    val cardBg = if (colors.isDark) com.virgees.deltarun.ui.components.ReferenceModalFillDark else colors.cardBackground
    val cardBorder = when {
        isPersonalBest -> if (colors.isDark) com.virgees.deltarun.ui.components.ReferenceAmber.copy(alpha = 0.9f) else colors.warning
        colors.isDark -> com.virgees.deltarun.ui.components.ReferenceModalBorderDark
        else -> colors.hairline
    }
    val titleColor = if (colors.isDark) androidx.compose.ui.graphics.Color(0xFFF6ECE8) else colors.primaryText
    val mutedColor = if (colors.isDark) com.virgees.deltarun.ui.components.ReferenceBodyMutedDark else colors.secondaryText
    val pillBg = when {
        isTargetMode -> com.virgees.deltarun.ui.components.ReferenceAmberSolid
        colors.isDark -> com.virgees.deltarun.ui.components.ReferenceBadgeBgDark
        else -> colors.surfaceSubtle
    }
    val pillBorder = when {
        isTargetMode -> null
        colors.isDark -> BorderStroke(0.75.dp, com.virgees.deltarun.ui.components.ReferenceBadgeBorderDark)
        else -> BorderStroke(0.75.dp, colors.hairline)
    }
    val pillInk = if (isTargetMode) com.virgees.deltarun.ui.components.ReferenceAmberInk else mutedColor

    val meta = SessionLogMetadata.parse(session.notes)
    val customTitle = meta.title.takeIf { it.isNotBlank() }
    val displayNotes = meta.description.takeIf { it.isNotBlank() }
    val hasGpsDistance = session.distance.isGpsTracked && session.effectiveDistanceCm > 0L
    val hasSideRoutePreview = hasGpsDistance && session.routePoints.isNotEmpty()
    val targetAchieved = isTargetRunAchieved(session)
    val hasTargetGoalFooter = isTargetMode && session.targetTimeSeconds > 0
    val showRightFooter = hasTargetGoalFooter || isPersonalBest || targetAchieved

    val sessionBadgeText = when {
        meta.activityType != null -> meta.activityType.label.uppercase()
        isTargetMode -> "TARGET"
        session.distance == SprintDistance.LONG_RUN -> "LONG RUN"
        else -> session.distance.code.uppercase()
    }

    val sessionTitleText = when {
        customTitle != null -> customTitle.uppercase()
        isTargetMode && session.targetMeters > 0 ->
            "${stringResource(R.string.session_number_format, sessionNumber).uppercase()} · ${session.targetMeters}M"
        isTargetMode && session.targetTimeSeconds > 0 ->
            "${stringResource(R.string.session_number_format, sessionNumber).uppercase()} · ${TimeFormatter.formatDurationCompact(session.targetTimeSeconds * 1000L).uppercase()}"
        else -> stringResource(R.string.session_number_format, sessionNumber).uppercase()
    }

    val headerRow: @Composable () -> Unit = {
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
                    border = pillBorder,
                    shape = CircleShape
                ) {
                    Text(
                        text = sessionBadgeText,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = RobotoCondensedFontFamily,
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
                    text = sessionTitleText,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = RobotoCondensedFontFamily,
                        color = titleColor,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp,
                        fontSize = 14.sp
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (targetAchieved || isPersonalBest || (!hasSideRoutePreview && !hasTargetGoalFooter)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (targetAchieved) {
                        Surface(
                            color = com.virgees.deltarun.ui.components.ReferenceEmeraldBright,
                            shape = CircleShape
                        ) {
                            Text(
                                text = stringResource(R.string.history_pb_on_target),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = RobotoCondensedFontFamily,
                                    color = com.virgees.deltarun.ui.components.ReferenceEmeraldInk,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 9.5.sp,
                                    letterSpacing = 0.5.sp
                                ),
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                            )
                        }
                    }

                    AnimatedVisibility(visible = isPersonalBest, enter = fadeIn()) {
                        Surface(
                            color = com.virgees.deltarun.ui.components.ReferenceAmberSolid,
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
                                    tint = com.virgees.deltarun.ui.components.ReferenceAmberInk,
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = stringResource(R.string.personal_best_badge).uppercase(),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = RobotoCondensedFontFamily,
                                        color = com.virgees.deltarun.ui.components.ReferenceAmberInk,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 9.5.sp,
                                        letterSpacing = 0.5.sp
                                    )
                                )
                            }
                        }
                    }

                    if (!isPersonalBest && !targetAchieved && !hasSideRoutePreview && !hasTargetGoalFooter) {
                        Text(
                            text = TimeFormatter.formatDateUpper(session.sessionTimestamp),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = RobotoCondensedFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = mutedColor,
                                fontSize = 10.sp,
                                letterSpacing = 0.5.sp
                            )
                        )
                    }
                }
            }
        }
    }

    val metricsBlock: @Composable () -> Unit = {
        if (hasGpsDistance) {
            val telemetryParts = buildList {
                add(TimeFormatter.formatCentimeterDistance(session.effectiveDistanceCm).uppercase())
                if (session.avgPaceSecPerKm > 0) add("${TimeFormatter.formatPace(session.avgPaceSecPerKm)} /KM")
                if (session.cadenceSpm > 0) add("${session.cadenceSpm} SPM")
                if (session.elevationGainMeters > 0) add("ELEV +${session.elevationGainMeters} M")
                if (session.caloriesKcal > 0) add("${session.caloriesKcal} KCAL")
            }
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = TimeFormatter.formatDurationCompact(session.elapsedTimeMs),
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
                    text = telemetryParts.joinToString(" · "),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = RobotoCondensedFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        color = mutedColor,
                        fontSize = 10.5.sp,
                        letterSpacing = 0.35.sp,
                        lineHeight = 14.sp
                    ),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Text(
                    text = formatHistoryTime(
                        elapsedMs = session.elapsedTimeMs,
                        showCentiseconds = showCentiseconds,
                        isTargetMode = isTargetMode,
                        includeSecondsSuffix = true
                    ),
                    style = TextStyle(
                        fontFamily = SoraFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 27.sp,
                        letterSpacing = (-0.5).sp,
                        fontFeatureSettings = "tnum",
                        color = titleColor
                    )
                )

                if (showRightFooter) {
                    val rightFooterText = when {
                        hasTargetGoalFooter ->
                            "${TimeFormatter.formatDateUpper(session.sessionTimestamp)} · GOAL ${TimeFormatter.formatDurationCompact(session.targetTimeSeconds * 1000L)}"
                        else ->
                            stringResource(
                                R.string.two_part_dot_format,
                                TimeFormatter.formatDateUpper(session.sessionTimestamp),
                                TimeFormatter.formatTimeOfDay(session.sessionTimestamp)
                            )
                    }
                    Text(
                        text = rightFooterText.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = RobotoCondensedFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = mutedColor,
                            fontSize = 10.5.sp,
                            letterSpacing = 0.45.sp
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }

    val notesFooter: @Composable () -> Unit = {
        if (meta.tags.isNotEmpty() || displayNotes != null) {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                if (meta.tags.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        meta.tags.take(4).forEach { tag ->
                            Surface(
                                color = if (colors.isDark) com.virgees.deltarun.ui.components.ReferenceBadgeBgDark else colors.surfaceSubtle,
                                border = BorderStroke(
                                    0.75.dp,
                                    if (colors.isDark) com.virgees.deltarun.ui.components.ReferenceBadgeBorderDark else colors.hairline
                                ),
                                shape = CircleShape
                            ) {
                                Text(
                                    text = tag.uppercase(),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = RobotoCondensedFontFamily,
                                        color = if (colors.isDark) com.virgees.deltarun.ui.components.ReferenceAmber else colors.accent,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.45.sp,
                                        fontSize = 9.sp
                                    ),
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
                if (displayNotes != null) {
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
                            text = displayNotes,
                            style = MaterialTheme.typography.bodyMedium.copy(color = mutedColor),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(22.dp),
        color = cardBg,
        border = BorderStroke(1.dp, cardBorder)
    ) {
        if (hasSideRoutePreview) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    headerRow()
                    metricsBlock()
                    notesFooter()
                }
                Spacer(modifier = Modifier.width(12.dp))
                Box(
                    modifier = Modifier
                        .size(70.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(
                            if (colors.isDark) com.virgees.deltarun.ui.components.ReferenceInsetFillDark
                            else colors.surfaceSubtle
                        )
                        .border(0.85.dp, cardBorder.copy(alpha = 0.75f), RoundedCornerShape(18.dp))
                        .then(
                            if (onReplayClick != null && session.routePoints.size >= 2) {
                                Modifier
                                    .clickable(onClick = onReplayClick)
                                    .testTag("history_replay_thumb_${session.id}")
                            } else {
                                Modifier
                            }
                        )
                ) {
                    RouteTraceCanvas(
                        points = session.routePoints,
                        isActive = false,
                        animationsEnabled = false,
                        compact = true,
                        modifier = Modifier.fillMaxSize()
                    )
                    if (onReplayClick != null && session.routePoints.size >= 2) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(4.dp)
                                .size(20.dp)
                                .clip(CircleShape)
                                .background(com.virgees.deltarun.ui.components.ReferenceModalFillDark.copy(alpha = 0.88f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = stringResource(R.string.route_replay_cta),
                                tint = androidx.compose.ui.graphics.Color(0xFFF6ECE8),
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                headerRow()
                metricsBlock()
                notesFooter()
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
    ReferenceModalCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 18.dp),
        shape = RoundedCornerShape(24.dp)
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
                ).uppercase(),
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontFamily = RobotoCondensedFontFamily,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                    color = if (colors.isDark) androidx.compose.ui.graphics.Color(0xFFF6ECE8) else colors.primaryText
                ),
                textAlign = TextAlign.Center
            )
            Text(
                text = stringResource(
                    if (hasAnySessions) R.string.history_filtered_empty_subtitle else R.string.history_empty_subtitle
                ),
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = if (colors.isDark) com.virgees.deltarun.ui.components.ReferenceBodyMutedDark else colors.secondaryText
                ),
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            if (hasAnySessions) {
                ReferenceSecondaryPillButton(
                    text = stringResource(R.string.filter_all),
                    onClick = onShowAll
                )
            } else {
                ReferencePrimaryPillButton(
                    text = stringResource(R.string.action_start_running),
                    leadingIcon = Icons.Filled.PlayArrow,
                    onClick = onStartRunning,
                    modifier = Modifier.testTag("empty_start_running_button")
                )
            }
        }
    }
}

@Composable
internal fun LoadingHistoryState() {
    val colors = LocalDeltaRunColors.current
    ReferenceModalCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 14.dp)
            .testTag("history_loading_card"),
        shape = RoundedCornerShape(24.dp)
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
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = if (colors.isDark) com.virgees.deltarun.ui.components.ReferenceBodyMutedDark else colors.secondaryText
                    )
                )
            }
            repeat(2) {
                Surface(
                    color = if (colors.isDark) ReferenceInsetFillDark else colors.surfaceSubtle,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(
                        0.75.dp,
                        if (colors.isDark) ReferenceInsetBorderDark else colors.hairline
                    ),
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
                                .clip(CircleShape)
                                .background(colors.divider.copy(alpha = 0.6f))
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.65f)
                                .height(18.dp)
                                .clip(CircleShape)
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

internal fun formatHistoryTime(
    elapsedMs: Long,
    showCentiseconds: Boolean,
    isTargetMode: Boolean = false,
    includeSecondsSuffix: Boolean = false
): String {
    val safeMs = elapsedMs.coerceAtLeast(0L)
    if (isTargetMode || safeMs >= 60_000L) {
        return TimeFormatter.formatStopwatch(safeMs, showCentiseconds)
    }
    val secs = safeMs / 1000L
    val cs = (safeMs % 1000L) / 10L
    val base = if (showCentiseconds) {
        String.format(java.util.Locale.US, "%d.%02d", secs, cs)
    } else {
        String.format(java.util.Locale.US, "%d", secs)
    }
    return if (includeSecondsSuffix) "${base}s" else base
}
