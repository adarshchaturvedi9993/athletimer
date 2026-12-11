package com.luckydev.athletimer.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayCircleFilled
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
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
import com.luckydev.athletimer.ads.AdLoadStatus
import com.luckydev.athletimer.domain.model.SprintDistance
import com.luckydev.athletimer.domain.model.StopwatchSession
import com.luckydev.athletimer.ui.theme.AthletimerGoldPeak
import com.luckydev.athletimer.ui.theme.BebasNeueFontFamily
import com.luckydev.athletimer.ui.theme.LocalAthletimerColors
import com.luckydev.athletimer.util.TimeFormatter
import java.util.Locale
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sqrt

data class TrendBarPoint(
    val label: String,
    val speedKmh: Float,
    val normalized: Float
)

data class RacePrediction(
    val distanceLabel: String,
    val distanceMeters: Int,
    val predictedMs: Long,
    val paceSecPerKm: Int
)

data class AthleteAnalyticsSummary(
    val totalSessions: Int = 0,
    val weeklySessions: Int = 0,
    val totalDistanceMeters: Long = 0L,
    val weeklyDistanceMeters: Long = 0L,
    val totalCaloriesKcal: Int = 0,
    val consistencyScore: Int = 0,
    val peakSpeedKmh: Float = 0f,
    val estimatedVo2Max: Int = 0,
    val fitnessTier: String = "BASELINE READY",
    val recoveryHoursRecommended: Int = 12,
    val trendBars: List<TrendBarPoint> = emptyList(),
    val racePredictions: List<RacePrediction> = emptyList(),
    val speed100Mps: Double? = null,
    val split200Per100Sec: Double? = null,
    val split400Per100Sec: Double? = null
)

object AthleteAnalyticsCalculator {

    private const val WEEK_MS = 7L * 24L * 3_600_000L

    fun compute(
        sessions: List<StopwatchSession>,
        best100m: StopwatchSession?,
        best200m: StopwatchSession?,
        best400m: StopwatchSession?,
        nowMs: Long = System.currentTimeMillis()
    ): AthleteAnalyticsSummary {
        if (sessions.isEmpty()) {
            return AthleteAnalyticsSummary()
        }

        val weeklyCutOff = nowMs - WEEK_MS
        val weeklyList = sessions.filter { it.sessionTimestamp >= weeklyCutOff }

        fun sessionDistanceMeters(s: StopwatchSession): Int = when (s.distance) {
            SprintDistance.D100M -> 100
            SprintDistance.D200M -> 200
            SprintDistance.D400M -> 400
            SprintDistance.CUSTOM -> if (s.distanceMeters > 0) s.distanceMeters else s.targetMeters
            SprintDistance.LONG_RUN -> s.distanceMeters
        }

        fun sessionSpeedKmh(s: StopwatchSession): Float {
            if (s.topSpeedKmh > 0.5f) return s.topSpeedKmh
            val meters = sessionDistanceMeters(s)
            val sec = s.elapsedTimeMs / 1000.0
            return if (meters > 0 && sec > 0.4) {
                ((meters / sec) * 3.6).toFloat().coerceIn(1f, 45f)
            } else {
                0f
            }
        }

        val totalMeters = sessions.sumOf { sessionDistanceMeters(it).toLong() }
        val weeklyMeters = weeklyList.sumOf { sessionDistanceMeters(it).toLong() }
        val totalCalories = sessions.sumOf {
            if (it.caloriesKcal > 0) it.caloriesKcal else (sessionDistanceMeters(it) * 0.065).roundToInt()
        }

        val speeds = sessions.map(::sessionSpeedKmh).filter { it > 0.5f }
        val peakSpeed = speeds.maxOrNull() ?: 0f

        val consistency = if (speeds.size <= 1) {
            100
        } else {
            val mean = speeds.average()
            val variance = speeds.sumOf { (it - mean) * (it - mean) } / speeds.size
            val cv = (sqrt(variance) / mean).coerceIn(0.0, 0.8)
            (100.0 - cv * 110.0).roundToInt().coerceIn(42, 99)
        }

        // VO2max approximation using Cooper/Daniels style speed reserve
        val enduranceSpeedMpm = sessions
            .filter { sessionDistanceMeters(it) >= 400 && it.elapsedTimeMs >= 30_000L }
            .maxOfOrNull { s ->
                val meters = sessionDistanceMeters(s)
                meters / (s.elapsedTimeMs / 60_000.0)
            } ?: (peakSpeed * 1000.0 / 60.0 * 0.72)

        val vo2 = if (enduranceSpeedMpm > 40.0) {
            (enduranceSpeedMpm * 0.2 + 3.5).roundToInt().coerceIn(28, 82)
        } else {
            0
        }

        val tier = when {
            peakSpeed >= 29f && totalMeters >= 3000 -> "ELITE HYBRID"
            peakSpeed >= 27f -> "SPRINT EXPLOSIVE"
            weeklyMeters >= 10_000L -> "ROAD ENDURANCE"
            sessions.size >= 5 -> "TRACK ALL-ROUNDER"
            else -> "RISING ATHLETE"
        }

        val recent = sessions.sortedBy { it.sessionTimestamp }.takeLast(7)
        val recentMaxSpeed = recent.maxOfOrNull(::sessionSpeedKmh)?.coerceAtLeast(1f) ?: 1f
        val trendBars = recent.map { s ->
            val spd = sessionSpeedKmh(s)
            TrendBarPoint(
                label = if (s.distance == SprintDistance.CUSTOM) "C${s.targetMeters}" else s.distance.code,
                speedKmh = spd,
                normalized = (spd / recentMaxSpeed).coerceIn(0.18f, 1f)
            )
        }

        // Anchor Riegel predictor on best valid run (>= 100m & >= 6s)
        val anchor = listOfNotNull(best400m, best200m, best100m).firstOrNull {
            it.elapsedTimeMs >= 6_000L
        } ?: sessions.firstOrNull { sessionDistanceMeters(it) >= 100 && it.elapsedTimeMs >= 6_000L }

        val predictions = if (anchor != null) {
            val d1 = sessionDistanceMeters(anchor).toDouble().coerceAtLeast(100.0)
            val t1 = anchor.elapsedTimeMs.toDouble()
            listOf(
                "100M" to 100,
                "200M" to 200,
                "400M" to 400,
                "800M" to 800,
                "1500M" to 1500,
                "5K" to 5000
            ).map { (label, d2) ->
                val t2Ms = (t1 * (d2 / d1).pow(1.06)).toLong().coerceAtLeast(1_000L)
                val pace = ((t2Ms / 1000.0) * (1000.0 / d2)).roundToInt().coerceIn(60, 1800)
                RacePrediction(label, d2, t2Ms, pace)
            }
        } else {
            emptyList()
        }

        val recoveryHours = when {
            weeklyMeters >= 20_000L -> 36
            weeklyMeters >= 8_000L -> 24
            else -> 12
        }

        return AthleteAnalyticsSummary(
            totalSessions = sessions.size,
            weeklySessions = weeklyList.size,
            totalDistanceMeters = totalMeters,
            weeklyDistanceMeters = weeklyMeters,
            totalCaloriesKcal = totalCalories,
            consistencyScore = consistency,
            peakSpeedKmh = peakSpeed,
            estimatedVo2Max = vo2,
            fitnessTier = tier,
            recoveryHoursRecommended = recoveryHours,
            trendBars = trendBars,
            racePredictions = predictions,
            speed100Mps = best100m?.takeIf { it.elapsedTimeMs > 0 }?.let { 100.0 / (it.elapsedTimeMs / 1000.0) },
            split200Per100Sec = best200m?.takeIf { it.elapsedTimeMs > 0 }?.let { it.elapsedTimeMs / 2000.0 },
            split400Per100Sec = best400m?.takeIf { it.elapsedTimeMs > 0 }?.let { it.elapsedTimeMs / 4000.0 }
        )
    }
}

@Composable
fun ProAnalyticsCard(
    proInsightsUnlocked: Boolean,
    sessions: List<StopwatchSession>,
    best100m: StopwatchSession?,
    best200m: StopwatchSession?,
    best400m: StopwatchSession?,
    hasSessions: Boolean,
    rewardedAdStatus: AdLoadStatus = AdLoadStatus.IDLE,
    isNetworkConnected: Boolean = true,
    onUnlockClick: () -> Unit,
    onExportCsvClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalAthletimerColors.current
    val primaryContentColor = if (colors.isDark) colors.background else Color.White
    val summary = remember(sessions, best100m, best200m, best400m) {
        AthleteAnalyticsCalculator.compute(sessions, best100m, best200m, best400m)
    }
    var selectedTab by remember { mutableIntStateOf(0) }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("pro_split_insights_card"),
        shape = RoundedCornerShape(18.dp),
        color = colors.cardBackground,
        border = BorderStroke(
            width = if (proInsightsUnlocked) 1.5.dp else 1.dp,
            color = if (proInsightsUnlocked) colors.accent.copy(alpha = 0.6f) else colors.divider
        )
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            colors.accent.copy(alpha = if (proInsightsUnlocked) 0.11f else 0.06f),
                            Color.Transparent
                        )
                    )
                )
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = if (proInsightsUnlocked) Icons.Filled.Verified else Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = colors.accent,
                        modifier = Modifier.size(18.dp)
                    )
                    Column {
                        Text(
                            text = stringResource(R.string.analytics_studio_title),
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = colors.secondaryAccent,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.2.sp
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (proInsightsUnlocked) {
                                stringResource(
                                    R.string.pro_subtitle_analyzed_format,
                                    summary.fitnessTier,
                                    summary.totalSessions
                                )
                            } else {
                                stringResource(R.string.pro_subtitle_locked)
                            },
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = colors.secondaryText,
                                fontSize = 10.sp
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (proInsightsUnlocked && hasSessions) {
                    OutlinedButton(
                        onClick = onExportCsvClick,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.6f)),
                        modifier = Modifier.testTag("export_csv_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Download,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.reward_export_share_cta),
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = colors.accent,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                } else if (!proInsightsUnlocked) {
                    val statusLabel = when {
                        !isNetworkConnected -> stringResource(R.string.ad_status_offline)
                        rewardedAdStatus == AdLoadStatus.READY -> stringResource(R.string.ad_status_ready)
                        rewardedAdStatus == AdLoadStatus.LOADING -> stringResource(R.string.ad_status_loading)
                        rewardedAdStatus == AdLoadStatus.UNAVAILABLE -> stringResource(R.string.ad_status_retry)
                        else -> stringResource(R.string.ad_status_loading)
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (rewardedAdStatus == AdLoadStatus.READY && isNetworkConnected) {
                            colors.accent.copy(alpha = 0.16f)
                        } else {
                            colors.background
                        },
                        border = BorderStroke(1.dp, colors.divider)
                    ) {
                        Text(
                            text = statusLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = if (rewardedAdStatus == AdLoadStatus.READY && isNetworkConnected) {
                                    if (colors.isDark) colors.accent else colors.primaryText
                                } else {
                                    colors.secondaryText
                                },
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 10.sp
                            ),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            if (!proInsightsUnlocked) {
                // High-value Teaser Preview so users want to watch the rewarded ad to unlock it
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LockedTeaserTile(
                        icon = Icons.Filled.Speed,
                        label = stringResource(R.string.pro_label_consistency),
                        maskedValue = if (hasSessions) {
                            stringResource(R.string.percent_format, summary.consistencyScore)
                        } else {
                            stringResource(R.string.pro_empty_percent)
                        },
                        modifier = Modifier.weight(1f)
                    )
                    LockedTeaserTile(
                        icon = Icons.Filled.ShowChart,
                        label = stringResource(R.string.pro_label_5k_predict),
                        maskedValue = summary.racePredictions.lastOrNull()?.let {
                            TimeFormatter.formatDurationCompact(it.predictedMs)
                        } ?: stringResource(R.string.empty_pace_placeholder),
                        modifier = Modifier.weight(1f)
                    )
                    LockedTeaserTile(
                        icon = Icons.Filled.Bolt,
                        label = stringResource(R.string.pro_label_peak_speed),
                        maskedValue = if (summary.peakSpeedKmh > 0f) {
                            TimeFormatter.formatSpeedKmh(summary.peakSpeedKmh)
                        } else {
                            stringResource(R.string.pro_empty_speed_kmh)
                        },
                        modifier = Modifier.weight(1f)
                    )
                }

                Text(
                    text = stringResource(R.string.analytics_studio_locked_desc),
                    style = MaterialTheme.typography.bodySmall.copy(color = colors.secondaryText)
                )

                val ctaLabel = when {
                    !isNetworkConnected -> stringResource(R.string.ad_status_offline)
                    rewardedAdStatus == AdLoadStatus.LOADING -> stringResource(R.string.ad_status_loading)
                    rewardedAdStatus == AdLoadStatus.UNAVAILABLE -> stringResource(R.string.ad_status_retry)
                    else -> stringResource(R.string.analytics_studio_unlock_cta)
                }
                Button(
                    onClick = onUnlockClick,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accent,
                        contentColor = primaryContentColor
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("unlock_pro_insights_button")
                ) {
                    if (rewardedAdStatus == AdLoadStatus.LOADING && isNetworkConnected) {
                        CircularProgressIndicator(
                            color = primaryContentColor,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    } else {
                        Icon(
                            imageVector = Icons.Filled.PlayCircleFilled,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(
                        text = ctaLabel,
                        fontWeight = FontWeight.Bold
                    )
                }
            } else {
                // Unlocked 3-Tab Pro Analytics Studio
                val tabs = listOf(
                    stringResource(R.string.pro_tab_overview),
                    stringResource(R.string.pro_tab_predictor),
                    stringResource(R.string.pro_tab_splits)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.background)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    tabs.forEachIndexed { idx, title ->
                        val active = selectedTab == idx
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(9.dp))
                                .background(if (active) colors.accent else Color.Transparent)
                                .clickable { selectedTab = idx }
                                .padding(vertical = 7.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = when {
                                        active && colors.isDark -> colors.background
                                        active -> Color.White
                                        else -> colors.secondaryText
                                    },
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.8.sp
                                )
                            )
                        }
                    }
                }

                if (!hasSessions) {
                    Text(
                        text = stringResource(R.string.pro_overview_empty),
                        style = MaterialTheme.typography.bodyMedium.copy(color = colors.secondaryText)
                    )
                } else {
                    when (selectedTab) {
                        0 -> AnalyticsOverviewTab(summary = summary)
                        1 -> AnalyticsPredictorTab(summary = summary)
                        else -> AnalyticsSplitsTab(summary = summary)
                    }
                }
            }
        }
    }
}

@Composable
private fun LockedTeaserTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    maskedValue: String,
    modifier: Modifier = Modifier
) {
    val colors = LocalAthletimerColors.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = colors.background,
        border = BorderStroke(1.dp, colors.divider)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 9.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(10.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = colors.secondaryText,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1
                )
            }
            Text(
                text = stringResource(R.string.pro_locked_masked_format, maskedValue).take(7),
                style = TextStyle(
                    fontFamily = BebasNeueFontFamily,
                    fontSize = 18.sp,
                    color = colors.primaryText.copy(alpha = 0.48f),
                    letterSpacing = 0.8.sp
                ),
                maxLines = 1
            )
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.secondaryAccent.copy(alpha = 0.65f),
                modifier = Modifier.size(13.dp)
            )
        }
    }
}

@Composable
private fun AnalyticsOverviewTab(summary: AthleteAnalyticsSummary) {
    val colors = LocalAthletimerColors.current
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AnalyticsStatPill(
                label = stringResource(R.string.pro_label_consistency),
                value = stringResource(R.string.percent_format, summary.consistencyScore),
                accent = true,
                modifier = Modifier.weight(1f)
            )
            AnalyticsStatPill(
                label = stringResource(R.string.pro_label_peak_speed),
                value = TimeFormatter.formatSpeedKmh(summary.peakSpeedKmh),
                accent = false,
                modifier = Modifier.weight(1f)
            )
            AnalyticsStatPill(
                label = stringResource(R.string.pro_label_vo2max),
                value = if (summary.estimatedVo2Max > 0) {
                    summary.estimatedVo2Max.toString()
                } else {
                    stringResource(R.string.dash_placeholder)
                },
                accent = false,
                modifier = Modifier.weight(1f)
            )
        }

        if (summary.trendBars.isNotEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = colors.background,
                border = BorderStroke(1.dp, colors.divider)
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.pro_speed_form_title),
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = colors.secondaryAccent,
                                fontWeight = FontWeight.Bold,
                                fontSize = 9.5.sp
                            )
                        )
                        Text(
                            text = stringResource(
                                R.string.pro_7d_volume_format,
                                TimeFormatter.formatKilometers(summary.weeklyDistanceMeters.toInt())
                            ),
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = colors.secondaryText,
                                fontSize = 9.5.sp
                            )
                        )
                    }

                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(74.dp)
                    ) {
                        val bars = summary.trendBars
                        val count = bars.size.coerceAtLeast(1)
                        val slotW = size.width / count
                        val barW = (slotW * 0.46f).coerceAtMost(28.dp.toPx())
                        val maxBarH = size.height - 14.dp.toPx()

                        val linePath = Path()
                        bars.forEachIndexed { i, bar ->
                            val cx = slotW * i + slotW * 0.5f
                            val barH = (maxBarH * bar.normalized).coerceAtLeast(6.dp.toPx())
                            val top = size.height - barH - 4.dp.toPx()
                            drawRoundRect(
                                brush = Brush.verticalGradient(
                                    colors = listOf(colors.accent, colors.maroonSurface)
                                ),
                                topLeft = Offset(cx - barW * 0.5f, top),
                                size = Size(barW, barH),
                                cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
                            )
                            val dotPt = Offset(cx, top)
                            if (i == 0) linePath.moveTo(dotPt.x, dotPt.y) else linePath.lineTo(dotPt.x, dotPt.y)
                        }

                        if (bars.size >= 2) {
                            drawPath(
                                path = linePath,
                                color = AthletimerGoldPeak,
                                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        summary.trendBars.forEach { bar ->
                            Text(
                                text = bar.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = colors.secondaryText,
                                    fontSize = 8.5.sp
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AnalyticsPredictorTab(summary: AthleteAnalyticsSummary) {
    val colors = LocalAthletimerColors.current
    if (summary.racePredictions.isEmpty()) {
        Text(
            text = stringResource(R.string.pro_predictor_empty),
            style = MaterialTheme.typography.bodyMedium.copy(color = colors.secondaryText)
        )
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        summary.racePredictions.chunked(3).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rowItems.forEach { pred ->
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        color = colors.background,
                        border = BorderStroke(1.dp, colors.divider)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = pred.distanceLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = colors.secondaryAccent,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 9.5.sp
                                )
                            )
                            Text(
                                text = TimeFormatter.formatDurationCompact(pred.predictedMs),
                                style = TextStyle(
                                    fontFamily = BebasNeueFontFamily,
                                    fontSize = 19.sp,
                                    color = colors.primaryText
                                )
                            )
                            Text(
                                text = stringResource(
                                    R.string.pace_per_km_format,
                                    TimeFormatter.formatPace(pred.paceSecPerKm)
                                ),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = colors.secondaryText,
                                    fontSize = 9.sp
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AnalyticsSplitsTab(summary: AthleteAnalyticsSummary) {
    val colors = LocalAthletimerColors.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AnalyticsStatPill(
                label = stringResource(R.string.pro_split_100m_pace),
                value = summary.speed100Mps?.let {
                    stringResource(R.string.pro_speed_mps_format, it)
                } ?: stringResource(R.string.dash_placeholder),
                accent = summary.speed100Mps != null,
                modifier = Modifier.weight(1f)
            )
            AnalyticsStatPill(
                label = stringResource(R.string.pro_split_200m_per_100m),
                value = summary.split200Per100Sec?.let {
                    stringResource(R.string.pro_split_sec_format, it)
                } ?: stringResource(R.string.dash_placeholder),
                accent = false,
                modifier = Modifier.weight(1f)
            )
            AnalyticsStatPill(
                label = stringResource(R.string.pro_split_400m_per_100m),
                value = summary.split400Per100Sec?.let {
                    stringResource(R.string.pro_split_sec_format, it)
                } ?: stringResource(R.string.dash_placeholder),
                accent = false,
                modifier = Modifier.weight(1f)
            )
        }
        HorizontalDivider(color = colors.divider)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(
                    R.string.pro_lifetime_format,
                    TimeFormatter.formatKilometers(summary.totalDistanceMeters.toInt()),
                    summary.totalCaloriesKcal
                ),
                style = MaterialTheme.typography.labelSmall.copy(color = colors.secondaryText)
            )
            Text(
                text = stringResource(R.string.pro_recovery_format, summary.recoveryHoursRecommended),
                style = MaterialTheme.typography.labelSmall.copy(
                    color = colors.accent,
                    fontWeight = FontWeight.Bold
                )
            )
        }
    }
}

@Composable
private fun AnalyticsStatPill(
    label: String,
    value: String,
    accent: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = LocalAthletimerColors.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = colors.background,
        border = BorderStroke(1.dp, if (accent) colors.accent.copy(alpha = 0.5f) else colors.divider)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    color = colors.secondaryText,
                    fontSize = 9.sp
                ),
                maxLines = 1
            )
            Text(
                text = value,
                style = TextStyle(
                    fontFamily = BebasNeueFontFamily,
                    fontSize = 18.sp,
                    letterSpacing = 0.8.sp,
                    color = if (accent && colors.isDark) colors.accent else colors.primaryText
                ),
                maxLines = 1
            )
        }
    }
}
