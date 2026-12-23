package com.virgees.deltarun.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.Contrast
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.virgees.deltarun.R
import com.virgees.deltarun.ads.AdLoadStatus
import com.virgees.deltarun.ads.suppressNextAppOpenFromContext
import com.virgees.deltarun.data.transfer.DataTransferModalState
import com.virgees.deltarun.domain.model.AppSettings
import com.virgees.deltarun.domain.model.FitnessDashboardCalculator
import com.virgees.deltarun.domain.model.SprintDistance
import com.virgees.deltarun.domain.model.StopwatchSession
import com.virgees.deltarun.domain.model.UnifiedWorkoutItem
import com.virgees.deltarun.engine.StopwatchSessionLogic
import com.virgees.deltarun.health.HealthConnectUiState
import com.virgees.deltarun.health.StatsTimeframe
import com.virgees.deltarun.map.OfflineMapUiState
import com.virgees.deltarun.share.FitnessStatsShareData
import com.virgees.deltarun.share.HighlightShareData
import com.virgees.deltarun.share.HighlightTemplateStyle
import com.virgees.deltarun.ui.LocalReportRunDialogOpen
import com.virgees.deltarun.ui.components.BestEffortsAndAchievementsCard
import com.virgees.deltarun.ui.components.BodyAndWellnessCard
import com.virgees.deltarun.ui.components.CategoryBreakdownCard
import com.virgees.deltarun.ui.components.DailyActivityRingsHero
import com.virgees.deltarun.ui.components.DataTransferDialogs
import com.virgees.deltarun.ui.components.FitnessGoalModalSheet
import com.virgees.deltarun.ui.components.FitnessTrendChartCard
import com.virgees.deltarun.ui.components.PerformancePredictionsCard
import com.virgees.deltarun.ui.components.ReferenceBadgeBgDark
import com.virgees.deltarun.ui.components.ReferenceBadgeBorderDark
import com.virgees.deltarun.ui.components.ReferenceBodyMutedDark
import com.virgees.deltarun.ui.components.ReferenceCircularIconButton
import com.virgees.deltarun.ui.components.ReferenceEmeraldBgDark
import com.virgees.deltarun.ui.components.ReferenceEmeraldBright
import com.virgees.deltarun.ui.components.ReferenceInsetBorderDark
import com.virgees.deltarun.ui.components.ReferenceInsetFillDark
import com.virgees.deltarun.ui.components.ReferencePrimaryBtnBorderDark
import com.virgees.deltarun.ui.components.ReferencePrimaryBtnTopDark
import com.virgees.deltarun.ui.components.RunningProgress12WeekCard
import com.virgees.deltarun.ui.components.ScrollToTopFab
import com.virgees.deltarun.ui.components.ShareHighlightStudioDialog
import com.virgees.deltarun.ui.components.ShareStatsStudioDialog
import com.virgees.deltarun.ui.components.SyncedWorkoutsFeedCard
import com.virgees.deltarun.ui.components.WeeklyGoalsAndEffortRow
import com.virgees.deltarun.ui.components.WeeklyStreakCalendarCard
import com.virgees.deltarun.ui.components.WeeklyTrainingLogCard
import com.virgees.deltarun.ui.components.WeightCheckInDialog
import com.virgees.deltarun.ui.components.scrollParallaxHeader
import com.virgees.deltarun.ui.screens.settings.openInstagramProfile
import com.virgees.deltarun.ui.theme.LocalDeltaRunColors
import com.virgees.deltarun.ui.theme.RobotoCondensedFontFamily
import com.virgees.deltarun.util.TimeFormatter
import java.text.NumberFormat
import java.util.Locale
import kotlinx.coroutines.launch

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
    syncedSessionIds: Set<String> = emptySet(),
    offlineMapState: OfflineMapUiState = OfflineMapUiState(),
    onDownloadMap: () -> Unit = {},
    onSyncSingleToHealthConnect: (StopwatchSession) -> Unit = {},
    onUpdateNotes: (Long, String?) -> Unit = { _, _ -> },
    dataTransferState: DataTransferModalState = DataTransferModalState.Idle,
    onPrepareSingleGpxExport: (StopwatchSession, () -> Unit) -> Unit = { _, onReady -> onReady() },
    onExportSingleGpxUri: (StopwatchSession, Uri) -> Unit = { _, _ -> },
    onCancelDataTransfer: () -> Unit = {},
    onDismissDataTransferModal: () -> Unit = {},
    onSuppressNextAppOpen: () -> Unit = {},
    todayLocalHydrationMl: Int = 0,
    isShareUnlocked: Boolean = true,
    unlockedTemplateIds: Set<String> = emptySet(),
    rewardedAdStatus: AdLoadStatus = AdLoadStatus.IDLE,
    isNetworkConnected: Boolean = true,
    onWatchRewardedAd: (onUnlocked: () -> Unit) -> Unit = { it() },
    onWatchAdToUnlockTemplate: (HighlightTemplateStyle, onUnlocked: () -> Unit) -> Unit = { _, onUnlocked -> onUnlocked() },
    onToggleTheme: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = LocalDeltaRunColors.current
    val context = LocalContext.current
    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()
    val showScrollToTop by remember { derivedStateOf { scrollState.value > 460 } }
    val connectOpenError = stringResource(R.string.connect_open_error)
    val numberFmt = remember { NumberFormat.getIntegerInstance(Locale.getDefault()) }
    var showGoalsSheet by remember { mutableStateOf(false) }
    var showWeightDialog by remember { mutableStateOf(false) }
    var showShareStatsDialog by remember { mutableStateOf(false) }
    var shareWorkoutHighlight by remember { mutableStateOf<HighlightShareData?>(null) }
    var selectedWorkoutId by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedWorkoutFallback by remember { mutableStateOf<UnifiedWorkoutItem?>(null) }
    var pendingGpxSession by remember { mutableStateOf<StopwatchSession?>(null) }
    var pendingGpxSessionId by rememberSaveable { mutableStateOf<Long?>(null) }

    val singleGpxLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/gpx+xml")
    ) { uri ->
        val target = pendingGpxSession
            ?: pendingGpxSessionId?.let { id -> allSessions.firstOrNull { it.id == id } }
        pendingGpxSession = null
        pendingGpxSessionId = null
        if (uri != null && target != null) {
            onExportSingleGpxUri(target, uri)
        }
    }

    val dashboard = remember(
        timeframe,
        healthConnectState,
        allSessions,
        syncedSessionIds,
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
            localTodayHydrationMl = todayLocalHydrationMl,
            syncedSessionIds = syncedSessionIds
        )
    }
    val selectedWorkout = remember(selectedWorkoutId, dashboard.unifiedWorkouts, selectedWorkoutFallback) {
        selectedWorkoutId?.let { id ->
            dashboard.unifiedWorkouts.firstOrNull { it.id == id }
                ?: selectedWorkoutFallback?.takeIf { it.id == id }
        }
    }

    val weeksCount = dashboard.runningProgress.weeklyPoints12W.size
    var selectedWeekIdx by remember(weeksCount) {
        mutableIntStateOf((weeksCount - 1).coerceAtLeast(0))
    }
    val selectedWeek = dashboard.runningProgress.weeklyPoints12W.getOrNull(selectedWeekIdx)
        ?: dashboard.runningProgress.currentWeek

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val isWide = maxWidth >= 700.dp
        Column(
            modifier = Modifier
                .widthIn(max = if (isWide) 1040.dp else 620.dp)
                .fillMaxSize()
                .verticalScroll(scrollState)
                .animateContentSize(
                    animationSpec = if (settings.animationsEnabled) spring(dampingRatio = 0.85f, stiffness = 420f) else snap()
                )
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Reference Header with live pill badge & circular quick actions
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .scrollParallaxHeader(scrollState, enabled = settings.animationsEnabled),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.stats_screen_title).uppercase(),
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontFamily = RobotoCondensedFontFamily,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                            color = if (colors.isDark) Color(0xFFF6ECE8) else colors.primaryText
                        )
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val isLive = dashboard.isHealthConnectLive
                        val badgeBg = when {
                            isLive && colors.isDark -> ReferenceEmeraldBgDark
                            isLive -> ReferenceEmeraldBright.copy(alpha = 0.14f)
                            colors.isDark -> ReferenceBadgeBgDark
                            else -> colors.surfaceSubtle
                        }
                        val badgeBorder = when {
                            isLive && colors.isDark -> ReferenceEmeraldBright.copy(alpha = 0.55f)
                            isLive -> colors.success.copy(alpha = 0.55f)
                            colors.isDark -> ReferenceBadgeBorderDark
                            else -> colors.hairline
                        }
                        val badgeInk = when {
                            isLive && colors.isDark -> ReferenceEmeraldBright
                            isLive -> colors.success
                            colors.isDark -> ReferenceBodyMutedDark
                            else -> colors.secondaryText
                        }
                        Surface(
                            color = badgeBg,
                            shape = CircleShape,
                            border = BorderStroke(0.75.dp, badgeBorder)
                        ) {
                            Text(
                                text = if (isLive) {
                                    "● ${stringResource(R.string.stats_badge_hc_live)}"
                                } else {
                                    stringResource(R.string.stats_badge_local_tracker)
                                },
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = RobotoCondensedFontFamily,
                                    color = badgeInk,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp,
                                    letterSpacing = 0.6.sp
                                ),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (onToggleTheme != null) {
                        ReferenceCircularIconButton(
                            icon = Icons.Outlined.Contrast,
                            contentDescription = stringResource(R.string.settings_theme_label),
                            onClick = onToggleTheme,
                            visualSize = 36.dp
                        )
                    }
                    ReferenceCircularIconButton(
                        icon = Icons.Filled.Refresh,
                        contentDescription = stringResource(R.string.stats_refresh_desc),
                        onClick = onRefreshHealthConnect,
                        visualSize = 36.dp,
                        modifier = Modifier.testTag("stats_refresh_button")
                    )
                    Surface(
                        onClick = onSyncAllToHealthConnect,
                        shape = CircleShape,
                        color = if (colors.isDark) ReferencePrimaryBtnTopDark else colors.accent,
                        border = if (colors.isDark) BorderStroke(0.75.dp, ReferencePrimaryBtnBorderDark.copy(alpha = 0.7f)) else null,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("stats_sync_header_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Sync,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "SYNC",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = RobotoCondensedFontFamily,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.7.sp,
                                    fontSize = 11.sp
                                ),
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // 2. Health Connect CTA Banner when disconnected / needs permissions / update
            val hcBannerAnimMs = if (settings.animationsEnabled) 220 else 0
            AnimatedVisibility(
                visible = !healthConnectState.hasAllPermissions,
                enter = fadeIn(tween(hcBannerAnimMs)) + expandVertically(tween(hcBannerAnimMs)),
                exit = fadeOut(tween(hcBannerAnimMs)) + shrinkVertically(tween(hcBannerAnimMs))
            ) {
                HealthConnectBannerCard(
                    healthState = healthConnectState,
                    onConnectClick = onRequestHealthConnectPermissions,
                    onOpenSettings = onOpenHealthConnectSettings
                )
            }

            // 3. Timeframe Pill Segmented Control + GOALS Pill + Share Icon (matching 26_fitness_stats.png)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (colors.isDark) ReferenceInsetFillDark else colors.surfaceSubtle,
                    border = BorderStroke(1.dp, if (colors.isDark) ReferenceInsetBorderDark else colors.hairline),
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        StatsTimeframe.entries.forEach { option ->
                            val selected = option == timeframe
                            val segmentBg by animateColorAsState(
                                targetValue = when {
                                    selected && colors.isDark -> ReferencePrimaryBtnTopDark
                                    selected -> colors.accent
                                    else -> Color.Transparent
                                },
                                animationSpec = tween(if (settings.animationsEnabled) 200 else 0),
                                label = "stats_timeframe_bg_${option.name}"
                            )
                            val segmentText by animateColorAsState(
                                targetValue = when {
                                    selected -> Color.White
                                    colors.isDark -> ReferenceBodyMutedDark
                                    else -> colors.secondaryText
                                },
                                animationSpec = tween(if (settings.animationsEnabled) 180 else 0),
                                label = "stats_timeframe_text_${option.name}"
                            )
                            Surface(
                                onClick = { onSelectTimeframe(option) },
                                shape = CircleShape,
                                color = segmentBg,
                                border = if (selected && colors.isDark) BorderStroke(0.75.dp, ReferencePrimaryBtnBorderDark.copy(alpha = 0.7f)) else null,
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
                                        text = when (option) {
                                            StatsTimeframe.TODAY -> "DAY"
                                            StatsTimeframe.WEEK_7D -> "WEEK"
                                            StatsTimeframe.MONTH_30D -> "MONTH"
                                        },
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontFamily = RobotoCondensedFontFamily,
                                            color = segmentText,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 0.6.sp
                                        ),
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }

                Surface(
                    onClick = { showGoalsSheet = true },
                    shape = CircleShape,
                    color = if (colors.isDark) ReferenceBadgeBgDark else colors.surfaceSubtle,
                    border = BorderStroke(1.dp, if (colors.isDark) ReferenceBadgeBorderDark else colors.hairline),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("stats_edit_goals_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Tune,
                            contentDescription = null,
                            tint = if (colors.isDark) Color(0xFFF6ECE8) else colors.primaryText,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = stringResource(R.string.stats_goals_pill_cta).uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = RobotoCondensedFontFamily,
                                color = if (colors.isDark) Color(0xFFF6ECE8) else colors.primaryText,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.6.sp
                            ),
                            maxLines = 1
                        )
                    }
                }

                ReferenceCircularIconButton(
                    icon = Icons.Filled.Share,
                    contentDescription = stringResource(R.string.action_share_card),
                    onClick = { showShareStatsDialog = true },
                    visualSize = 36.dp,
                    modifier = Modifier.testTag("stats_share_button")
                )
            }

            // 4. Activity Rings Hero (matching top of 26_fitness_stats.png)
            val dashPlaceholder = stringResource(R.string.dash_placeholder)
            AdaptiveStatsCardPair(
                isWide = isWide,
                first = {
                    DailyActivityRingsHero(
                        dashboard = dashboard,
                        settings = settings,
                        animationsEnabled = settings.animationsEnabled,
                        onEditGoals = { showGoalsSheet = true }
                    )
                },
                second = {
                    FitnessTrendChartCard(
                        buckets = dashboard.chartBuckets,
                        settings = settings,
                        timeframe = timeframe
                    )
                }
            )

            // 5. Discipline Mix (Donut Chart) & Body, Heart & Recovery
            AdaptiveStatsCardPair(
                isWide = isWide,
                first = {
                    CategoryBreakdownCard(
                        categories = dashboard.categoryBreakdown,
                        timeframe = timeframe
                    )
                },
                second = {
                    BodyAndWellnessCard(
                        dashboard = dashboard,
                        healthState = healthConnectState,
                        settings = settings,
                        onLogHydrationMl = onLogHydrationMl,
                        onOpenWeightDialog = { showWeightDialog = true },
                        onRequestHealthConnect = onRequestHealthConnectPermissions
                    )
                }
            )

            // 6. Readiness & Personal Bests
            StatsSectionOverline(text = stringResource(R.string.stats_predictions_title))

            AdaptiveStatsCardPair(
                isWide = isWide,
                first = {
                    WeeklyStreakCalendarCard(
                        progress = dashboard.runningProgress
                    )
                },
                second = {
                    WeeklyGoalsAndEffortRow(
                        progress = dashboard.runningProgress,
                        currentWeekRange = dashboard.runningProgress.currentWeek?.rangeLabel.orEmpty(),
                        previousWeekRange = dashboard.runningProgress.previousWeek?.rangeLabel.orEmpty(),
                        onEditGoals = { showGoalsSheet = true }
                    )
                }
            )

            AdaptiveStatsCardPair(
                isWide = isWide,
                first = {
                    PerformancePredictionsCard(
                        predictions = dashboard.runningProgress.racePredictions5k10k
                    )
                },
                second = {
                    BestEffortsAndAchievementsCard(
                        bestEfforts = dashboard.runningProgress.bestEfforts,
                        achievements = dashboard.runningProgress.achievements,
                        unlockedCount = dashboard.runningProgress.unlockedAchievementsCount
                    )
                }
            )

            AdaptiveStatsCardPair(
                isWide = isWide,
                first = {
                    RunningProgress12WeekCard(
                        progress = dashboard.runningProgress,
                        selectedWeekIdx = selectedWeekIdx,
                        onSelectWeekIdx = { selectedWeekIdx = it }
                    )
                },
                second = {
                    WeeklyTrainingLogCard(
                        week = selectedWeek
                    )
                }
            )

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
                onShareSummary = { showShareStatsDialog = true },
                stepsDeltaPercent = dashboard.periodStepsDeltaPercent,
                distanceDeltaPercent = dashboard.periodDistanceDeltaPercent,
                caloriesDeltaPercent = dashboard.periodCaloriesDeltaPercent,
                workoutsDeltaPercent = dashboard.periodWorkoutsDeltaPercent
            )

            PeriodDataAnalyticsCard(dashboard = dashboard)

            PerformanceReadinessCard(
                consistencyScore = dashboard.periodAnalytics.consistencyScore,
                estimatedVo2Max = dashboard.periodAnalytics.estimatedVo2Max,
                fitnessTier = dashboard.periodAnalytics.fitnessTier,
                recoveryHours = dashboard.periodAnalytics.recoveryHoursRecommended,
                best100m = best100m,
                best200m = best200m,
                best400m = best400m,
                showCentiseconds = settings.showCentiseconds
            )

            // Synced Workouts & Health Connect History Feed
            SyncedWorkoutsFeedCard(
                workouts = dashboard.unifiedWorkouts,
                healthState = healthConnectState,
                hasLocalSessions = allSessions.isNotEmpty(),
                unsyncedCount = dashboard.unsyncedLocalWorkoutsCount,
                onSyncAll = onSyncAllToHealthConnect,
                onOpenHistory = onOpenHistory,
                onRetrySync = onSyncAllToHealthConnect,
                onWorkoutClick = { item ->
                    selectedWorkoutId = item.id
                    selectedWorkoutFallback = item
                },
                onShareWorkout = { item ->
                    val match = item.sessionId?.let { targetId ->
                        allSessions.firstOrNull { it.id == targetId }
                    }
                    shareWorkoutHighlight = if (match != null) {
                        val isPb = match.id == best100m?.id ||
                            match.id == best200m?.id ||
                            match.id == best400m?.id ||
                            match.id in StopwatchSessionLogic.findCustomPersonalBestIds(allSessions)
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

            Spacer(modifier = Modifier.height(16.dp))
        }

        ScrollToTopFab(
            visible = showScrollToTop,
            animationsEnabled = settings.animationsEnabled,
            onClick = { scope.launch { scrollState.animateScrollTo(0) } },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = 20.dp),
            testTag = "stats_scroll_top_button"
        )
    }

    val reportDialogOpen = LocalReportRunDialogOpen.current
    val anyStatsModalOpen = showGoalsSheet ||
        showWeightDialog ||
        showShareStatsDialog ||
        shareWorkoutHighlight != null ||
        selectedWorkout != null ||
        dataTransferState !is DataTransferModalState.Idle
    DisposableEffect(anyStatsModalOpen) {
        reportDialogOpen("stats_dialogs", anyStatsModalOpen)
        onDispose { reportDialogOpen("stats_dialogs", false) }
    }

    selectedWorkout?.let { workoutItem ->
        val matchedSession = workoutItem.sessionId?.let { sid ->
            allSessions.firstOrNull { it.id == sid }
        }
        StatsWorkoutDetailSheet(
            workout = workoutItem,
            session = matchedSession,
            allSessions = allSessions,
            best100m = best100m,
            best200m = best200m,
            best400m = best400m,
            settings = settings,
            offlineMapState = offlineMapState,
            isHealthConnectSyncing = healthConnectState.isSyncing,
            onDownloadMap = onDownloadMap,
            onSyncWorkoutNow = onSyncSingleToHealthConnect,
            onUpdateNotes = onUpdateNotes,
            onShareWorkout = { shareData ->
                shareWorkoutHighlight = shareData
            },
            onExportGpx = { targetSession ->
                onPrepareSingleGpxExport(targetSession) {
                    pendingGpxSession = targetSession
                    pendingGpxSessionId = targetSession.id
                    val safeDate = targetSession.sessionDate.ifBlank { "run" }
                    onSuppressNextAppOpen()
                    suppressNextAppOpenFromContext(context)
                    singleGpxLauncher.launch("deltarun_run_${safeDate}.gpx")
                }
            },
            onToggleTheme = onToggleTheme,
            onDismiss = {
                selectedWorkoutId = null
                selectedWorkoutFallback = null
            }
        )
    }

    if (showGoalsSheet) {
        FitnessGoalModalSheet(
            settings = settings,
            onSaveGoals = onSaveDailyGoals,
            onToggleTheme = onToggleTheme,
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
            onToggleTheme = onToggleTheme,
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
            onToggleTheme = onToggleTheme,
            onDismiss = { shareWorkoutHighlight = null }
        )
    }

    DataTransferDialogs(
        state = dataTransferState,
        onCancelTransfer = onCancelDataTransfer,
        onChooseMerge = {},
        onRequestReplace = {},
        onBackToRestoreOptions = {},
        onConfirmReplace = {},
        onDismiss = onDismissDataTransferModal
    )
}

@Composable
private fun AdaptiveStatsCardPair(
    isWide: Boolean,
    first: @Composable () -> Unit,
    second: @Composable () -> Unit
) {
    if (isWide) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(modifier = Modifier.weight(1f)) { first() }
            Box(modifier = Modifier.weight(1f)) { second() }
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            first()
            second()
        }
    }
}
