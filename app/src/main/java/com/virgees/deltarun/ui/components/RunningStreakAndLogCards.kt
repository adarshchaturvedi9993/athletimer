package com.virgees.deltarun.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocalFireDepartment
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.virgees.deltarun.R
import com.virgees.deltarun.domain.model.RunningProgressSummary
import com.virgees.deltarun.domain.model.TrainingDayEntry
import com.virgees.deltarun.domain.model.WeeklyProgressPoint
import com.virgees.deltarun.ui.theme.SoraFontFamily
import com.virgees.deltarun.ui.theme.ForestLogGreen
import com.virgees.deltarun.ui.theme.ForestLogGreenBright
import com.virgees.deltarun.ui.theme.LocalDeltaRunColors
import com.virgees.deltarun.ui.theme.WidgetBurgundyCellBg
import com.virgees.deltarun.util.TimeFormatter
import java.util.Locale

@Composable
fun WeeklyStreakCalendarCard(
    progress: RunningProgressSummary,
    modifier: Modifier = Modifier
) {
    val colors = LocalDeltaRunColors.current
    val weeks = progress.weeklyStreakCount
    val hasStreak = weeks > 0

    ReferenceModalCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("stats_weekly_streak_card"),
        shape = RoundedCornerShape(24.dp),
        borderColor = if (hasStreak) ReferencePrimaryBtnBorderDark.copy(alpha = 0.5f) else null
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
                    text = stringResource(R.string.stats_streak_title).uppercase(),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = com.virgees.deltarun.ui.theme.RobotoCondensedFontFamily,
                        letterSpacing = 0.7.sp,
                        color = if (colors.isDark) Color(0xFFF6ECE8) else colors.primaryText,
                        fontWeight = FontWeight.Bold
                    )
                )
                Text(
                    text = stringResource(
                        R.string.progress_streak_month_format,
                        stringResource(R.string.stats_streak_this_month),
                        progress.monthLabel
                    ),
                    style = MaterialTheme.typography.labelSmall.copy(color = colors.secondaryText)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Left: Flame Badge + Weeks Counter
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(start = 8.dp, end = 12.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.LocalFireDepartment,
                            contentDescription = stringResource(R.string.progress_streak_flame_desc),
                            tint = if (hasStreak) colors.brandAccent else colors.secondaryText.copy(alpha = 0.55f),
                            modifier = Modifier.size(62.dp)
                        )
                        Surface(
                            shape = CircleShape,
                            color = if (hasStreak) {
                                WidgetBurgundyCellBg
                            } else if (colors.isDark) {
                                ReferenceInsetFillDark
                            } else {
                                colors.surfaceSubtle
                            },
                            border = BorderStroke(
                                1.dp,
                                if (hasStreak) Color.White.copy(alpha = 0.55f)
                                else if (colors.isDark) ReferenceInsetBorderDark
                                else colors.hairline
                            ),
                            modifier = Modifier
                                .padding(top = 12.dp)
                                .size(27.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "$weeks",
                                    style = TextStyle(
                                        fontFamily = SoraFontFamily,
                                        fontSize = 18.sp,
                                        color = if (hasStreak) Color.White else colors.primaryText
                                    )
                                )
                            }
                        }
                    }
                    Text(
                        text = stringResource(
                            if (weeks == 1) R.string.progress_streak_week_singular
                            else R.string.progress_streak_week_plural
                        ),
                        style = MaterialTheme.typography.labelLarge.copy(
                            color = colors.primaryText,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    if (progress.longestWeeklyStreak > 0) {
                        Text(
                            text = stringResource(R.string.progress_best_streak_format, progress.longestWeeklyStreak),
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = colors.secondaryText,
                                fontSize = 10.sp
                            )
                        )
                    }
                }

                // Right: Monthly 7-column activity dot calendar
                val cells = remember(progress.monthLeadingBlanks, progress.monthDots) {
                    buildList {
                        repeat(progress.monthLeadingBlanks) { add(null) }
                        addAll(progress.monthDots)
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    cells.chunked(7).forEach { rowCells ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            for (i in 0 until 7) {
                                val dot = rowCells.getOrNull(i)
                                if (dot == null) {
                                    Spacer(modifier = Modifier.size(16.dp))
                                } else {
                                    val dotFill = when {
                                        dot.isActive -> colors.brandAccent
                                        dot.isFuture -> colors.divider.copy(alpha = 0.25f)
                                        else -> colors.divider.copy(alpha = 0.5f)
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clip(CircleShape)
                                            .background(if (dot.isActive) dotFill else Color.Transparent)
                                            .then(
                                                if (dot.isToday) {
                                                    Modifier.border(
                                                        width = 1.8.dp,
                                                        color = if (colors.isDark) Color.White else colors.primaryText,
                                                        shape = CircleShape
                                                    )
                                                } else if (!dot.isActive) {
                                                    Modifier.border(1.2.dp, dotFill, CircleShape)
                                                } else {
                                                    Modifier
                                                }
                                            )
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun WeeklyTrainingLogCard(
    week: WeeklyProgressPoint?,
    modifier: Modifier = Modifier
) {
    val colors = LocalDeltaRunColors.current
    if (week == null) return

    var selectedDayIdx by remember(week.weekIndex) {
        mutableIntStateOf(
            week.dailyEntries.indexOfLast { it.runsCount > 0 || it.distanceMeters > 0 }
                .takeIf { it >= 0 }
                ?: week.dailyEntries.indexOfFirst { it.isToday }.coerceAtLeast(0)
        )
    }

    val maxDayMeters = week.dailyEntries.maxOfOrNull { it.distanceMeters }?.coerceAtLeast(1_000) ?: 5_000
    val selectedDay = week.dailyEntries.getOrNull(selectedDayIdx)

    ReferenceModalCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("stats_training_log_card"),
        shape = RoundedCornerShape(24.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(R.string.stats_training_log_title).uppercase(),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = com.virgees.deltarun.ui.theme.RobotoCondensedFontFamily,
                    letterSpacing = 0.7.sp,
                    color = if (colors.isDark) Color(0xFFF6ECE8) else colors.primaryText,
                    fontWeight = FontWeight.Bold
                )
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = week.rangeLabel,
                    style = MaterialTheme.typography.labelLarge.copy(
                        color = colors.primaryText,
                        fontWeight = FontWeight.Medium
                    )
                )
                Text(
                    text = formatKmCompact(week.distanceMeters),
                    style = MaterialTheme.typography.labelLarge.copy(
                        color = colors.primaryText,
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    )
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                week.dailyEntries.forEachIndexed { idx, entry ->
                    TrainingDayBubbleColumn(
                        entry = entry,
                        maxDayMeters = maxDayMeters,
                        isSelected = idx == selectedDayIdx,
                        onClick = { selectedDayIdx = idx },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (selectedDay != null && (selectedDay.runsCount > 0 || selectedDay.distanceMeters > 0)) {
                HorizontalDivider(color = colors.hairline, thickness = 0.5.dp)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(
                            if (selectedDay.runsCount == 1) R.string.progress_day_runs_singular_format
                            else R.string.progress_day_runs_plural_format,
                            selectedDay.shortDateLabel,
                            selectedDay.runsCount
                        ),
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = colors.secondaryText,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                    Text(
                        text = stringResource(
                            R.string.progress_day_summary_format,
                            formatKmCompact(selectedDay.distanceMeters.toLong()),
                            TimeFormatter.formatDurationCompact(selectedDay.durationMs),
                            selectedDay.caloriesKcal
                        ),
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = colors.accent,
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
private fun TrainingDayBubbleColumn(
    entry: TrainingDayEntry,
    maxDayMeters: Int,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalDeltaRunColors.current
    Column(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = entry.dayLetter,
            style = MaterialTheme.typography.labelSmall.copy(
                color = if (entry.isToday || isSelected) colors.primaryText else colors.secondaryText,
                fontWeight = if (entry.isToday || isSelected) FontWeight.Bold else FontWeight.Medium
            )
        )

        Box(
            modifier = Modifier.size(46.dp),
            contentAlignment = Alignment.Center
        ) {
            when {
                entry.distanceMeters >= 1000 -> {
                    val ratio = (entry.distanceMeters.toFloat() / maxDayMeters.toFloat()).coerceIn(0.35f, 1f)
                    val bubbleSize = (28f + 16f * ratio).dp
                    Box(
                        modifier = Modifier
                            .size(bubbleSize)
                            .clip(CircleShape)
                            .background(if (isSelected) ForestLogGreenBright else ForestLogGreen)
                            .then(
                                if (isSelected) Modifier.border(1.5.dp, Color.White.copy(alpha = 0.8f), CircleShape)
                                else Modifier
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.progress_dot_km_format, entry.distanceMeters / 1000.0),
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            lineHeight = 11.sp,
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }
                entry.runsCount > 0 || entry.distanceMeters > 0 -> {
                    // Compact dot for short sprint or sub-1km session
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(ForestLogGreenBright)
                    )
                }
                else -> {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(colors.divider.copy(alpha = 0.35f))
                    )
                }
            }
        }
    }
}

internal fun formatKmCompact(meters: Long): String {
    if (meters <= 0L) return "0 km"
    val km = meters / 1000.0
    return if (km >= 10.0) {
        String.format(Locale.US, "%.1f km", km)
    } else if (km >= 1.0) {
        String.format(Locale.US, "%.2f km", km)
    } else {
        "$meters m"
    }
}

internal fun formatShortDuration(ms: Long): String {
    if (ms <= 0L) return "0m"
    val totalMin = (ms / 60_000L).toInt()
    val hours = totalMin / 60
    val mins = totalMin % 60
    return when {
        hours > 0 -> "${hours}h ${mins}m"
        totalMin > 0 -> "${totalMin}m"
        else -> "${(ms / 1000L).coerceAtLeast(1L)}s"
    }
}
