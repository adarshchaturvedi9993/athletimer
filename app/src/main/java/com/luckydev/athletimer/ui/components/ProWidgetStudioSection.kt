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
import androidx.compose.ui.platform.LocalLocale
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
import com.luckydev.athletimer.ui.theme.CreamDivider
import com.luckydev.athletimer.ui.theme.CreamPrimaryText
import com.luckydev.athletimer.ui.theme.EmeraldBadge
import com.luckydev.athletimer.ui.theme.EmeraldBadgeDarkText
import com.luckydev.athletimer.ui.theme.EmeraldMintText
import com.luckydev.athletimer.ui.theme.LocalAthletimerColors
import com.luckydev.athletimer.ui.theme.MaroonAccent
import com.luckydev.athletimer.ui.theme.MaroonPrimary
import com.luckydev.athletimer.ui.theme.MaroonPrimaryText
import com.luckydev.athletimer.ui.theme.WidgetBurgundyActionStroke
import com.luckydev.athletimer.ui.theme.WidgetBurgundyBgBottom
import com.luckydev.athletimer.ui.theme.WidgetBurgundyBgMid
import com.luckydev.athletimer.ui.theme.WidgetBurgundyBgTop
import com.luckydev.athletimer.ui.theme.WidgetBurgundyBorder
import com.luckydev.athletimer.ui.theme.WidgetBurgundyCellBg
import com.luckydev.athletimer.ui.theme.WidgetBurgundyCellBorder
import com.luckydev.athletimer.ui.theme.WidgetBurgundyTrackBg
import com.luckydev.athletimer.ui.theme.WidgetChampagneText
import com.luckydev.athletimer.ui.theme.WidgetCreamCardBottom
import com.luckydev.athletimer.ui.theme.WidgetCreamCardMid
import com.luckydev.athletimer.ui.theme.WidgetCreamCardTop
import com.luckydev.athletimer.ui.theme.WidgetCreamDayIdleBg
import com.luckydev.athletimer.ui.theme.WidgetCreamHeroGradBottom
import com.luckydev.athletimer.ui.theme.WidgetCreamHeroGradTop
import com.luckydev.athletimer.ui.theme.WidgetCreamPillBg
import com.luckydev.athletimer.ui.theme.WidgetCreamPillBorder
import com.luckydev.athletimer.ui.theme.WidgetCreamSecondaryText
import com.luckydev.athletimer.ui.theme.WidgetCreamTrackBg
import com.luckydev.athletimer.ui.theme.WidgetCrimsonGradientBottom
import com.luckydev.athletimer.ui.theme.WidgetCrimsonGradientMid
import com.luckydev.athletimer.ui.theme.WidgetCrimsonGradientTop
import com.luckydev.athletimer.ui.theme.WidgetRoseAccentBar
import com.luckydev.athletimer.ui.theme.WidgetRoseLabel
import com.luckydev.athletimer.ui.theme.WidgetRoseMuted
import com.luckydev.athletimer.ui.theme.WidgetRoseSubtle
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
            title = stringResource(R.string.widget_preview_weekly_goal),
            subtitle = stringResource(R.string.widget_preview_runs_week_format, runsDone, runsGoal),
            heroValue = stringResource(R.string.widget_preview_km_format, kmDone),
            heroTarget = stringResource(R.string.widget_preview_km_target_format, kmGoal),
            badge = stringResource(R.string.percent_format, pctInt),
            progressFraction = pctFloat,
            actionText = stringResource(R.string.widget_preview_action_run),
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
    val proWidgets = AthletimerWidgetCatalog.enabledProWidgets
    if (proWidgets.isEmpty()) return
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
        isFree -> EmeraldBadge.copy(alpha = 0.14f)
        isTierUnlocked -> EmeraldBadge.copy(alpha = 0.16f)
        else -> accentColor.copy(alpha = 0.14f)
    }
    val badgeStroke = when {
        isFree || isTierUnlocked -> EmeraldBadge.copy(alpha = 0.42f)
        else -> accentColor.copy(alpha = 0.38f)
    }
    val badgeTextColor = when {
        isFree || isTierUnlocked -> if (colors.isDark) EmeraldMintText else EmeraldBadgeDarkText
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
                title = stringResource(R.string.widget_preview_daily_steps),
                badge = stringResource(R.string.percent_format, pct),
                eyebrow = stringResource(R.string.widget_preview_today_steps),
                value = nf.format(steps),
                subtitle = stringResource(R.string.widget_preview_of_goal_format, nf.format(goal)),
                progress = prog,
                footer = stringResource(R.string.widget_preview_7d_total_format, nf.format(dashboard?.periodSteps ?: 0L))
            )
        }
        AthletimerWidgetCatalog.ID_CALORIES_BURN -> {
            val kcal = dashboard?.todayCaloriesKcal ?: 0
            val goal = settings?.dailyCaloriesGoalKcal?.coerceAtLeast(1) ?: 500
            val prog = (dashboard?.caloriesGoalProgress ?: 0f).coerceIn(0f, 1f)
            val pct = (prog * 100f).roundToInt().coerceIn(0, 100)
            CompactTelemetryMiniPreview(
                title = stringResource(R.string.widget_preview_calories_burn),
                badge = stringResource(R.string.percent_format, pct),
                eyebrow = stringResource(R.string.widget_preview_today_kcal),
                value = kcal.toString(),
                subtitle = stringResource(R.string.widget_preview_of_kcal_goal_format, goal),
                progress = prog,
                footer = stringResource(
                    R.string.widget_preview_active_7d_format,
                    dashboard?.todayActiveMinutes ?: 0,
                    dashboard?.periodCaloriesKcal ?: 0
                )
            )
        }
        AthletimerWidgetCatalog.ID_RELATIVE_EFFORT -> {
            val effort = rp?.currentWeekEffort ?: 0
            val prev = rp?.previousWeekEffort ?: 0
            val delta = rp?.effortDeltaPercent
            val deltaStr = when {
                delta == null -> stringResource(R.string.widget_preview_weekly_load)
                delta >= 0 -> stringResource(R.string.widget_preview_delta_pos_wk_format, delta)
                else -> stringResource(R.string.widget_preview_delta_neg_wk_format, delta)
            }
            val prog = (effort / 200f).coerceIn(0f, 1f)
            CompactTelemetryMiniPreview(
                title = stringResource(R.string.widget_preview_relative_effort),
                badge = when {
                    delta == null -> stringResource(R.string.widget_preview_effort_score_badge)
                    delta >= 0 -> stringResource(R.string.widget_preview_pct_signed_format, delta)
                    else -> stringResource(R.string.percent_format, delta)
                },
                eyebrow = stringResource(R.string.widget_preview_this_week),
                value = effort.toString(),
                subtitle = deltaStr,
                progress = prog,
                footer = stringResource(R.string.widget_preview_prev_week_effort_format, prev)
            )
        }
        AthletimerWidgetCatalog.ID_ELEVATION_CLIMB -> {
            val weekElev = dashboard?.periodElevationGainMeters ?: 0
            val todayElev = dashboard?.todayElevationGainMeters ?: 0
            val prog = (weekElev / 500f).coerceIn(0f, 1f)
            CompactTelemetryMiniPreview(
                title = stringResource(R.string.widget_preview_elevation_climb),
                badge = stringResource(R.string.widget_preview_elev_plus_m_format, todayElev),
                eyebrow = stringResource(R.string.widget_preview_7d_gain),
                value = stringResource(R.string.widget_preview_elev_plus_m_format, weekElev),
                subtitle = stringResource(R.string.widget_preview_today_climbed_format, todayElev),
                progress = prog,
                footer = stringResource(R.string.widget_preview_7d_workouts_format, dashboard?.periodWorkoutsCount ?: 0)
            )
        }
        AthletimerWidgetCatalog.ID_ACHIEVEMENTS -> {
            val unlocked = rp?.unlockedAchievementsCount ?: 0
            val total = rp?.achievements?.size?.coerceAtLeast(1) ?: 8
            val prog = (unlocked.toFloat() / total).coerceIn(0f, 1f)
            val pct = (prog * 100f).roundToInt().coerceIn(0, 100)
            val nextBadge = rp?.achievements?.firstOrNull { !it.isUnlocked } ?: rp?.achievements?.lastOrNull()
            CompactTelemetryMiniPreview(
                title = stringResource(R.string.widget_preview_achievements),
                badge = stringResource(R.string.percent_format, pct),
                eyebrow = stringResource(R.string.widget_preview_unlocked_badges),
                value = stringResource(R.string.widget_preview_ratio_format, unlocked, total),
                subtitle = nextBadge?.title ?: stringResource(R.string.widget_preview_track_milestones),
                progress = prog,
                footer = nextBadge?.currentText ?: stringResource(R.string.widget_preview_badges_local_note)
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
            val monthText = (rp?.monthLabel ?: stringResource(R.string.widget_preview_month_fallback)).uppercase()
            WideCreamWidgetMiniPreview(
                title = stringResource(R.string.widget_preview_weekly_streak),
                subtitle = stringResource(R.string.widget_preview_active_days_header_format, monthText, activeMonthDays),
                heroValue = if (streakWks == 1) {
                    stringResource(R.string.widget_preview_wk_singular_format, streakWks)
                } else {
                    stringResource(R.string.widget_preview_wk_plural_format, streakWks)
                },
                heroTarget = stringResource(R.string.widget_preview_best_streak_wks_format, bestWks),
                badge = stringResource(R.string.widget_preview_days_badge_format, activeMonthDays),
                progressFraction = prog,
                actionText = stringResource(R.string.widget_preview_action_stats),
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
                title = stringResource(R.string.widget_preview_hydration),
                subtitle = stringResource(R.string.widget_preview_today_fluid_intake),
                heroValue = stringResource(R.string.widget_preview_ml_value_format, nf.format(logged)),
                heroTarget = stringResource(R.string.widget_preview_ml_goal_format, nf.format(goal)),
                badge = stringResource(R.string.percent_format, pct),
                progressFraction = prog,
                actionText = stringResource(R.string.widget_preview_plus_500_upper),
                secondaryActionText = stringResource(R.string.widget_preview_plus_250_upper),
                showDays = false,
                footerText = if (remaining == 0) {
                    stringResource(R.string.widget_preview_hydration_goal_reached)
                } else {
                    stringResource(R.string.widget_preview_hydration_remaining_format, nf.format(remaining))
                }
            )
        }
        AthletimerWidgetCatalog.ID_RACE_PREDICTOR -> {
            val pred5k = rp?.racePredictions5k10k?.firstOrNull { it.distanceLabel == "5K" }
            val pred10k = rp?.racePredictions5k10k?.firstOrNull { it.distanceLabel == "10K" }
            val analytics = dashboard?.analyticsSummary
            val emptyPace = stringResource(R.string.empty_pace_placeholder)
            val need200 = stringResource(R.string.widget_preview_need_200m)
            val doubleDash = stringResource(R.string.double_dash_placeholder)
            FourCellMaroonMiniPreview(
                title = stringResource(R.string.widget_preview_race_predictor),
                subtitle = stringResource(R.string.widget_preview_based_on_runs_format, analytics?.totalSessions ?: 0),
                ctaText = stringResource(R.string.widget_preview_action_open),
                cells = listOf(
                    Triple(
                        stringResource(R.string.widget_preview_5k_est),
                        pred5k?.let { TimeFormatter.formatDurationCompact(it.predictedMs) } ?: emptyPace,
                        pred5k?.let { stringResource(R.string.pace_per_km_format, TimeFormatter.formatPace(it.paceSecPerKm)) } ?: need200
                    ),
                    Triple(
                        stringResource(R.string.widget_preview_10k_est),
                        pred10k?.let { TimeFormatter.formatDurationCompact(it.predictedMs) } ?: emptyPace,
                        pred10k?.let { stringResource(R.string.pace_per_km_format, TimeFormatter.formatPace(it.paceSecPerKm)) } ?: need200
                    ),
                    Triple(
                        stringResource(R.string.widget_preview_vo2max),
                        if ((analytics?.estimatedVo2Max ?: 0) > 0) "${analytics?.estimatedVo2Max}" else doubleDash,
                        stringResource(R.string.widget_preview_vo2max_unit)
                    ),
                    Triple(
                        stringResource(R.string.widget_preview_form),
                        "${analytics?.consistencyScore ?: 0}",
                        stringResource(R.string.widget_preview_form_unit)
                    )
                )
            )
        }
        AthletimerWidgetCatalog.ID_ROAD_PRS -> {
            val emptyPace = stringResource(R.string.empty_pace_placeholder)
            val bestEffortLabel = stringResource(R.string.widget_preview_best_effort)
            FourCellMaroonMiniPreview(
                title = stringResource(R.string.widget_preview_road_prs),
                subtitle = stringResource(R.string.widget_preview_total_sessions_format, snapshot?.sessions?.size ?: 0),
                ctaText = stringResource(R.string.widget_preview_action_history),
                cells = listOf(
                    Triple(stringResource(R.string.widget_preview_1k_pr), snapshot?.best1kText ?: emptyPace, stringResource(R.string.widget_preview_prorated)),
                    Triple(stringResource(R.string.widget_preview_5k_pr), snapshot?.best5kText ?: emptyPace, bestEffortLabel),
                    Triple(stringResource(R.string.widget_preview_10k_pr), snapshot?.best10kText ?: emptyPace, bestEffortLabel),
                    Triple(stringResource(R.string.widget_preview_longest), snapshot?.longestRunText ?: stringResource(R.string.widget_preview_0_m), stringResource(R.string.widget_preview_max_distance))
                )
            )
        }
        AthletimerWidgetCatalog.ID_CADENCE_SPEED -> {
            val avgPaceSecPerKm = dashboard?.avgPaceSecPerKm ?: 0
            val paceStr = if (avgPaceSecPerKm > 0) {
                TimeFormatter.formatPace(avgPaceSecPerKm)
            } else {
                stringResource(R.string.empty_pace_placeholder)
            }
            val peakSpeedKmh = dashboard?.peakSpeedKmh ?: 0f
            val peakStr = if (peakSpeedKmh > 0.1f) {
                String.format(Locale.US, "%.1f", peakSpeedKmh)
            } else {
                stringResource(R.string.widget_preview_0_0_kmh)
            }
            val avgCadenceSpm = dashboard?.avgCadenceSpm ?: 0
            val cadStr = if (avgCadenceSpm > 0) {
                "$avgCadenceSpm"
            } else {
                stringResource(R.string.double_dash_placeholder)
            }
            FourCellMaroonMiniPreview(
                title = stringResource(R.string.widget_preview_cadence_speed),
                subtitle = stringResource(R.string.widget_preview_biomechanics_sub),
                ctaText = stringResource(R.string.widget_preview_action_run),
                cells = listOf(
                    Triple(stringResource(R.string.widget_preview_avg_pace), paceStr, stringResource(R.string.widget_preview_per_km_unit)),
                    Triple(stringResource(R.string.widget_preview_top_speed), peakStr, stringResource(R.string.widget_preview_kmh_unit)),
                    Triple(stringResource(R.string.widget_preview_cadence), cadStr, stringResource(R.string.unit_spm_short)),
                    Triple(
                        stringResource(R.string.widget_preview_7d_runs),
                        "${dashboard?.periodWorkoutsCount ?: 0}",
                        stringResource(R.string.widget_preview_d_streak_format, dashboard?.activeStreakDays ?: 0)
                    )
                )
            )
        }
        AthletimerWidgetCatalog.ID_RECOVERY_VITALS -> {
            val hc = snapshot?.healthState
            val doubleDash = stringResource(R.string.double_dash_placeholder)
            val rhrBpm = hc?.latestRestingHeartRateBpm ?: 0
            val rhr = if (rhrBpm > 0) "$rhrBpm" else doubleDash
            val sleepMin = hc?.lastNightSleepMinutes ?: 0
            val sleepStr = if (sleepMin > 0) {
                stringResource(R.string.widget_preview_sleep_duration_format, sleepMin / 60, sleepMin % 60)
            } else {
                doubleDash
            }
            val avgHrBpm = hc?.todayAvgHeartRateBpm ?: 0
            val avgHr = if (avgHrBpm > 0) "$avgHrBpm" else doubleDash
            val latestWeightKg = hc?.latestWeightKg ?: 0f
            val weightStr = if (latestWeightKg > 1f) {
                String.format(Locale.US, "%.1f", latestWeightKg)
            } else {
                doubleDash
            }
            FourCellMaroonMiniPreview(
                title = stringResource(R.string.widget_preview_recovery_vitals),
                subtitle = stringResource(
                    if (hc?.hasAnyReadPermission == true) R.string.widget_preview_hc_live else R.string.widget_preview_hc_tap
                ),
                ctaText = stringResource(R.string.widget_preview_action_stats),
                cells = listOf(
                    Triple(stringResource(R.string.widget_preview_rest_hr), rhr, stringResource(R.string.unit_bpm_short)),
                    Triple(stringResource(R.string.widget_preview_sleep), sleepStr, stringResource(R.string.widget_preview_last_night)),
                    Triple(stringResource(R.string.widget_preview_avg_hr), avgHr, stringResource(R.string.widget_preview_today_bpm)),
                    Triple(stringResource(R.string.widget_preview_weight), weightStr, stringResource(R.string.unit_kg_short))
                )
            )
        }
        else -> {
            val s = snapshot?.lastSession
            if (s == null) {
                FourCellMaroonMiniPreview(
                    title = stringResource(R.string.widget_preview_latest_run),
                    subtitle = stringResource(R.string.widget_preview_no_runs_yet),
                    ctaText = stringResource(R.string.widget_preview_action_start),
                    cells = listOf(
                        Triple(stringResource(R.string.widget_preview_distance), stringResource(R.string.widget_preview_0_m), stringResource(R.string.widget_preview_ready)),
                        Triple(stringResource(R.string.widget_preview_time), stringResource(R.string.widget_preview_00_00), stringResource(R.string.widget_preview_elapsed)),
                        Triple(stringResource(R.string.widget_preview_pace), stringResource(R.string.empty_pace_placeholder), stringResource(R.string.widget_preview_per_km_unit)),
                        Triple(stringResource(R.string.widget_preview_burn), "0", stringResource(R.string.unit_kcal_short))
                    )
                )
            } else {
                val meters = AthletimerWidgetCatalog.effectiveMeters(s)
                val distStr = if (meters >= 1000) {
                    stringResource(R.string.widget_preview_compact_km_format, meters / 1000.0)
                } else {
                    stringResource(R.string.widget_preview_compact_m_format, meters)
                }
                val timeStr = TimeFormatter.formatDurationCompact(s.elapsedTimeMs)
                val paceStr = if (s.avgPaceSecPerKm > 0) {
                    TimeFormatter.formatPace(s.avgPaceSecPerKm)
                } else {
                    stringResource(R.string.empty_pace_placeholder)
                }
                val cal = s.caloriesKcal.coerceAtLeast(((meters / 1000.0) * 65).roundToInt())
                val locale = LocalLocale.current.platformLocale
                val dateStr = SimpleDateFormat("MMM d · HH:mm", locale).format(Date(s.sessionTimestamp))
                FourCellMaroonMiniPreview(
                    title = stringResource(R.string.widget_preview_latest_code_format, s.distance.code),
                    subtitle = dateStr.uppercase(),
                    ctaText = stringResource(R.string.widget_preview_action_open),
                    cells = listOf(
                        Triple(
                            stringResource(R.string.widget_preview_distance),
                            distStr,
                            stringResource(if (snapshot.lastSessionIsPersonalBest) R.string.widget_preview_pr_bang else R.string.widget_preview_recorded)
                        ),
                        Triple(stringResource(R.string.widget_preview_duration), timeStr, stringResource(R.string.widget_preview_elapsed)),
                        Triple(stringResource(R.string.widget_preview_avg_pace), paceStr, stringResource(R.string.widget_preview_per_km_unit)),
                        Triple(
                            stringResource(R.string.widget_preview_energy),
                            "$cal",
                            stringResource(R.string.widget_preview_elev_plus_compact_format, s.elevationGainMeters)
                        )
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
        border = BorderStroke(1.dp, WidgetBurgundyBorder),
        color = Color.Transparent
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(WidgetBurgundyBgTop, WidgetBurgundyBgMid, WidgetBurgundyBgBottom)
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
                    color = CreamPrimaryText,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaroonPrimary,
                    border = BorderStroke(1.dp, WidgetBurgundyActionStroke)
                ) {
                    Text(
                        text = badge,
                        color = WidgetChampagneText,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = WidgetBurgundyCellBg,
                border = BorderStroke(1.dp, WidgetBurgundyCellBorder)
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
                            color = WidgetRoseLabel,
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.1.sp
                        )
                        Text(
                            text = subtitle,
                            color = WidgetRoseMuted,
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
                            color = WidgetChampagneText
                        )
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(50))
                    .background(WidgetBurgundyTrackBg)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress.coerceIn(0f, 1f))
                        .height(5.dp)
                        .clip(RoundedCornerShape(50))
                        .background(WidgetRoseAccentBar)
                )
            }

            Text(
                text = footer,
                color = WidgetRoseSubtle,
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
        border = BorderStroke(1.5.dp, MaroonAccent),
        color = Color.Transparent
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(WidgetCreamCardTop, WidgetCreamCardMid, WidgetCreamCardBottom)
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
                        color = MaroonAccent,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.1.sp
                    )
                    Text(
                        text = subtitle,
                        color = WidgetCreamSecondaryText,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (secondaryActionText != null) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = WidgetCreamPillBg,
                            border = BorderStroke(1.dp, WidgetCreamPillBorder)
                        ) {
                            Text(
                                text = secondaryActionText,
                                color = MaroonAccent,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaroonAccent
                    ) {
                        Text(
                            text = actionText,
                            color = CreamPrimaryText,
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
                    color = MaroonPrimaryText,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = heroTarget,
                    color = WidgetCreamSecondaryText,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaroonPrimary
                ) {
                    Text(
                        text = badge,
                        color = CreamPrimaryText,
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
                    .background(WidgetCreamTrackBg)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progressFraction.coerceIn(0f, 1f))
                        .height(5.dp)
                        .clip(RoundedCornerShape(50))
                        .background(MaroonPrimary)
                )
            }

            if (showDays) {
                val letters = listOf(
                    stringResource(R.string.widget_preview_day_label_0),
                    stringResource(R.string.widget_preview_day_label_1),
                    stringResource(R.string.widget_preview_day_label_2),
                    stringResource(R.string.widget_preview_day_label_3),
                    stringResource(R.string.widget_preview_day_label_4),
                    stringResource(R.string.widget_preview_day_label_5),
                    stringResource(R.string.widget_preview_day_label_6)
                )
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
                                .background(if (active) MaroonPrimary else WidgetCreamDayIdleBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = letter,
                                color = if (active) CreamPrimaryText else WidgetCreamSecondaryText,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            } else if (footerText != null) {
                Text(
                    text = footerText,
                    color = WidgetCreamSecondaryText,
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
        border = BorderStroke(1.dp, CreamDivider),
        color = Color.Transparent
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(WidgetCrimsonGradientTop, WidgetCrimsonGradientMid, WidgetCrimsonGradientBottom)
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
                        color = WidgetChampagneText,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.1.sp
                    )
                    Text(
                        text = subtitle,
                        color = WidgetRoseSubtle,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp
                    )
                }
                Box(
                    modifier = Modifier
                        .height(26.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Brush.verticalGradient(listOf(WidgetCreamHeroGradTop, WidgetCreamHeroGradBottom)))
                        .padding(horizontal = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = ctaText,
                        color = MaroonPrimaryText,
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
                        color = WidgetBurgundyCellBg,
                        border = BorderStroke(1.dp, WidgetBurgundyCellBorder)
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
                                    .background(WidgetRoseAccentBar)
                            )
                            Text(
                                text = label,
                                color = if (idx == cells.lastIndex) WidgetChampagneText else WidgetRoseLabel,
                                fontSize = 7.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                            Text(
                                text = value,
                                color = if (idx == cells.lastIndex) WidgetChampagneText else CreamPrimaryText,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                            Text(
                                text = sub,
                                color = WidgetRoseMuted,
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
