package com.virgees.deltarun.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.virgees.deltarun.R
import com.virgees.deltarun.domain.model.RunningProgressSummary
import com.virgees.deltarun.ui.theme.SoraFontFamily
import com.virgees.deltarun.ui.theme.LocalDeltaRunColors
import kotlin.math.ceil
import kotlin.math.max

@Composable
fun RunningProgress12WeekCard(
    progress: RunningProgressSummary,
    selectedWeekIdx: Int,
    onSelectWeekIdx: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalDeltaRunColors.current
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

    ReferenceModalCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("stats_running_progress_12w_card"),
        shape = RoundedCornerShape(24.dp)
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
                    shape = CircleShape,
                    color = if (colors.isDark) ReferenceBadgeBgDark else colors.brandAccent.copy(alpha = 0.13f),
                    border = BorderStroke(1.dp, if (colors.isDark) ReferenceBadgeBorderDark else colors.brandAccent.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.DirectionsRun,
                            contentDescription = null,
                            tint = if (colors.isDark) ReferenceRoseAccent else colors.brandAccent,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = stringResource(R.string.stats_progress_run_badge).uppercase(),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = com.virgees.deltarun.ui.theme.RobotoCondensedFontFamily,
                                letterSpacing = 0.6.sp,
                                color = if (colors.isDark) ReferenceRoseAccent else colors.brandAccent,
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
                    val chartReveal = remember { Animatable(0f) }
                    LaunchedEffect(weeks.size) {
                        chartReveal.snapTo(0f)
                        chartReveal.animateTo(
                            targetValue = 1f,
                            animationSpec = tween(durationMillis = 680, easing = FastOutSlowInEasing)
                        )
                    }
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

                        // Soft gradient fill below curve + line path with animated reveal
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
                            clipRect(right = size.width * chartReveal.value) {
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
    val colors = LocalDeltaRunColors.current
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
                fontFamily = com.virgees.deltarun.ui.theme.SoraFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
                fontFeatureSettings = "tnum",
                color = colors.primaryText
            ),
            maxLines = 1
        )
    }
}
