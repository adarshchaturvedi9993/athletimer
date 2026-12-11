package com.luckydev.athletimer.ui.components

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.luckydev.athletimer.R
import com.luckydev.athletimer.ads.AdLoadStatus
import com.luckydev.athletimer.ads.AdsUiState
import com.luckydev.athletimer.ui.theme.BebasNeueFontFamily
import com.luckydev.athletimer.ui.theme.LocalAthletimerColors
import com.luckydev.athletimer.util.TimeFormatter
import com.luckydev.athletimer.widget.AthletimerWidgetCatalog
import com.luckydev.athletimer.widget.AthletimerWidgetSpec
import com.luckydev.athletimer.widget.WidgetTelemetrySnapshot
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun StudioGroupHeader(
    title: String,
    trailingBadge: String? = null
) {
    val colors = LocalAthletimerColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium.copy(
                color = colors.secondaryAccent,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.2.sp
            )
        )
        if (trailingBadge != null) {
            Surface(
                color = colors.accent.copy(alpha = 0.14f),
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.32f))
            ) {
                Text(
                    text = trailingBadge,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = if (colors.isDark) colors.accent else colors.primaryText,
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.5.sp,
                        letterSpacing = 0.6.sp
                    ),
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }
    }
}

@Composable
fun WeeklyGoalFreeWidgetItem(
    snapshot: WidgetTelemetrySnapshot? = null,
    onPinClick: () -> Unit
) {
    val spec = AthletimerWidgetCatalog.findById(AthletimerWidgetCatalog.ID_WEEKLY_GOAL) ?: return
    val colors = LocalAthletimerColors.current
    val progress = snapshot?.dashboard?.runningProgress
    val runsDone = progress?.weeklyRunsCompleted ?: 0
    val runsGoal = progress?.weeklyRunsGoal ?: snapshot?.settings?.weeklyRunsGoal ?: 4
    val kmDone = (progress?.weeklyDistanceMeters ?: 0) / 1000.0
    val kmGoal = (progress?.weeklyDistanceGoalMeters ?: snapshot?.settings?.weeklyDistanceGoalMeters ?: 20_000) / 1000.0
    val pctFloat = (progress?.weeklyDistanceProgress ?: 0f).coerceIn(0f, 1f)
    val pctInt = (pctFloat * 100f).roundToInt().coerceIn(0, 100)
    val days = progress?.currentWeek?.dailyEntries.orEmpty()
    val activeDays = BooleanArray(7) { i ->
        val entry = days.getOrNull(i)
        (entry?.runsCount ?: 0) > 0 || (entry?.distanceMeters ?: 0) >= 500
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onPinClick)
            .testTag(spec.testTag),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        WideCreamWidgetMiniPreview(
            title = "WEEKLY GOAL",
            subtitle = "$runsDone/$runsGoal RUNS THIS WEEK",
            heroValue = String.format(Locale.US, "%.1f km", kmDone),
            heroTarget = String.format(Locale.US, "/ %.1f km target", kmGoal),
            badge = "$pctInt%",
            progressFraction = pctFloat,
            actionText = "RUN",
            showDays = true,
            activeDays = activeDays
        )

        WidgetCatalogFooterRow(
            title = stringResource(spec.titleRes),
            subtitle = stringResource(spec.descriptionRes),
            sizeLabel = stringResource(R.string.widget_size_4x2),
            tierBadge = stringResource(R.string.widget_free_badge),
            isTierUnlocked = true,
            isFree = true,
            ctaLabel = stringResource(R.string.widget_pin_cta),
            onActionClick = onPinClick,
            buttonTestTag = "${spec.testTag}_pin",
            accentColor = colors.accent
        )
    }
}

@Composable
fun ProWidgetsCatalogList(
    snapshot: WidgetTelemetrySnapshot? = null,
    unlockedProWidgetIds: Set<String>,
    adsUiState: AdsUiState,
    onWatchAdToUnlock: (AthletimerWidgetSpec) -> Unit,
    onPinWidget: (AthletimerWidgetSpec) -> Unit
) {
    val colors = LocalAthletimerColors.current
    val proWidgets = AthletimerWidgetCatalog.proWidgets
    val unlockedCount = proWidgets.count { unlockedProWidgetIds.contains(it.id) }

    StudioGroupHeader(
        title = stringResource(R.string.widget_studio_pro_group),
        trailingBadge = "$unlockedCount/${proWidgets.size}"
    )

    proWidgets.forEachIndexed { index, spec ->
        val isUnlocked = unlockedProWidgetIds.contains(spec.id)
        val ctaLabel = when {
            isUnlocked -> stringResource(R.string.widget_pin_cta)
            !adsUiState.isNetworkConnected -> stringResource(R.string.ad_status_offline)
            adsUiState.rewardedStatus == AdLoadStatus.LOADING -> stringResource(R.string.ad_status_loading)
            adsUiState.rewardedStatus == AdLoadStatus.UNAVAILABLE -> stringResource(R.string.ad_status_retry)
            else -> stringResource(R.string.widget_unlock_cta)
        }
        val onClickAction: () -> Unit = {
            if (isUnlocked) onPinWidget(spec) else onWatchAdToUnlock(spec)
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .clickable(onClick = onClickAction)
                .testTag(spec.testTag),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ProWidgetMiniPreview(specId = spec.id, snapshot = snapshot)

            WidgetCatalogFooterRow(
                title = stringResource(spec.titleRes),
                subtitle = stringResource(spec.descriptionRes),
                sizeLabel = stringResource(
                    if (spec.isCompact2x2) R.string.widget_size_2x2 else R.string.widget_size_4x2
                ),
                tierBadge = stringResource(
                    if (isUnlocked) R.string.widget_unlocked_badge else R.string.widget_locked_badge
                ),
                isTierUnlocked = isUnlocked,
                isFree = false,
                ctaLabel = ctaLabel,
                onActionClick = onClickAction,
                buttonTestTag = "${spec.testTag}_cta",
                accentColor = colors.accent
            )
        }

        if (index < proWidgets.lastIndex) {
            HorizontalDivider(
                color = colors.divider,
                modifier = Modifier.padding(vertical = 14.dp)
            )
        }
    }
}

@Composable
private fun WidgetCatalogFooterRow(
    title: String,
    subtitle: String,
    sizeLabel: String,
    tierBadge: String,
    isTierUnlocked: Boolean,
    isFree: Boolean,
    ctaLabel: String,
    onActionClick: () -> Unit,
    buttonTestTag: String,
    accentColor: Color
) {
    val colors = LocalAthletimerColors.current
    val badgeBg = when {
        isFree -> Color(0xFF1E9E63).copy(alpha = 0.14f)
        isTierUnlocked -> Color(0xFF1E9E63).copy(alpha = 0.16f)
        else -> accentColor.copy(alpha = 0.14f)
    }
    val badgeStroke = when {
        isFree || isTierUnlocked -> Color(0xFF1E9E63).copy(alpha = 0.42f)
        else -> accentColor.copy(alpha = 0.38f)
    }
    val badgeTextColor = when {
        isFree || isTierUnlocked -> if (colors.isDark) Color(0xFF5FE3A1) else Color(0xFF157F4D)
        else -> if (colors.isDark) accentColor else colors.primaryText
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(color = colors.primaryText),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Surface(
                    color = colors.background,
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, colors.divider)
                ) {
                    Text(
                        text = sizeLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = colors.secondaryText,
                            fontWeight = FontWeight.Bold,
                            fontSize = 8.5.sp,
                            letterSpacing = 0.5.sp
                        ),
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                    )
                }
                Surface(
                    color = badgeBg,
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, badgeStroke)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        if (!isFree) {
                            Icon(
                                imageVector = if (isTierUnlocked) Icons.Filled.CheckCircle else Icons.Filled.Lock,
                                contentDescription = null,
                                tint = badgeTextColor,
                                modifier = Modifier.size(9.dp)
                            )
                        }
                        Text(
                            text = tierBadge,
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = badgeTextColor,
                                fontWeight = FontWeight.Bold,
                                fontSize = 8.5.sp,
                                letterSpacing = 0.5.sp
                            )
                        )
                    }
                }
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium.copy(color = colors.secondaryText),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.width(10.dp))

        if (isTierUnlocked) {
            OutlinedButton(
                onClick = onActionClick,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.6f)),
                modifier = Modifier.testTag(buttonTestTag)
            ) {
                Icon(
                    imageVector = Icons.Filled.AddCircleOutline,
                    contentDescription = "$ctaLabel $title",
                    tint = accentColor,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = ctaLabel,
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = accentColor,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
        } else {
            Button(
                onClick = onActionClick,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = accentColor,
                    contentColor = if (colors.isDark) colors.background else Color.White
                ),
                modifier = Modifier.testTag(buttonTestTag)
            ) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = "$ctaLabel $title",
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(3.dp))
                Text(
                    text = ctaLabel,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Bold
                    )
                )
            }
        }
    }
}

@Composable
private fun ProWidgetMiniPreview(
    specId: String,
    snapshot: WidgetTelemetrySnapshot?
) {
    val dashboard = snapshot?.dashboard
    val rp = dashboard?.runningProgress
    val settings = snapshot?.settings
    val nf = NumberFormat.getIntegerInstance(Locale.US)

    when (specId) {
        AthletimerWidgetCatalog.ID_DAILY_STEPS -> {
            val steps = dashboard?.todaySteps ?: 0L
            val goal = settings?.dailyStepsGoal?.coerceAtLeast(1) ?: 10_000
            val prog = (dashboard?.stepsGoalProgress ?: 0f).coerceIn(0f, 1f)
            val pct = (prog * 100f).roundToInt().coerceIn(0, 100)
            CompactTelemetryMiniPreview(
                title = "DAILY STEPS",
                badge = "$pct%",
                eyebrow = "TODAY STEPS",
                value = nf.format(steps),
                subtitle = "of ${nf.format(goal)} goal",
                progress = prog,
                footer = "7D TOTAL: ${nf.format(dashboard?.periodSteps ?: 0L)}"
            )
        }
        AthletimerWidgetCatalog.ID_CALORIES_BURN -> {
            val kcal = dashboard?.todayCaloriesKcal ?: 0
            val goal = settings?.dailyCaloriesGoalKcal?.coerceAtLeast(1) ?: 500
            val prog = (dashboard?.caloriesGoalProgress ?: 0f).coerceIn(0f, 1f)
            val pct = (prog * 100f).roundToInt().coerceIn(0, 100)
            CompactTelemetryMiniPreview(
                title = "CALORIES BURN",
                badge = "$pct%",
                eyebrow = "TODAY KCAL",
                value = "$kcal",
                subtitle = "of $goal kcal goal",
                progress = prog,
                footer = "${dashboard?.todayActiveMinutes ?: 0} MIN ACTIVE · 7D ${dashboard?.periodCaloriesKcal ?: 0}"
            )
        }
        AthletimerWidgetCatalog.ID_RELATIVE_EFFORT -> {
            val effort = rp?.currentWeekEffort ?: 0
            val prev = rp?.previousWeekEffort ?: 0
            val delta = rp?.effortDeltaPercent
            val deltaStr = when {
                delta == null -> "WEEKLY LOAD"
                delta >= 0 -> "+$delta% vs last wk"
                else -> "$delta% vs last wk"
            }
            val prog = (effort / 200f).coerceIn(0f, 1f)
            CompactTelemetryMiniPreview(
                title = "RELATIVE EFFORT",
                badge = if (delta != null) "${if (delta >= 0) "+" else ""}$delta%" else "SCORE",
                eyebrow = "THIS WEEK",
                value = "$effort",
                subtitle = deltaStr,
                progress = prog,
                footer = "PREV WEEK: $prev EFFORT"
            )
        }
        AthletimerWidgetCatalog.ID_ELEVATION_CLIMB -> {
            val weekElev = dashboard?.periodElevationGainMeters ?: 0
            val todayElev = dashboard?.todayElevationGainMeters ?: 0
            val prog = (weekElev / 500f).coerceIn(0f, 1f)
            CompactTelemetryMiniPreview(
                title = "ELEVATION CLIMB",
                badge = "+$todayElev m",
                eyebrow = "7-DAY GAIN",
                value = "+$weekElev m",
                subtitle = "Today +$todayElev m climbed",
                progress = prog,
                footer = "${dashboard?.periodWorkoutsCount ?: 0} WORKOUTS IN 7D"
            )
        }
        AthletimerWidgetCatalog.ID_ACHIEVEMENTS -> {
            val unlocked = rp?.unlockedAchievementsCount ?: 0
            val total = rp?.achievements?.size?.coerceAtLeast(1) ?: 8
            val prog = (unlocked.toFloat() / total).coerceIn(0f, 1f)
            val pct = (prog * 100f).roundToInt().coerceIn(0, 100)
            val nextBadge = rp?.achievements?.firstOrNull { !it.isUnlocked } ?: rp?.achievements?.lastOrNull()
            CompactTelemetryMiniPreview(
                title = "ACHIEVEMENTS",
                badge = "$pct%",
                eyebrow = "UNLOCKED BADGES",
                value = "$unlocked / $total",
                subtitle = nextBadge?.title ?: "Track Milestones",
                progress = prog,
                footer = nextBadge?.currentText ?: "All badges tracked locally"
            )
        }
        AthletimerWidgetCatalog.ID_WEEKLY_STREAK -> {
            val streakWks = rp?.weeklyStreakCount ?: 0
            val bestWks = rp?.longestWeeklyStreak ?: 0
            val activeMonthDays = rp?.monthDots?.count { it.isActive } ?: 0
            val prog = if (bestWks > 0) (streakWks.toFloat() / bestWks).coerceIn(0f, 1f) else 0f
            val days = rp?.currentWeek?.dailyEntries.orEmpty()
            val activeDays = BooleanArray(7) { i ->
                val entry = days.getOrNull(i)
                (entry?.runsCount ?: 0) > 0 || (entry?.distanceMeters ?: 0) > 0
            }
            WideCreamWidgetMiniPreview(
                title = "WEEKLY STREAK",
                subtitle = "${(rp?.monthLabel ?: "MONTH").uppercase()} · $activeMonthDays ACTIVE DAYS",
                heroValue = "$streakWks WK${if (streakWks == 1) "" else "S"}",
                heroTarget = "Best streak: $bestWks wks",
                badge = "$activeMonthDays DAYS",
                progressFraction = prog,
                actionText = "STATS",
                showDays = true,
                activeDays = activeDays
            )
        }
        AthletimerWidgetCatalog.ID_HYDRATION -> {
            val logged = snapshot?.todayHydrationMl ?: 0
            val goal = settings?.dailyHydrationGoalMl?.coerceAtLeast(500) ?: 2_500
            val prog = (logged.toFloat() / goal).coerceIn(0f, 1f)
            val pct = (prog * 100f).roundToInt().coerceIn(0, 100)
            val remaining = (goal - logged).coerceAtLeast(0)
            WideCreamWidgetMiniPreview(
                title = "HYDRATION",
                subtitle = "TODAY FLUID INTAKE",
                heroValue = "${nf.format(logged)} ml",
                heroTarget = "/ ${nf.format(goal)} ml goal",
                badge = "$pct%",
                progressFraction = prog,
                actionText = "+500 ML",
                secondaryActionText = "+250 ML",
                showDays = false,
                footerText = if (remaining == 0) "Daily hydration goal reached!" else "${nf.format(remaining)} ml remaining today"
            )
        }
        AthletimerWidgetCatalog.ID_RACE_PREDICTOR -> {
            val pred5k = rp?.racePredictions5k10k?.firstOrNull { it.distanceLabel == "5K" }
            val pred10k = rp?.racePredictions5k10k?.firstOrNull { it.distanceLabel == "10K" }
            val analytics = dashboard?.analyticsSummary
            FourCellMaroonMiniPreview(
                title = "5K & 10K PREDICTOR",
                subtitle = "BASED ON ${analytics?.totalSessions ?: 0} RECORDED RUNS",
                ctaText = "OPEN",
                cells = listOf(
                    Triple(
                        "5K EST",
                        pred5k?.let { TimeFormatter.formatDurationCompact(it.predictedMs) } ?: "--:--",
                        pred5k?.let { "${TimeFormatter.formatPace(it.paceSecPerKm)}/km" } ?: "Need 200m+"
                    ),
                    Triple(
                        "10K EST",
                        pred10k?.let { TimeFormatter.formatDurationCompact(it.predictedMs) } ?: "--:--",
                        pred10k?.let { "${TimeFormatter.formatPace(it.paceSecPerKm)}/km" } ?: "Need 200m+"
                    ),
                    Triple(
                        "VO2MAX",
                        if ((analytics?.estimatedVo2Max ?: 0) > 0) "${analytics?.estimatedVo2Max}" else "--",
                        "ml/kg/min"
                    ),
                    Triple(
                        "FORM",
                        "${analytics?.consistencyScore ?: 0}",
                        "/100 score"
                    )
                )
            )
        }
        AthletimerWidgetCatalog.ID_ROAD_PRS -> FourCellMaroonMiniPreview(
            title = "ROAD & DISTANCE PRS",
            subtitle = "${snapshot?.sessions?.size ?: 0} TOTAL SESSIONS RECORDED",
            ctaText = "HISTORY",
            cells = listOf(
                Triple("1K PR", snapshot?.best1kText ?: "--:--", "prorated"),
                Triple("5K PR", snapshot?.best5kText ?: "--:--", "best effort"),
                Triple("10K PR", snapshot?.best10kText ?: "--:--", "best effort"),
                Triple("LONGEST", snapshot?.longestRunText ?: "0 m", "max distance")
            )
        )
        AthletimerWidgetCatalog.ID_CADENCE_SPEED -> {
            val paceStr = if ((dashboard?.avgPaceSecPerKm ?: 0) > 0) {
                TimeFormatter.formatPace(dashboard!!.avgPaceSecPerKm)
            } else "--:--"
            val peakStr = if ((dashboard?.peakSpeedKmh ?: 0f) > 0.1f) {
                String.format(Locale.US, "%.1f", dashboard!!.peakSpeedKmh)
            } else "0.0"
            val cadStr = if ((dashboard?.avgCadenceSpm ?: 0) > 0) {
                "${dashboard!!.avgCadenceSpm}"
            } else "--"
            FourCellMaroonMiniPreview(
                title = "CADENCE & SPEED",
                subtitle = "7-DAY ATHLETE BIOMECHANICS",
                ctaText = "RUN",
                cells = listOf(
                    Triple("AVG PACE", paceStr, "/km"),
                    Triple("TOP SPEED", peakStr, "km/h"),
                    Triple("CADENCE", cadStr, "spm"),
                    Triple("7D RUNS", "${dashboard?.periodWorkoutsCount ?: 0}", "${dashboard?.activeStreakDays ?: 0}d streak")
                )
            )
        }
        AthletimerWidgetCatalog.ID_RECOVERY_VITALS -> {
            val hc = snapshot?.healthState
            val rhr = if ((hc?.latestRestingHeartRateBpm ?: 0) > 0) "${hc!!.latestRestingHeartRateBpm}" else "--"
            val sleepMin = hc?.lastNightSleepMinutes ?: 0
            val sleepStr = if (sleepMin > 0) "${sleepMin / 60}h${sleepMin % 60}m" else "--"
            val avgHr = if ((hc?.todayAvgHeartRateBpm ?: 0) > 0) "${hc!!.todayAvgHeartRateBpm}" else "--"
            val weightStr = if ((hc?.latestWeightKg ?: 0f) > 1f) {
                String.format(Locale.US, "%.1f", hc!!.latestWeightKg)
            } else "--"
            FourCellMaroonMiniPreview(
                title = "RECOVERY & VITALS",
                subtitle = if (hc?.hasAnyReadPermission == true) "HEALTH CONNECT LIVE" else "TAP TO CONNECT HEALTH",
                ctaText = "STATS",
                cells = listOf(
                    Triple("REST HR", rhr, "bpm"),
                    Triple("SLEEP", sleepStr, "last night"),
                    Triple("AVG HR", avgHr, "today bpm"),
                    Triple("WEIGHT", weightStr, "kg")
                )
            )
        }
        else -> {
            val s = snapshot?.lastSession
            if (s == null) {
                FourCellMaroonMiniPreview(
                    title = "LATEST RUN",
                    subtitle = "NO RUNS RECORDED YET",
                    ctaText = "START",
                    cells = listOf(
                        Triple("DISTANCE", "0 m", "ready"),
                        Triple("TIME", "00:00", "elapsed"),
                        Triple("PACE", "--:--", "/km"),
                        Triple("BURN", "0", "kcal")
                    )
                )
            } else {
                val meters = AthletimerWidgetCatalog.effectiveMeters(s)
                val distStr = if (meters >= 1000) String.format(Locale.US, "%.2f km", meters / 1000.0) else "$meters m"
                val timeStr = TimeFormatter.formatDurationCompact(s.elapsedTimeMs)
                val paceStr = if (s.avgPaceSecPerKm > 0) TimeFormatter.formatPace(s.avgPaceSecPerKm) else "--:--"
                val cal = s.caloriesKcal.coerceAtLeast(((meters / 1000.0) * 65).roundToInt())
                val dateStr = SimpleDateFormat("MMM d · HH:mm", Locale.getDefault()).format(Date(s.sessionTimestamp))
                FourCellMaroonMiniPreview(
                    title = "LATEST · ${s.distance.code}",
                    subtitle = dateStr.uppercase(),
                    ctaText = "OPEN",
                    cells = listOf(
                        Triple("DISTANCE", distStr, if (snapshot.lastSessionIsPersonalBest) "PR!" else "recorded"),
                        Triple("DURATION", timeStr, "elapsed"),
                        Triple("AVG PACE", paceStr, "/km"),
                        Triple("ENERGY", "$cal", "+${s.elevationGainMeters}m")
                    )
                )
            }
        }
    }
}

@Composable
private fun CompactTelemetryMiniPreview(
    title: String,
    badge: String,
    eyebrow: String,
    value: String,
    subtitle: String,
    progress: Float,
    footer: String
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, Color(0xFF5E2334)),
        color = Color.Transparent
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(Color(0xFF2C0C16), Color(0xFF1C080E), Color(0xFF110408))
                    )
                )
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = title,
                    color = Color(0xFFFBF7F0),
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color(0xFF7D1628),
                    border = BorderStroke(1.dp, Color(0xFFBA3B52))
                ) {
                    Text(
                        text = badge,
                        color = Color(0xFFF8ECD9),
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFF280C15),
                border = BorderStroke(1.dp, Color(0xFF612536))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = eyebrow,
                            color = Color(0xFFE8899B),
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.1.sp
                        )
                        Text(
                            text = subtitle,
                            color = Color(0xFFC9AAB1),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    Text(
                        text = value,
                        style = TextStyle(
                            fontFamily = BebasNeueFontFamily,
                            fontSize = 26.sp,
                            letterSpacing = 1.2.sp,
                            color = Color(0xFFF8ECD9)
                        )
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color(0xFF3E1823))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress.coerceIn(0f, 1f))
                        .height(5.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xFFE85C75))
                )
            }

            Text(
                text = footer,
                color = Color(0xFFD8BDC3),
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.6.sp
            )
        }
    }
}

@Composable
private fun WideCreamWidgetMiniPreview(
    title: String,
    subtitle: String,
    heroValue: String,
    heroTarget: String,
    badge: String,
    progressFraction: Float,
    actionText: String,
    secondaryActionText: String? = null,
    showDays: Boolean = true,
    activeDays: BooleanArray = booleanArrayOf(),
    footerText: String? = null
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.5.dp, Color(0xFF6E0F1F)),
        color = Color.Transparent
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(Color(0xFFFFFDF9), Color(0xFFF8F0E3), Color(0xFFEDE0CC))
                    )
                )
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        color = Color(0xFF6E0F1F),
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.1.sp
                    )
                    Text(
                        text = subtitle,
                        color = Color(0xFF6E474F),
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (secondaryActionText != null) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFFEEDFCC),
                            border = BorderStroke(1.dp, Color(0xFFD5BFA3))
                        ) {
                            Text(
                                text = secondaryActionText,
                                color = Color(0xFF6E0F1F),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0xFF6E0F1F)
                    ) {
                        Text(
                            text = actionText,
                            color = Color(0xFFFBF7F0),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom
            ) {
                Text(
                    text = heroValue,
                    color = Color(0xFF24090E),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = heroTarget,
                    color = Color(0xFF6E474F),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color(0xFF7D1628)
                ) {
                    Text(
                        text = badge,
                        color = Color(0xFFFBF7F0),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color(0xFFE2D1BA))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progressFraction.coerceIn(0f, 1f))
                        .height(5.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xFF7D1628))
                )
            }

            if (showDays) {
                val letters = listOf("M", "T", "W", "T", "F", "S", "S")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    letters.forEachIndexed { idx, letter ->
                        val active = activeDays.getOrNull(idx) == true
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(20.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (active) Color(0xFF7D1628) else Color(0xFFE9DAC6)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = letter,
                                color = if (active) Color(0xFFFBF7F0) else Color(0xFF6E474F),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            } else if (footerText != null) {
                Text(
                    text = footerText,
                    color = Color(0xFF6E474F),
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun FourCellMaroonMiniPreview(
    title: String,
    subtitle: String,
    ctaText: String,
    cells: List<Triple<String, String, String>>
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, Color(0xFFE3CEAE)),
        color = Color.Transparent
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(Color(0xFF7C1325), Color(0xFF490B17), Color(0xFF1D060C))
                    )
                )
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        color = Color(0xFFF8ECD9),
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.1.sp
                    )
                    Text(
                        text = subtitle,
                        color = Color(0xFFD8BDC3),
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp
                    )
                }
                Box(
                    modifier = Modifier
                        .height(26.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Brush.verticalGradient(listOf(Color(0xFFFDF5E8), Color(0xFFEAD3B3))))
                        .padding(horizontal = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = ctaText,
                        color = Color(0xFF24090E),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                cells.forEachIndexed { idx, (label, value, sub) ->
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(11.dp),
                        color = Color(0xFF280C15),
                        border = BorderStroke(1.dp, Color(0xFF612536))
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 7.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(14.dp)
                                    .height(2.dp)
                                    .clip(RoundedCornerShape(1.dp))
                                    .background(Color(0xFFE85C75))
                            )
                            Text(
                                text = label,
                                color = if (idx == cells.lastIndex) Color(0xFFF8ECD9) else Color(0xFFE8899B),
                                fontSize = 7.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                            Text(
                                text = value,
                                color = if (idx == cells.lastIndex) Color(0xFFF8ECD9) else Color(0xFFFBF7F0),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                            Text(
                                text = sub,
                                color = Color(0xFFC9AAB1),
                                fontSize = 7.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}
