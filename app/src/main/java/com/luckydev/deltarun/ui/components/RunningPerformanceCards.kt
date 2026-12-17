package com.luckydev.deltarun.ui.components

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
import com.luckydev.deltarun.R
import com.luckydev.deltarun.domain.model.DistanceRacePrediction
import com.luckydev.deltarun.domain.model.RunningProgressCalculator
import com.luckydev.deltarun.domain.model.RunningProgressSummary
import com.luckydev.deltarun.ui.theme.BebasNeueFontFamily
import com.luckydev.deltarun.ui.theme.JetBrainsMonoFontFamily
import com.luckydev.deltarun.ui.theme.LocalDeltaRunColors
import com.luckydev.deltarun.util.TimeFormatter
import java.util.Locale
import kotlin.math.abs

@Composable
fun PerformancePredictionsCard(
    predictions: List<DistanceRacePrediction>,
    modifier: Modifier = Modifier
) {
    val colors = LocalDeltaRunColors.current

    GlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("stats_predictions_card"),
        shape = RoundedCornerShape(22.dp),
        highlighted = predictions.isNotEmpty()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(R.string.stats_predictions_title),
                    style = MaterialTheme.typography.titleMedium.copy(
                        color = colors.primaryText,
                        fontWeight = FontWeight.Bold
                    )
                )
                Text(
                    text = stringResource(R.string.stats_predictions_subtitle),
                    style = MaterialTheme.typography.bodySmall.copy(color = colors.secondaryText)
                )
            }

            if (predictions.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colors.glassFillSubtle,
                    border = BorderStroke(0.75.dp, rememberGlassBorderBrush()),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.perf_predictions_empty),
                        style = MaterialTheme.typography.bodySmall.copy(color = colors.secondaryText),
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
                shape = RoundedCornerShape(12.dp),
                color = colors.brandAccent.copy(alpha = 0.13f),
                border = BorderStroke(0.5.dp, colors.brandAccent.copy(alpha = 0.35f)),
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = prediction.distanceLabel,
                        style = TextStyle(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            fontFeatureSettings = "tnum",
                            color = colors.brandAccent
                        )
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = RunningProgressCalculator.formatRaceTime(prediction.predictedMs),
                    style = TextStyle(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 19.sp,
                        fontFeatureSettings = "tnum",
                        color = colors.primaryText,
                        letterSpacing = (-0.2).sp
                    )
                )
                Text(
                    text = stringResource(R.string.pace_per_km_format, TimeFormatter.formatPace(prediction.paceSecPerKm)),
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = colors.secondaryText,
                        fontFeatureSettings = "tnum"
                    )
                )
            }
        }

        val delta = prediction.deltaFromBaselineMs
        if (delta != null && abs(delta) >= 1_000L) {
            val improved = delta > 0L
            val bg = if (improved) colors.deltaImprovedBg else colors.warning.copy(alpha = 0.16f)
            val fg = if (improved) colors.deltaImprovedFg else colors.warning
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = bg
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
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
                            fontFamily = JetBrainsMonoFontFamily,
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
            shape = RoundedCornerShape(22.dp),
            color = colors.glassFill,
            shadowElevation = if (colors.isDark) 0.dp else 3.dp,
            border = BorderStroke(
                width = if (progress.weeklyRunsProgress >= 1f) 1.15.dp else 0.85.dp,
                brush = rememberGlassBorderBrush(highlighted = progress.weeklyRunsProgress >= 1f)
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
        GlassCard(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .testTag("stats_relative_effort_card"),
            shape = RoundedCornerShape(22.dp),
            highlighted = progress.currentWeekEffort > progress.previousWeekEffort && progress.currentWeekEffort > 0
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
                            fontFamily = BebasNeueFontFamily,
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
                            fontFamily = BebasNeueFontFamily,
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
