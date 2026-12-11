package com.luckydev.athletimer.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.ArrowDropUp
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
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
import com.luckydev.athletimer.domain.model.BestEffortEntry
import com.luckydev.athletimer.domain.model.DistanceRacePrediction
import com.luckydev.athletimer.domain.model.RunningAchievement
import com.luckydev.athletimer.domain.model.RunningProgressCalculator
import com.luckydev.athletimer.domain.model.RunningProgressSummary
import com.luckydev.athletimer.ui.theme.BebasNeueFontFamily
import com.luckydev.athletimer.ui.theme.LocalAthletimerColors
import com.luckydev.athletimer.ui.theme.SilverMedal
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
            // Jagged Starburst Badge (5K / 10K) matching screenshot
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

@Composable
fun BestEffortsAndAchievementsCard(
    bestEfforts: List<BestEffortEntry>,
    achievements: List<RunningAchievement>,
    unlockedCount: Int,
    modifier: Modifier = Modifier
) {
    val colors = LocalAthletimerColors.current
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Best Efforts, 1 = Achievements

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("stats_best_efforts_achievements_card"),
        shape = RoundedCornerShape(22.dp),
        color = colors.cardBackground,
        border = BorderStroke(1.dp, colors.divider)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (selectedTab == 0) {
                        stringResource(R.string.stats_best_efforts_title)
                    } else {
                        "${stringResource(R.string.stats_achievements_title)} ($unlockedCount/${achievements.size})"
                    },
                    style = MaterialTheme.typography.titleMedium.copy(
                        color = colors.primaryText,
                        fontWeight = FontWeight.Bold
                    )
                )

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.secondaryBackground)
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(
                        stringResource(R.string.perf_tab_best_prs),
                        stringResource(R.string.perf_tab_badges)
                    ).forEachIndexed { idx, label ->
                        val active = selectedTab == idx
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (active) colors.brandAccent else Color.Transparent)
                                .clickable { selectedTab = idx }
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                                .testTag("best_efforts_tab_$idx")
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = if (active) Color.White else colors.secondaryText,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }
                }
            }

            if (selectedTab == 0) {
                if (bestEfforts.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = colors.secondaryBackground,
                        border = BorderStroke(1.dp, colors.divider),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = stringResource(R.string.perf_best_efforts_empty),
                            style = MaterialTheme.typography.bodySmall.copy(color = colors.secondaryText),
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                } else {
                    bestEfforts.forEachIndexed { idx, entry ->
                        BestEffortRow(entry = entry)
                        if (idx < bestEfforts.lastIndex) {
                            HorizontalDivider(color = colors.divider.copy(alpha = 0.55f))
                        }
                    }
                }
            } else {
                // Horizontal scrollable achievement cards + summary progress
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    achievements.forEach { badge ->
                        AchievementTile(badge = badge)
                    }
                }
            }
        }
    }
}

@Composable
private fun BestEffortRow(entry: BestEffortEntry) {
    val colors = LocalAthletimerColors.current
    val ringColor = if (entry.isGoldPr) colors.goldMedal else SilverMedal
    val fillColor = if (entry.isGoldPr) colors.goldSurface else colors.secondaryBackground

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(fillColor)
                    .border(2.dp, ringColor, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = entry.badgeCode,
                    style = TextStyle(
                        fontFamily = BebasNeueFontFamily,
                        fontSize = 15.sp,
                        color = if (entry.isGoldPr) colors.goldMedal else colors.primaryText
                    )
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = entry.title,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = colors.primaryText,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = entry.dateLabel,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = colors.secondaryText
                    )
                )
            }
        }

        Text(
            text = entry.formattedValue,
            style = TextStyle(
                fontFamily = BebasNeueFontFamily,
                fontSize = 20.sp,
                fontFeatureSettings = "tnum",
                color = if (entry.isGoldPr) colors.primaryText else colors.secondaryText
            )
        )
    }
}

@Composable
private fun AchievementTile(badge: RunningAchievement) {
    val colors = LocalAthletimerColors.current
    val accent = if (badge.isUnlocked) colors.goldMedal else colors.secondaryText

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = colors.secondaryBackground,
        border = BorderStroke(
            1.dp,
            if (badge.isUnlocked) colors.goldMedal.copy(alpha = 0.65f) else colors.divider
        ),
        modifier = Modifier.width(136.dp)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.16f))
                        .border(1.5.dp, accent, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (badge.isUnlocked) Icons.Filled.EmojiEvents else Icons.Filled.MilitaryTech,
                        contentDescription = badge.title,
                        tint = accent,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Text(
                    text = badge.badgeShort,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = accent,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 10.sp
                    )
                )
            }

            Text(
                text = badge.title,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.labelLarge.copy(
                    color = colors.primaryText,
                    fontWeight = FontWeight.Bold
                )
            )
            Text(
                text = badge.subtitle,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.labelSmall.copy(
                    color = colors.secondaryText,
                    fontSize = 10.sp
                )
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(colors.cardBackground)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(badge.progressFraction)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(3.dp))
                        .background(if (badge.isUnlocked) colors.goldMedal else colors.brandAccent)
                )
            }

            Text(
                text = if (badge.isUnlocked) stringResource(R.string.perf_badge_unlocked) else badge.currentText,
                style = MaterialTheme.typography.labelSmall.copy(
                    color = if (badge.isUnlocked) colors.goldMedal else colors.secondaryText,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFeatureSettings = "tnum"
                )
            )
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
