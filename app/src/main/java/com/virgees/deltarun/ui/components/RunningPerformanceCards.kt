package com.virgees.deltarun.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.ArrowDropUp
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.virgees.deltarun.R
import com.virgees.deltarun.domain.model.DistanceRacePrediction
import com.virgees.deltarun.domain.model.RunningProgressCalculator
import com.virgees.deltarun.domain.model.RunningProgressSummary
import com.virgees.deltarun.ui.theme.SoraFontFamily
import com.virgees.deltarun.ui.theme.LocalDeltaRunColors
import com.virgees.deltarun.util.TimeFormatter
import java.util.Locale
import kotlin.math.abs

@Composable
fun PerformancePredictionsCard(
    predictions: List<DistanceRacePrediction>,
    modifier: Modifier = Modifier
) {
    val colors = LocalDeltaRunColors.current

    ReferenceModalCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("stats_predictions_card"),
        shape = RoundedCornerShape(24.dp),
        borderColor = if (predictions.isNotEmpty()) ReferencePrimaryBtnBorderDark.copy(alpha = 0.45f) else null
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(R.string.stats_predictions_title).uppercase(),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = com.virgees.deltarun.ui.theme.RobotoCondensedFontFamily,
                        letterSpacing = 0.7.sp,
                        color = if (colors.isDark) androidx.compose.ui.graphics.Color(0xFFF6ECE8) else colors.primaryText,
                        fontWeight = FontWeight.Bold
                    )
                )
                Text(
                    text = stringResource(R.string.stats_predictions_subtitle),
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = if (colors.isDark) ReferenceBodyMutedDark else colors.secondaryText
                    )
                )
            }

            if (predictions.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (colors.isDark) ReferenceInsetFillDark else colors.surfaceSubtle,
                    border = BorderStroke(
                        0.75.dp,
                        if (colors.isDark) ReferenceInsetBorderDark else colors.hairline
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.perf_predictions_empty),
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = if (colors.isDark) ReferenceBodyMutedDark else colors.secondaryText
                        ),
                        modifier = Modifier.padding(12.dp)
                    )
                }
            } else {
                predictions.forEachIndexed { idx, pred ->
                    PredictionRow(prediction = pred)
                    if (idx < predictions.lastIndex) {
                        HorizontalDivider(color = colors.hairline, thickness = 0.5.dp)
                    }
                }
            }
        }
    }
}

@Composable
private fun PredictionRow(prediction: DistanceRacePrediction) {
    val colors = LocalDeltaRunColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Precision geometric distance medallion
            Surface(
                shape = CircleShape,
                color = if (colors.isDark) ReferenceBadgeBgDark else colors.brandAccent.copy(alpha = 0.13f),
                border = BorderStroke(1.dp, if (colors.isDark) ReferenceBadgeBorderDark else colors.brandAccent.copy(alpha = 0.35f)),
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = prediction.distanceLabel,
                        style = TextStyle(
                            fontFamily = com.virgees.deltarun.ui.theme.RobotoCondensedFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            fontFeatureSettings = "tnum",
                            color = if (colors.isDark) ReferenceRoseAccent else colors.brandAccent
                        )
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = RunningProgressCalculator.formatRaceTime(prediction.predictedMs),
                    style = TextStyle(
                        fontFamily = SoraFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 19.sp,
                        fontFeatureSettings = "tnum",
                        color = if (colors.isDark) androidx.compose.ui.graphics.Color(0xFFF6ECE8) else colors.primaryText,
                        letterSpacing = (-0.2).sp
                    )
                )
                Text(
                    text = stringResource(R.string.pace_per_km_format, TimeFormatter.formatPace(prediction.paceSecPerKm)),
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = if (colors.isDark) ReferenceBodyMutedDark else colors.secondaryText,
                        fontFeatureSettings = "tnum"
                    )
                )
            }
        }

        val delta = prediction.deltaFromBaselineMs
        if (delta != null && abs(delta) >= 1_000L) {
            val improved = delta > 0L
            val bg = if (improved) {
                if (colors.isDark) ReferenceEmeraldBgDark else colors.deltaImprovedBg
            } else {
                if (colors.isDark) ReferenceAmberBgDark else colors.warning.copy(alpha = 0.16f)
            }
            val fg = if (improved) {
                if (colors.isDark) ReferenceEmeraldBright else colors.deltaImprovedFg
            } else {
                if (colors.isDark) ReferenceAmber else colors.warning
            }
            Surface(
                shape = CircleShape,
                color = bg,
                border = BorderStroke(0.8.dp, fg.copy(alpha = 0.45f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (improved) Icons.Filled.ArrowDropDown else Icons.Filled.ArrowDropUp,
                        contentDescription = stringResource(if (improved) R.string.perf_faster else R.string.perf_slower),
                        tint = fg,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = formatDeltaCompact(abs(delta)),
                        style = TextStyle(
                            fontFamily = SoraFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.sp,
                            color = fg,
                            fontFeatureSettings = "tnum"
                        )
                    )
                }
            }
        }
    }
}

@Composable
fun WeeklyGoalsAndEffortRow(
    progress: RunningProgressSummary,
    currentWeekRange: String,
    previousWeekRange: String,
    onEditGoals: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalDeltaRunColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Max),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Left: Weekly Goals Card
        Surface(
            onClick = onEditGoals,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .minimumInteractiveComponentSize()
                .testTag("stats_weekly_goal_card"),
            shape = RoundedCornerShape(24.dp),
            color = if (colors.isDark) ReferenceModalFillDark else colors.cardBackground,
            shadowElevation = if (colors.isDark) 0.dp else 3.dp,
            border = BorderStroke(
                width = 1.dp,
                color = if (progress.weeklyRunsProgress >= 1f) {
                    ReferencePrimaryBtnBorderDark.copy(alpha = 0.65f)
                } else if (colors.isDark) {
                    ReferenceModalBorderDark
                } else {
                    colors.hairline
                }
            )
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.stats_goals_card_title),
                    style = MaterialTheme.typography.titleSmall.copy(
                        color = colors.primaryText,
                        fontWeight = FontWeight.Bold
                    )
                )

                Spacer(modifier = Modifier.height(10.dp))

                Box(
                    modifier = Modifier.size(54.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val trackColor = colors.surfaceSubtle
                    val trackAccent = colors.brandAccent
                    Canvas(modifier = Modifier.matchParentSize()) {
                        val stroke = 4.5.dp.toPx()
                        drawArc(
                            color = trackColor,
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            style = Stroke(width = stroke, cap = StrokeCap.Round)
                        )
                        if (progress.weeklyRunsProgress > 0f) {
                            drawArc(
                                color = trackAccent,
                                startAngle = -90f,
                                sweepAngle = (360f * progress.weeklyRunsProgress).coerceIn(12f, 360f),
                                useCenter = false,
                                style = Stroke(width = stroke, cap = StrokeCap.Round)
                            )
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = colors.surfaceSubtle,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.DirectionsRun,
                                contentDescription = null,
                                tint = colors.brandAccent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.stats_weekly_run_goal_label),
                        style = MaterialTheme.typography.labelLarge.copy(
                            color = colors.primaryText,
                            fontWeight = FontWeight.SemiBold
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stringResource(
                            R.string.perf_weekly_runs_format,
                            progress.weeklyRunsCompleted,
                            progress.weeklyRunsGoal
                        ),
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = colors.secondaryText,
                            fontFeatureSettings = "tnum"
                        )
                    )
                    Text(
                        text = stringResource(
                            R.string.perf_weekly_km_format,
                            String.format(Locale.US, "%.1f", progress.weeklyDistanceMeters / 1000.0),
                            String.format(Locale.US, "%.1f", progress.weeklyDistanceGoalMeters / 1000.0)
                        ),
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = colors.brandAccent,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 10.sp,
                            fontFeatureSettings = "tnum"
                        )
                    )
                }
            }
        }

        // Right: Relative Effort Card
        ReferenceModalCard(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .testTag("stats_relative_effort_card"),
            shape = RoundedCornerShape(24.dp),
            borderColor = if (progress.currentWeekEffort > progress.previousWeekEffort && progress.currentWeekEffort > 0) {
                ReferencePrimaryBtnBorderDark.copy(alpha = 0.55f)
            } else {
                null
            }
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.stats_relative_effort_title),
                        style = MaterialTheme.typography.titleSmall.copy(
                            color = colors.primaryText,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "${progress.currentWeekEffort}",
                        style = TextStyle(
                            fontFamily = SoraFontFamily,
                            fontSize = 30.sp,
                            fontFeatureSettings = "tnum",
                            color = colors.brandAccent
                        )
                    )
                    Text(
                        text = currentWeekRange.ifEmpty { stringResource(R.string.perf_this_week) },
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = colors.secondaryText,
                            fontSize = 10.sp
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "${progress.previousWeekEffort}",
                        style = TextStyle(
                            fontFamily = SoraFontFamily,
                            fontSize = 23.sp,
                            fontFeatureSettings = "tnum",
                            color = colors.seriesViolet
                        )
                    )
                    Text(
                        text = previousWeekRange.ifEmpty { stringResource(R.string.perf_last_week) },
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = colors.secondaryText,
                            fontSize = 10.sp
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

private fun formatDeltaCompact(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(1L)
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return when {
        mins > 0L && secs > 0L -> "${mins}m ${secs}s"
        mins > 0L -> "${mins}m"
        else -> "${secs}s"
    }
}
