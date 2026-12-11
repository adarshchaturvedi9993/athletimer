package com.luckydev.athletimer.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.luckydev.athletimer.R
import com.luckydev.athletimer.domain.model.RunningProgressSummary
import com.luckydev.athletimer.domain.model.TrainingDayEntry
import com.luckydev.athletimer.domain.model.WeeklyProgressPoint
import com.luckydev.athletimer.ui.theme.BebasNeueFontFamily
import com.luckydev.athletimer.ui.theme.ForestLogGreen
import com.luckydev.athletimer.ui.theme.ForestLogGreenBright
import com.luckydev.athletimer.ui.theme.LocalAthletimerColors
import com.luckydev.athletimer.ui.theme.WidgetBurgundyCellBg
import com.luckydev.athletimer.util.TimeFormatter
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.max

@Composable
fun RunningProgress12WeekCard(
    progress: RunningProgressSummary,
    selectedWeekIdx: Int,
    onSelectWeekIdx: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalAthletimerColors.current
    val weeks = progress.weeklyPoints12W
    if (weeks.isEmpty()) return

    val safeIdx = selectedWeekIdx.coerceIn(0, weeks.lastIndex)
    val selectedWeek = weeks[safeIdx]

    val maxKmRaw = weeks.maxOfOrNull { it.distanceMeters / 1000.0 } ?: 0.0
    val axisMaxKm = when {
        maxKmRaw <= 4.0 -> 6.0
        maxKmRaw <= 10.0 -> ceil(maxKmRaw / 2.0) * 2.0
        else -> ceil(maxKmRaw / 5.0) * 5.0
    }.coerceAtLeast(6.0)
    val axisMidKm = axisMaxKm / 2.0

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("stats_running_progress_12w_card"),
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
                Surface(
                    shape = RoundedCornerShape(50),
                    color = colors.brandAccent.copy(alpha = 0.14f),
                    border = BorderStroke(1.5.dp, colors.brandAccent)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.DirectionsRun,
                            contentDescription = null,
                            tint = colors.brandAccent,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = stringResource(R.string.stats_progress_run_badge),
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = colors.primaryText,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { if (safeIdx > 0) onSelectWeekIdx(safeIdx - 1) },
                        enabled = safeIdx > 0,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("progress_prev_week_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = stringResource(R.string.progress_prev_week_desc),
                            tint = if (safeIdx > 0) colors.primaryText else colors.secondaryText.copy(alpha = 0.35f)
                        )
                    }
                    IconButton(
                        onClick = { if (safeIdx < weeks.lastIndex) onSelectWeekIdx(safeIdx + 1) },
                        enabled = safeIdx < weeks.lastIndex,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("progress_next_week_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = stringResource(R.string.progress_next_week_desc),
                            tint = if (safeIdx < weeks.lastIndex) colors.primaryText else colors.secondaryText.copy(alpha = 0.35f)
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = selectedWeek.rangeLabel,
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = colors.primaryText,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    if (selectedWeek.weekIndex == weeks.lastIndex && progress.distanceDeltaPercent != null) {
                        val pct = progress.distanceDeltaPercent
                        val deltaColor = if (pct >= 0) colors.success else colors.warning
                        Text(
                            text = stringResource(
                                if (pct >= 0) R.string.progress_delta_pos_format else R.string.progress_delta_neg_format,
                                pct
                            ),
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = deltaColor,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    WeeklyHeadlineStat(
                        label = stringResource(R.string.progress_metric_distance),
                        value = formatKmCompact(selectedWeek.distanceMeters),
                        modifier = Modifier.weight(1f)
                    )
                    WeeklyHeadlineStat(
                        label = stringResource(R.string.progress_metric_time),
                        value = formatShortDuration(selectedWeek.durationMs),
                        modifier = Modifier.weight(1f)
                    )
                    WeeklyHeadlineStat(
                        label = stringResource(R.string.progress_metric_elev),
                        value = stringResource(R.string.progress_elev_meters_format, selectedWeek.elevationGainMeters),
                        modifier = Modifier.weight(1f)
                    )
                    WeeklyHeadlineStat(
                        label = stringResource(R.string.progress_metric_calories),
                        value = "${selectedWeek.caloriesKcal}",
                        modifier = Modifier.weight(0.9f)
                    )
                }
            }

            Text(
                text = stringResource(R.string.stats_past_12_weeks),
                style = MaterialTheme.typography.labelMedium.copy(
                    color = colors.secondaryText,
                    fontWeight = FontWeight.Medium
                )
            )

            // Interactive 12-week line + track accent dot chart
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(112.dp)
                        .pointerInput(weeks.size) {
                            detectTapGestures { tapOffset ->
                                val step = size.width.toFloat() / max(weeks.size - 1, 1)
                                val tapped = (tapOffset.x / step + 0.5f).toInt().coerceIn(0, weeks.lastIndex)
                                onSelectWeekIdx(tapped)
                            }
                        }
                ) {
                    val gridColor = colors.divider
                    val cursorColor = if (colors.isDark) Color.White else colors.primaryText
                    val cardBg = colors.cardBackground
                    val seriesAccent = colors.brandAccent
                    Canvas(modifier = Modifier.matchParentSize()) {
                        val topPad = 10.dp.toPx()
                        val bottomPad = 14.dp.toPx()
                        val chartH = (size.height - topPad - bottomPad).coerceAtLeast(24f)
                        val sidePad = 10.dp.toPx()
                        val usableW = (size.width - sidePad * 2f).coerceAtLeast(20f)
                        val stepX = usableW / max(weeks.size - 1, 1)

                        // Horizontal reference grid lines (top, mid, zero)
                        listOf(0f, 0.5f, 1f).forEach { frac ->
                            val y = topPad + chartH * frac
                            drawLine(
                                color = gridColor.copy(alpha = if (frac == 1f) 0.85f else 0.5f),
                                start = Offset(0f, y),
                                end = Offset(size.width, y),
                                strokeWidth = 1.dp.toPx()
                            )
                        }

                        val points = weeks.mapIndexed { idx, w ->
                            val km = w.distanceMeters / 1000.0
                            val norm = (km / axisMaxKm).toFloat().coerceIn(0f, 1f)
                            Offset(
                                x = sidePad + idx * stepX,
                                y = topPad + chartH * (1f - norm)
                            )
                        }

                        // Vertical selection indicator bar
                        val selectedPt = points[safeIdx]
                        drawLine(
                            color = cursorColor.copy(alpha = 0.85f),
                            start = Offset(selectedPt.x, topPad - 4.dp.toPx()),
                            end = Offset(selectedPt.x, topPad + chartH + 4.dp.toPx()),
                            strokeWidth = 2.dp.toPx()
                        )

                        // Soft gradient fill below curve + line path
                        if (points.size >= 2) {
                            val linePath = Path().apply {
                                moveTo(points.first().x, points.first().y)
                                for (i in 1 until points.size) lineTo(points[i].x, points[i].y)
                            }
                            val areaPath = Path().apply {
                                addPath(linePath)
                                lineTo(points.last().x, topPad + chartH)
                                lineTo(points.first().x, topPad + chartH)
                                close()
                            }
                            drawPath(
                                path = areaPath,
                                brush = Brush.verticalGradient(
                                    colors = listOf(seriesAccent.copy(alpha = 0.24f), Color.Transparent),
                                    startY = topPad,
                                    endY = topPad + chartH
                                )
                            )
                            drawPath(
                                path = linePath,
                                color = seriesAccent,
                                style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                            )
                        }

                        // Week data dots
                        points.forEachIndexed { idx, pt ->
                            val isSel = idx == safeIdx
                            if (isSel) {
                                drawCircle(
                                    color = seriesAccent,
                                    radius = 6.dp.toPx(),
                                    center = pt
                                )
                                drawCircle(
                                    color = cursorColor,
                                    radius = 3.dp.toPx(),
                                    center = pt
                                )
                            } else {
                                drawCircle(
                                    color = cardBg,
                                    radius = 4.2.dp.toPx(),
                                    center = pt
                                )
                                drawCircle(
                                    color = seriesAccent,
                                    radius = 4.2.dp.toPx(),
                                    center = pt,
                                    style = Stroke(width = 2.dp.toPx())
                                )
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .width(46.dp)
                        .height(112.dp)
                        .padding(start = 6.dp, top = 4.dp, bottom = 8.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.End
                ) {
                    Text(
                        text = stringResource(R.string.progress_axis_km_format, axisMaxKm.toInt()),
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = colors.secondaryText,
                            fontSize = 10.sp
                        )
                    )
                    Text(
                        text = if (axisMidKm % 1.0 == 0.0) {
                            stringResource(R.string.progress_axis_km_format, axisMidKm.toInt())
                        } else {
                            stringResource(R.string.widget_preview_km_format, axisMidKm)
                        },
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = colors.secondaryText,
                            fontSize = 10.sp
                        )
                    )
                    Text(
                        text = stringResource(R.string.progress_axis_zero_km),
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = colors.secondaryText,
                            fontSize = 10.sp
                        )
                    )
                }
            }

            // Month axis ticks below chart
            val monthLabels = remember(weeks) {
                weeks.mapNotNull { it.monthTag }.distinct().takeLast(3)
            }
            if (monthLabels.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(end = 46.dp, start = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    monthLabels.forEach { m ->
                        Text(
                            text = m,
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = colors.secondaryText,
                                fontSize = 10.sp,
                                letterSpacing = 0.8.sp
                            )
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WeeklyHeadlineStat(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val colors = LocalAthletimerColors.current
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                color = colors.secondaryText,
                fontSize = 10.5.sp
            ),
            maxLines = 1
        )
        Text(
            text = value,
            style = TextStyle(
                fontFamily = BebasNeueFontFamily,
                fontSize = 21.sp,
                fontFeatureSettings = "tnum",
                color = colors.primaryText
            ),
            maxLines = 1
        )
    }
}

@Composable
fun WeeklyStreakCalendarCard(
    progress: RunningProgressSummary,
    modifier: Modifier = Modifier
) {
    val colors = LocalAthletimerColors.current
    val weeks = progress.weeklyStreakCount
    val hasStreak = weeks > 0

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("stats_weekly_streak_card"),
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
                    text = stringResource(R.string.stats_streak_title),
                    style = MaterialTheme.typography.titleMedium.copy(
                        color = colors.primaryText,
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
                            color = if (hasStreak) WidgetBurgundyCellBg else colors.background,
                            modifier = Modifier
                                .padding(top = 12.dp)
                                .size(26.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "$weeks",
                                    style = TextStyle(
                                        fontFamily = BebasNeueFontFamily,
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
    val colors = LocalAthletimerColors.current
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

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("stats_training_log_card"),
        shape = RoundedCornerShape(22.dp),
        color = colors.cardBackground,
        border = BorderStroke(1.dp, colors.divider)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(R.string.stats_training_log_title),
                style = MaterialTheme.typography.titleMedium.copy(
                    color = colors.primaryText,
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
                HorizontalDivider(color = colors.divider.copy(alpha = 0.5f))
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
    val colors = LocalAthletimerColors.current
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
                            lineHeight = 10.sp,
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = Color.White,
                                fontSize = 8.5.sp,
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

private fun formatKmCompact(meters: Long): String {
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

private fun formatShortDuration(ms: Long): String {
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
