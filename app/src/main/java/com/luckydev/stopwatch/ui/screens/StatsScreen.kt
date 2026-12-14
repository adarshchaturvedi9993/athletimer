package com.luckydev.stopwatch.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.luckydev.stopwatch.R
import com.luckydev.stopwatch.ads.AdLoadStatus
import com.luckydev.stopwatch.domain.model.AppSettings
import com.luckydev.stopwatch.domain.model.FitnessDashboardCalculator
import com.luckydev.stopwatch.domain.model.SprintDistance
import com.luckydev.stopwatch.domain.model.StopwatchSession
import com.luckydev.stopwatch.health.HealthConnectUiState
import com.luckydev.stopwatch.health.StatsTimeframe
import com.luckydev.stopwatch.share.FitnessStatsShareData
import com.luckydev.stopwatch.share.HighlightShareData
import com.luckydev.stopwatch.share.HighlightTemplateStyle
import com.luckydev.stopwatch.ui.components.BestEffortsAndAchievementsCard
import com.luckydev.stopwatch.ui.components.BodyAndWellnessCard
import com.luckydev.stopwatch.ui.components.CategoryBreakdownCard
import com.luckydev.stopwatch.ui.components.DailyActivityRingsHero
import com.luckydev.stopwatch.ui.components.FitnessGoalModalSheet
import com.luckydev.stopwatch.ui.components.FitnessTrendChartCard
import com.luckydev.stopwatch.ui.components.PerformancePredictionsCard
import com.luckydev.stopwatch.ui.components.RunningProgress12WeekCard
import com.luckydev.stopwatch.ui.components.ShareHighlightStudioDialog
import com.luckydev.stopwatch.ui.components.ShareStatsStudioDialog
import com.luckydev.stopwatch.ui.components.SyncedWorkoutsFeedCard
import com.luckydev.stopwatch.ui.components.WeeklyGoalsAndEffortRow
import com.luckydev.stopwatch.ui.components.WeeklyStreakCalendarCard
import com.luckydev.stopwatch.ui.components.WeeklyTrainingLogCard
import com.luckydev.stopwatch.ui.components.WeightCheckInDialog
import com.luckydev.stopwatch.ui.theme.BebasNeueFontFamily
import com.luckydev.stopwatch.ui.theme.LocalAthletimerColors
import com.luckydev.stopwatch.util.TimeFormatter
import java.text.NumberFormat
import java.util.Locale

@Composable
fun StatsScreen(
    timeframe: StatsTimeframe,
    healthConnectState: HealthConnectUiState,
    allSessions: List<StopwatchSession>,
    settings: AppSettings,
    best100m: StopwatchSession?,
    best200m: StopwatchSession?,
    best400m: StopwatchSession?,
    onSelectTimeframe: (StatsTimeframe) -> Unit,
    onRefreshHealthConnect: () -> Unit,
    onRequestHealthConnectPermissions: () -> Unit,
    onOpenHealthConnectSettings: () -> Unit,
    onSyncAllToHealthConnect: () -> Unit,
    onLogHydrationMl: (Int) -> Unit,
    onLogWeightKg: (Double) -> Unit,
    onSaveDailyGoals: (Int, Int, Int, Int, Int, Int, Int) -> Unit,
    onOpenHistory: () -> Unit,
    todayLocalHydrationMl: Int = 0,
    isShareUnlocked: Boolean = true,
    unlockedTemplateIds: Set<String> = emptySet(),
    rewardedAdStatus: AdLoadStatus = AdLoadStatus.IDLE,
    isNetworkConnected: Boolean = true,
    onWatchRewardedAd: (onUnlocked: () -> Unit) -> Unit = { it() },
    onWatchAdToUnlockTemplate: (HighlightTemplateStyle, onUnlocked: () -> Unit) -> Unit = { _, onUnlocked -> onUnlocked() },
    modifier: Modifier = Modifier
) {
    val colors = LocalAthletimerColors.current
    val numberFmt = remember { NumberFormat.getIntegerInstance(Locale.getDefault()) }
    var showGoalsSheet by remember { mutableStateOf(false) }
    var showWeightDialog by remember { mutableStateOf(false) }
    var showShareStatsDialog by remember { mutableStateOf(false) }
    var shareWorkoutHighlight by remember { mutableStateOf<HighlightShareData?>(null) }

    val dashboard = remember(
        timeframe,
        healthConnectState,
        allSessions,
        settings,
        best100m,
        best200m,
        best400m,
        todayLocalHydrationMl
    ) {
        FitnessDashboardCalculator.compute(
            timeframe = timeframe,
            healthState = healthConnectState,
            sessions = allSessions,
            settings = settings,
            best100m = best100m,
            best200m = best200m,
            best400m = best400m,
            localTodayHydrationMl = todayLocalHydrationMl
        )
    }

    val weeksCount = dashboard.runningProgress.weeklyPoints12W.size
    var selectedWeekIdx by remember(weeksCount) {
        mutableIntStateOf((weeksCount - 1).coerceAtLeast(0))
    }
    val selectedWeek = dashboard.runningProgress.weeklyPoints12W.getOrNull(selectedWeekIdx)
        ?: dashboard.runningProgress.currentWeek

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 620.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Header with sync badge & quick actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.stats_screen_title),
                        style = MaterialTheme.typography.headlineLarge.copy(
                            color = colors.primaryText
                        )
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val badgeTint = if (dashboard.isHealthConnectLive) colors.success else colors.secondaryText
                        Surface(
                            color = if (dashboard.isHealthConnectLive) {
                                badgeTint.copy(alpha = if (colors.isDark) 0.14f else 0.10f)
                            } else {
                                colors.surfaceSubtle
                            },
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = if (dashboard.isHealthConnectLive) {
                                    stringResource(R.string.stats_badge_hc_live)
                                } else {
                                    stringResource(R.string.stats_badge_local_tracker)
                                },
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = if (dashboard.isHealthConnectLive && !colors.isDark) colors.primaryText else badgeTint,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 10.sp,
                                    letterSpacing = 0.5.sp
                                ),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        if (dashboard.runningProgress.weeklyStreakCount > 0) {
                            Text(
                                text = stringResource(
                                    R.string.stats_weekly_streak_chip_format,
                                    dashboard.runningProgress.weeklyStreakCount
                                ),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = colors.brandAccent,
                                    fontWeight = FontWeight.SemiBold
                                )
                            )
                        } else if (dashboard.activeStreakDays > 0) {
                            Text(
                                text = stringResource(
                                    R.string.stats_daily_streak_chip_format,
                                    dashboard.activeStreakDays
                                ),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = colors.accent,
                                    fontWeight = FontWeight.SemiBold
                                )
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    IconButton(
                        onClick = { showShareStatsDialog = true },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("stats_share_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = stringResource(R.string.action_share_card),
                            tint = colors.accent
                        )
                    }
                    IconButton(
                        onClick = onRefreshHealthConnect,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("stats_refresh_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = stringResource(R.string.stats_refresh_desc),
                            tint = colors.primaryText
                        )
                    }
                    IconButton(
                        onClick = { showGoalsSheet = true },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("stats_edit_goals_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = stringResource(R.string.stats_edit_goals_cta),
                            tint = colors.accent
                        )
                    }
                }
            }

            // 2. Health Connect CTA Banner when disconnected / needs permissions / update
            if (!healthConnectState.hasAllPermissions) {
                HealthConnectBannerCard(
                    healthState = healthConnectState,
                    onConnectClick = onRequestHealthConnectPermissions,
                    onOpenSettings = onOpenHealthConnectSettings
                )
            }

            // 3. Unified Timeframe Segmented Control (Today / 7 Days / 30 Days)
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = colors.surfaceSubtle,
                border = BorderStroke(0.5.dp, colors.hairline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    StatsTimeframe.entries.forEach { option ->
                        val selected = option == timeframe
                        Surface(
                            onClick = { onSelectTimeframe(option) },
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) colors.accent else Color.Transparent,
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("stats_timeframe_${option.name.lowercase(Locale.US)}")
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 9.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = option.label,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        color = if (selected) colors.onAccent else colors.secondaryText,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                        letterSpacing = 0.4.sp
                                    )
                                )
                            }
                        }
                    }
                }
            }

            StatsSectionOverline(text = stringResource(R.string.stats_progress_run_badge))

            // 4. Athletimer 12-Week Running Progress + Weekly Summary
            RunningProgress12WeekCard(
                progress = dashboard.runningProgress,
                selectedWeekIdx = selectedWeekIdx,
                onSelectWeekIdx = { selectedWeekIdx = it }
            )

            // 5. Weekly Streak & Active Month Dot Calendar
            WeeklyStreakCalendarCard(
                progress = dashboard.runningProgress
            )

            // 6. Weekly Goals Ring & Relative Effort Comparison
            WeeklyGoalsAndEffortRow(
                progress = dashboard.runningProgress,
                currentWeekRange = dashboard.runningProgress.currentWeek?.rangeLabel.orEmpty(),
                previousWeekRange = dashboard.runningProgress.previousWeek?.rangeLabel.orEmpty(),
                onEditGoals = { showGoalsSheet = true }
            )

            // 7. Weekly Training Log (Mon-Sun Distance Bubbles)
            WeeklyTrainingLogCard(
                week = selectedWeek
            )

            StatsSectionOverline(text = stringResource(R.string.stats_predictions_title))

            // 8. Dynamic 5K & 10K Race Performance Predictions
            PerformancePredictionsCard(
                predictions = dashboard.runningProgress.racePredictions5k10k
            )

            // 9. Best Efforts (5K/10K/Sprints PRs) & Achievement Tracking
            BestEffortsAndAchievementsCard(
                bestEfforts = dashboard.runningProgress.bestEfforts,
                achievements = dashboard.runningProgress.achievements,
                unlockedCount = dashboard.runningProgress.unlockedAchievementsCount
            )

            StatsSectionOverline(text = stringResource(R.string.stats_today_rings_title))

            // 10. Daily Activity Rings Hero
            DailyActivityRingsHero(
                dashboard = dashboard,
                settings = settings,
                animationsEnabled = settings.animationsEnabled,
                onEditGoals = { showGoalsSheet = true }
            )

            val dashPlaceholder = stringResource(R.string.dash_placeholder)
            // 11. Timeframe Complete Telemetry Grid
            PeriodTelemetryGrid(
                timeframe = timeframe,
                stepsText = numberFmt.format(dashboard.periodSteps),
                distanceText = TimeFormatter.formatKilometers(dashboard.periodDistanceMeters.toInt()),
                caloriesText = stringResource(
                    R.string.stats_calories_kcal_format,
                    numberFmt.format(dashboard.periodCaloriesKcal)
                ),
                activeMinText = stringResource(R.string.stats_minutes_format, dashboard.periodActiveMinutes),
                workoutsText = dashboard.periodWorkoutsCount.toString(),
                elevationText = stringResource(R.string.stats_elev_meters_format, dashboard.periodElevationGainMeters),
                avgPaceText = if (dashboard.avgPaceSecPerKm > 0) {
                    stringResource(
                        R.string.pace_per_km_spaced_format,
                        TimeFormatter.formatPace(dashboard.avgPaceSecPerKm)
                    )
                } else {
                    dashPlaceholder
                },
                peakSpeedText = if (dashboard.peakSpeedKmh > 0f) {
                    stringResource(R.string.stats_kmh_format, dashboard.peakSpeedKmh)
                } else {
                    dashPlaceholder
                },
                cadenceText = if (dashboard.avgCadenceSpm > 0) {
                    stringResource(R.string.stats_spm_format, dashboard.avgCadenceSpm)
                } else {
                    dashPlaceholder
                },
                avgStepsDayText = stringResource(
                    R.string.stats_period_steps_day_format,
                    numberFmt.format(dashboard.avgDailySteps)
                ),
                onShareSummary = { showShareStatsDialog = true }
            )

            // 12. Interactive Daily Bar & Goal Line Trend Chart
            FitnessTrendChartCard(
                buckets = dashboard.chartBuckets,
                settings = settings
            )

            // 13. Body, Heart, Sleep, Hydration & Weight (Synced to Health Connect)
            BodyAndWellnessCard(
                dashboard = dashboard,
                healthState = healthConnectState,
                settings = settings,
                onLogHydrationMl = onLogHydrationMl,
                onOpenWeightDialog = { showWeightDialog = true },
                onRequestHealthConnect = onRequestHealthConnectPermissions
            )

            // 14. Performance Readiness & Personal Bests
            PerformanceReadinessCard(
                consistencyScore = dashboard.analyticsSummary.consistencyScore,
                estimatedVo2Max = dashboard.analyticsSummary.estimatedVo2Max,
                fitnessTier = dashboard.analyticsSummary.fitnessTier,
                recoveryHours = dashboard.analyticsSummary.recoveryHoursRecommended,
                best100m = best100m,
                best200m = best200m,
                best400m = best400m,
                showCentiseconds = settings.showCentiseconds
            )

            // 15. Run Discipline Breakdown
            CategoryBreakdownCard(categories = dashboard.categoryBreakdown)

            // 10. Synced Workouts & Health Connect History Feed
            SyncedWorkoutsFeedCard(
                workouts = dashboard.unifiedWorkouts,
                healthState = healthConnectState,
                hasLocalSessions = allSessions.isNotEmpty(),
                onSyncAll = onSyncAllToHealthConnect,
                onOpenHistory = onOpenHistory,
                onShareWorkout = { item ->
                    val match = item.sessionId?.let { targetId ->
                        allSessions.firstOrNull { it.id == targetId }
                    }
                    shareWorkoutHighlight = if (match != null) {
                        val isPb = match.id == best100m?.id ||
                            match.id == best200m?.id ||
                            match.id == best400m?.id
                        HighlightShareData.fromSession(match, isPersonalBest = isPb)
                    } else {
                        HighlightShareData(
                            sessionId = 0L,
                            distance = SprintDistance.LONG_RUN,
                            elapsedTimeMs = item.durationMs,
                            timestampMs = item.timestampMs,
                            distanceMeters = item.distanceMeters,
                            distanceCm = item.distanceMeters.toLong() * 100L,
                            avgPaceSecPerKm = item.avgPaceSecPerKm,
                            caloriesKcal = item.caloriesKcal,
                            notes = item.title
                        )
                    }
                }
            )

            Spacer(modifier = Modifier.height(12.dp))
        }
    }

    if (showGoalsSheet) {
        FitnessGoalModalSheet(
            settings = settings,
            onSaveGoals = onSaveDailyGoals,
            onDismiss = { showGoalsSheet = false }
        )
    }

    if (showWeightDialog) {
        WeightCheckInDialog(
            initialWeightKg = healthConnectState.latestWeightKg,
            onSaveWeight = onLogWeightKg,
            onDismiss = { showWeightDialog = false }
        )
    }

    if (showShareStatsDialog) {
        val statsShareData = remember(dashboard, timeframe) {
            FitnessStatsShareData.fromDashboard(timeframe, dashboard)
        }
        ShareStatsStudioDialog(
            data = statsShareData,
            isShareUnlocked = isShareUnlocked,
            rewardedAdStatus = rewardedAdStatus,
            isNetworkConnected = isNetworkConnected,
            onWatchRewardedAd = onWatchRewardedAd,
            onDismiss = { showShareStatsDialog = false }
        )
    }

    shareWorkoutHighlight?.let { highlight ->
        ShareHighlightStudioDialog(
            data = highlight,
            showCentiseconds = settings.showCentiseconds,
            unlockedTemplateIds = unlockedTemplateIds,
            rewardedAdStatus = rewardedAdStatus,
            isNetworkConnected = isNetworkConnected,
            onWatchAdToUnlockTemplate = onWatchAdToUnlockTemplate,
            onDismiss = { shareWorkoutHighlight = null }
        )
    }
}
