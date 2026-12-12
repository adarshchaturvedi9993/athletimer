package com.luckydev.athletimer.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.luckydev.athletimer.R
import com.luckydev.athletimer.domain.model.DistanceRacePrediction
import com.luckydev.athletimer.domain.model.RunningProgressCalculator
import com.luckydev.athletimer.domain.model.RunningProgressSummary
import com.luckydev.athletimer.ui.theme.BebasNeueFontFamily
import com.luckydev.athletimer.ui.theme.LocalAthletimerColors
import com.luckydev.athletimer.util.TimeFormatter
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun PerformancePredictionsCard(
    predictions: List<DistanceRacePrediction>,
    modifier: Modifier = Modifier
) {
    val colors = LocalAthletimerColors.current

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("stats_predictions_card"),
        shape = RoundedCornerShape(22.dp),
        color = colors.cardBackground,
        border = BorderStroke(1.dp, colors.divider)
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            colors.brandAccent.copy(alpha = if (colors.isDark) 0.16f else 0.08f),
                            Color.Transparent
                        )
                    )
                )
                .padding(16.dp),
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
                    color = colors.secondaryBackground,
                    border = BorderStroke(1.dp, colors.divider),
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
                        HorizontalDivider(color = colors.divider.copy(alpha = 0.55f))
                    }
                }
            }
        }
    }
}

@Composable
private fun PredictionRow(prediction: DistanceRacePrediction) {
    val colors = LocalAthletimerColors.current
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
            // Jagged Starburst Badge (5K / 10K)
            Box(
                modifier = Modifier.size(44.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    val cx = size.width * 0.5f
                    val cy = size.height * 0.5f
                    val outerR = size.minDimension * 0.47f
                    val innerR = outerR * 0.78f
                    val spikes = 12
                    val path = Path()
                    for (i in 0 until spikes * 2) {
                        val r = if (i % 2 == 0) outerR else innerR
                        val ang = (i * PI) / spikes - PI / 2.0
                        val x = cx + (r * cos(ang)).toFloat()
                        val y = cy + (r * sin(ang)).toFloat()
                        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }
                    path.close()
                    drawPath(
                        path = path,
                        color = colors.brandAccent.copy(alpha = 0.16f)
                    )
                    drawPath(
                        path = path,
                        color = colors.brandAccent,
                        style = Stroke(width = 1.8.dp.toPx())
                    )
                }
                Text(
                    text = prediction.distanceLabel,
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = colors.brandAccent,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 12.sp
                    )
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = RunningProgressCalculator.formatRaceTime(prediction.predictedMs),
                    style = TextStyle(
                        fontFamily = BebasNeueFontFamily,
                        fontSize = 24.sp,
                        fontFeatureSettings = "tnum",
                        color = colors.primaryText,
                        letterSpacing = 0.6.sp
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
            val bg = if (improved) colors.deltaImprovedBg else colors.warning.copy(alpha = 0.18f)
            val fg = if (improved) colors.deltaImprovedFg else colors.warning
            Surface(
                shape = RoundedCornerShape(6.dp),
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
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = fg,
                            fontWeight = FontWeight.Bold,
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
    val colors = LocalAthletimerColors.current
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
            color = colors.cardBackground,
            border = BorderStroke(1.dp, colors.divider)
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
                    val trackColor = colors.divider.copy(alpha = 0.4f)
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
                        color = colors.secondaryBackground,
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
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            fontFeatureSettings = "tnum"
                        )
                    )
                }
            }
        }

        // Right: Relative Effort Card
        Surface(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .testTag("stats_relative_effort_card"),
            shape = RoundedCornerShape(22.dp),
            color = colors.cardBackground,
            border = BorderStroke(1.dp, colors.divider)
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
                            fontSize = 28.sp,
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
                            fontSize = 22.sp,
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
