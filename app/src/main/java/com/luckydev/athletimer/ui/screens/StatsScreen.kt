package com.luckydev.athletimer.ui.screens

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Terrain
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.luckydev.athletimer.R
import com.luckydev.athletimer.ads.AdLoadStatus
import com.luckydev.athletimer.domain.model.AppSettings
import com.luckydev.athletimer.domain.model.FitnessDashboardCalculator
import com.luckydev.athletimer.domain.model.SprintDistance
import com.luckydev.athletimer.domain.model.StopwatchSession
import com.luckydev.athletimer.health.HealthConnectAvailability
import com.luckydev.athletimer.health.HealthConnectUiState
import com.luckydev.athletimer.health.StatsTimeframe
import com.luckydev.athletimer.map.TileLookupResult
import com.luckydev.athletimer.share.FitnessStatsShareData
import com.luckydev.athletimer.share.HighlightShareData
import androidx.compose.runtime.mutableIntStateOf
import com.luckydev.athletimer.ui.components.BestEffortsAndAchievementsCard
import com.luckydev.athletimer.ui.components.BodyAndWellnessCard
import com.luckydev.athletimer.ui.components.CategoryBreakdownCard
import com.luckydev.athletimer.ui.components.DailyActivityRingsHero
import com.luckydev.athletimer.ui.components.FitnessGoalModalSheet
import com.luckydev.athletimer.ui.components.FitnessTrendChartCard
import com.luckydev.athletimer.ui.components.PerformancePredictionsCard
import com.luckydev.athletimer.ui.components.RunningProgress12WeekCard
import com.luckydev.athletimer.ui.components.ShareHighlightStudioDialog
import com.luckydev.athletimer.ui.components.ShareStatsStudioDialog
import com.luckydev.athletimer.ui.components.SyncedWorkoutsFeedCard
import com.luckydev.athletimer.ui.components.WeeklyGoalsAndEffortRow
import com.luckydev.athletimer.ui.components.WeeklyStreakCalendarCard
import com.luckydev.athletimer.ui.components.WeeklyTrainingLogCard
import com.luckydev.athletimer.ui.components.WeightCheckInDialog
import com.luckydev.athletimer.ui.theme.BebasNeueFontFamily
import com.luckydev.athletimer.ui.theme.LocalAthletimerColors
import com.luckydev.athletimer.util.TimeFormatter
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
    tileLookup: (Int, Int, Int) -> TileLookupResult? = { _, _, _ -> null },
    isShareUnlocked: Boolean = true,
    rewardedAdStatus: AdLoadStatus = AdLoadStatus.IDLE,
    isNetworkConnected: Boolean = true,
    onWatchRewardedAd: (onUnlocked: () -> Unit) -> Unit = { it() },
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
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = stringResource(R.string.stats_screen_title),
                        style = TextStyle(
                            fontFamily = BebasNeueFontFamily,
                            fontSize = 32.sp,
                            letterSpacing = 1.6.sp,
                            color = colors.primaryText
                        )
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val badgeTint = if (dashboard.isHealthConnectLive) colors.success else colors.secondaryAccent
                        Surface(
                            color = badgeTint.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, badgeTint.copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = if (dashboard.isHealthConnectLive) {
                                    stringResource(R.string.stats_badge_hc_live)
                                } else {
                                    stringResource(R.string.stats_badge_local_tracker)
                                },
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = badgeTint,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 9.5.sp,
                                    letterSpacing = 0.7.sp
                                ),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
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
                                    fontWeight = FontWeight.Bold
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
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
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

            // 3. Timeframe Selector Pills (Today / 7 Days / 30 Days)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatsTimeframe.entries.forEach { option ->
                    val selected = option == timeframe
                    Surface(
                        onClick = { onSelectTimeframe(option) },
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) colors.accent else colors.cardBackground,
                        border = BorderStroke(1.dp, if (selected) colors.accent else colors.divider),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("stats_timeframe_${option.name.lowercase(Locale.US)}")
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = option.label,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    color = if (selected) {
                                        if (colors.isDark) colors.background else Color.White
                                    } else {
                                        colors.primaryText
                                    },
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.8.sp
                                )
                            )
                        }
                    }
                }
            }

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
            tileLookup = tileLookup,
            isShareUnlocked = isShareUnlocked,
            rewardedAdStatus = rewardedAdStatus,
            isNetworkConnected = isNetworkConnected,
            onWatchRewardedAd = onWatchRewardedAd,
            onDismiss = { shareWorkoutHighlight = null }
        )
    }
}

@Composable
private fun HealthConnectBannerCard(
    healthState: HealthConnectUiState,
    onConnectClick: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val colors = LocalAthletimerColors.current
    val primaryContentColor = if (colors.isDark) colors.background else Color.White
    val statusText = when {
        healthState.availability == HealthConnectAvailability.NOT_SUPPORTED ->
            stringResource(R.string.stats_hc_banner_unsupported)
        healthState.availability == HealthConnectAvailability.PROVIDER_UPDATE_REQUIRED ->
            stringResource(R.string.stats_hc_banner_install)
        healthState.grantedPermissionsCount > 0 ->
            stringResource(
                R.string.stats_hc_banner_partial,
                healthState.grantedPermissionsCount,
                healthState.totalPermissionsCount
            )
        else -> stringResource(R.string.stats_hc_banner_connect)
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = colors.maroonSurface.copy(alpha = if (colors.isDark) 0.45f else 0.12f),
        border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("stats_hc_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Favorite,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.bodySmall.copy(color = colors.primaryText)
                )
            }

            if (healthState.availability != HealthConnectAvailability.NOT_SUPPORTED) {
                Button(
                    onClick = if (healthState.canLaunchPermissionFlow) onConnectClick else onOpenSettings,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accent,
                        contentColor = primaryContentColor
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("stats_connect_hc_button")
                ) {
                    Text(
                        text = if (healthState.needsInstallOrUpdate) {
                            stringResource(R.string.bg_perm_hc_install)
                        } else {
                            stringResource(R.string.stats_connect_cta)
                        },
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun PeriodTelemetryGrid(
    timeframe: StatsTimeframe,
    stepsText: String,
    distanceText: String,
    caloriesText: String,
    activeMinText: String,
    workoutsText: String,
    elevationText: String,
    avgPaceText: String,
    peakSpeedText: String,
    cadenceText: String,
    avgStepsDayText: String,
    onShareSummary: () -> Unit
) {
    val colors = LocalAthletimerColors.current
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = colors.cardBackground,
        border = BorderStroke(1.dp, colors.divider),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("stats_period_telemetry_grid")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.stats_period_summary_format, timeframe.label),
                    style = TextStyle(
                        fontFamily = BebasNeueFontFamily,
                        fontSize = 20.sp,
                        letterSpacing = 1.2.sp,
                        color = colors.primaryText
                    )
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = avgStepsDayText,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = colors.secondaryText,
                            fontFeatureSettings = "tnum"
                        )
                    )
                    Surface(
                        onClick = onShareSummary,
                        shape = RoundedCornerShape(50),
                        color = colors.accent.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.45f)),
                        modifier = Modifier.testTag("stats_summary_share_chip")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Share,
                                contentDescription = stringResource(R.string.action_share_card),
                                tint = colors.accent,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = stringResource(R.string.action_share_card),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = colors.accent,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp
                                )
                            )
                        }
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MetricCell(Icons.Filled.DirectionsRun, stringResource(R.string.stats_metric_steps), stepsText, Modifier.weight(1f))
                MetricCell(Icons.Filled.Route, stringResource(R.string.stats_metric_distance), distanceText, Modifier.weight(1f))
                MetricCell(Icons.Filled.LocalFireDepartment, stringResource(R.string.stats_metric_calories), caloriesText, Modifier.weight(1f))
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MetricCell(Icons.Filled.Timer, stringResource(R.string.stats_metric_active_min_full), activeMinText, Modifier.weight(1f))
                MetricCell(Icons.Filled.Bolt, stringResource(R.string.stats_metric_workouts), workoutsText, Modifier.weight(1f))
                MetricCell(Icons.Filled.Terrain, stringResource(R.string.stats_metric_elevation), elevationText, Modifier.weight(1f))
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MetricCell(Icons.Filled.Speed, stringResource(R.string.widget_preview_avg_pace), avgPaceText, Modifier.weight(1f))
                MetricCell(Icons.Filled.Speed, stringResource(R.string.stats_metric_top_speed), peakSpeedText, Modifier.weight(1f))
                MetricCell(Icons.Filled.DirectionsRun, stringResource(R.string.widget_preview_cadence), cadenceText, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun MetricCell(
    icon: ImageVector,
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val colors = LocalAthletimerColors.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = colors.secondaryBackground,
        border = BorderStroke(1.dp, colors.divider)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = colors.secondaryAccent,
                    modifier = Modifier.size(12.dp)
                )
                Text(
                    text = label,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = colors.secondaryText,
                        fontSize = 9.5.sp,
                        letterSpacing = 0.5.sp
                    )
                )
            }
            Text(
                text = value,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = TextStyle(
                    fontFamily = BebasNeueFontFamily,
                    fontSize = 18.sp,
                    fontFeatureSettings = "tnum",
                    color = colors.primaryText
                )
            )
        }
    }
}

@Composable
private fun PerformanceReadinessCard(
    consistencyScore: Int,
    estimatedVo2Max: Int,
    fitnessTier: String,
    recoveryHours: Int,
    best100m: StopwatchSession?,
    best200m: StopwatchSession?,
    best400m: StopwatchSession?,
    showCentiseconds: Boolean
) {
    val colors = LocalAthletimerColors.current
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = colors.cardBackground,
        border = BorderStroke(1.dp, colors.divider),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("stats_readiness_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.stats_readiness_title),
                    style = TextStyle(
                        fontFamily = BebasNeueFontFamily,
                        fontSize = 20.sp,
                        letterSpacing = 1.2.sp,
                        color = colors.primaryText
                    )
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = colors.accent.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.4f))
                ) {
                    Text(
                        text = fitnessTier,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = colors.accent,
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.5.sp
                        ),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            val dashPlaceholder = stringResource(R.string.dash_placeholder)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MetricCell(
                    icon = Icons.Filled.Bolt,
                    label = stringResource(R.string.pro_label_consistency),
                    value = if (consistencyScore > 0) stringResource(R.string.percent_format, consistencyScore) else dashPlaceholder,
                    modifier = Modifier.weight(1f)
                )
                MetricCell(
                    icon = Icons.Filled.Favorite,
                    label = stringResource(R.string.stats_metric_est_vo2max),
                    value = if (estimatedVo2Max > 0) estimatedVo2Max.toString() else dashPlaceholder,
                    modifier = Modifier.weight(1f)
                )
                MetricCell(
                    icon = Icons.Filled.Timer,
                    label = stringResource(R.string.stats_metric_recovery),
                    value = stringResource(R.string.stats_recovery_hours_format, recoveryHours),
                    modifier = Modifier.weight(1f)
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MetricCell(
                    icon = Icons.Filled.Timer,
                    label = stringResource(R.string.personal_best_100m),
                    value = best100m?.let { TimeFormatter.formatStopwatch(it.elapsedTimeMs, showCentiseconds) } ?: dashPlaceholder,
                    modifier = Modifier.weight(1f)
                )
                MetricCell(
                    icon = Icons.Filled.Timer,
                    label = stringResource(R.string.personal_best_200m),
                    value = best200m?.let { TimeFormatter.formatStopwatch(it.elapsedTimeMs, showCentiseconds) } ?: dashPlaceholder,
                    modifier = Modifier.weight(1f)
                )
                MetricCell(
                    icon = Icons.Filled.Timer,
                    label = stringResource(R.string.personal_best_400m),
                    value = best400m?.let { TimeFormatter.formatStopwatch(it.elapsedTimeMs, showCentiseconds) } ?: dashPlaceholder,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
