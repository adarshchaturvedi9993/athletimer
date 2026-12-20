package com.luckydev.deltarun.ui.screens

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
import com.luckydev.deltarun.R
import com.luckydev.deltarun.ads.AdLoadStatus
import com.luckydev.deltarun.ads.suppressNextAppOpenFromContext
import com.luckydev.deltarun.data.transfer.DataTransferModalState
import com.luckydev.deltarun.domain.model.AppSettings
import com.luckydev.deltarun.domain.model.FitnessDashboardCalculator
import com.luckydev.deltarun.domain.model.SprintDistance
import com.luckydev.deltarun.domain.model.StopwatchSession
import com.luckydev.deltarun.domain.model.UnifiedWorkoutItem
import com.luckydev.deltarun.engine.StopwatchSessionLogic
import com.luckydev.deltarun.health.HealthConnectUiState
import com.luckydev.deltarun.health.StatsTimeframe
import com.luckydev.deltarun.map.OfflineMapUiState
import com.luckydev.deltarun.share.FitnessStatsShareData
import com.luckydev.deltarun.share.HighlightShareData
import com.luckydev.deltarun.share.HighlightTemplateStyle
import com.luckydev.deltarun.ui.LocalReportRunDialogOpen
import com.luckydev.deltarun.ui.components.BestEffortsAndAchievementsCard
import com.luckydev.deltarun.ui.components.BodyAndWellnessCard
import com.luckydev.deltarun.ui.components.CategoryBreakdownCard
import com.luckydev.deltarun.ui.components.DailyActivityRingsHero
import com.luckydev.deltarun.ui.components.DataTransferDialogs
import com.luckydev.deltarun.ui.components.FitnessGoalModalSheet
import com.luckydev.deltarun.ui.components.FitnessTrendChartCard
import com.luckydev.deltarun.ui.components.PerformancePredictionsCard
import com.luckydev.deltarun.ui.components.RunningProgress12WeekCard
import com.luckydev.deltarun.ui.components.ScrollToTopFab
import com.luckydev.deltarun.ui.components.ShareHighlightStudioDialog
import com.luckydev.deltarun.ui.components.ShareStatsStudioDialog
import com.luckydev.deltarun.ui.components.SyncedWorkoutsFeedCard
import com.luckydev.deltarun.ui.components.WeeklyGoalsAndEffortRow
import com.luckydev.deltarun.ui.components.WeeklyStreakCalendarCard
import com.luckydev.deltarun.ui.components.WeeklyTrainingLogCard
import com.luckydev.deltarun.ui.components.WeightCheckInDialog
import com.luckydev.deltarun.ui.components.scrollParallaxHeader
import com.luckydev.deltarun.ui.screens.settings.openInstagramProfile
import com.luckydev.deltarun.ui.theme.LocalDeltaRunColors
import com.luckydev.deltarun.util.TimeFormatter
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
            // 1. Header with sync badge & quick actions
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .scrollParallaxHeader(scrollState, enabled = settings.animationsEnabled),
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
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        color = colors.surfaceSubtle,
                        shape = CircleShape,
                        border = BorderStroke(0.5.dp, colors.hairline)
                    ) {
                        IconButton(
                            onClick = { openInstagramProfile(context, connectOpenError) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("stats_instagram_button")
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_instagram_logo),
                                contentDescription = stringResource(R.string.instagram_profile_desc),
                                tint = colors.accent,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                    Surface(
                        color = colors.surfaceSubtle,
                        shape = CircleShape,
                        border = BorderStroke(0.5.dp, colors.hairline)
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
                                tint = colors.accent,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                    Surface(
                        color = colors.surfaceSubtle,
                        shape = CircleShape,
                        border = BorderStroke(0.5.dp, colors.hairline)
                    ) {
                        IconButton(
                            onClick = onRefreshHealthConnect,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("stats_refresh_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = stringResource(R.string.stats_refresh_desc),
                                tint = colors.primaryText,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                    Surface(
                        color = colors.surfaceSubtle,
                        shape = CircleShape,
                        border = BorderStroke(0.5.dp, colors.hairline)
                    ) {
                        IconButton(
                            onClick = { showGoalsSheet = true },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("stats_edit_goals_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Edit,
                                contentDescription = stringResource(R.string.stats_edit_goals_cta),
                                tint = colors.accent,
                                modifier = Modifier.size(19.dp)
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
                        val segmentBg by animateColorAsState(
                            targetValue = if (selected) colors.accent else Color.Transparent,
                            animationSpec = tween(if (settings.animationsEnabled) 200 else 0),
                            label = "stats_timeframe_bg_${option.name}"
                        )
                        val segmentText by animateColorAsState(
                            targetValue = if (selected) colors.onAccent else colors.secondaryText,
                            animationSpec = tween(if (settings.animationsEnabled) 180 else 0),
                            label = "stats_timeframe_text_${option.name}"
                        )
                        Surface(
                            onClick = { onSelectTimeframe(option) },
                            shape = RoundedCornerShape(10.dp),
                            color = segmentBg,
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
                                        color = segmentText,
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
                    WeeklyStreakCalendarCard(
                        progress = dashboard.runningProgress
                    )
                }
            )

            AdaptiveStatsCardPair(
                isWide = isWide,
                first = {
                    WeeklyGoalsAndEffortRow(
                        progress = dashboard.runningProgress,
                        currentWeekRange = dashboard.runningProgress.currentWeek?.rangeLabel.orEmpty(),
                        previousWeekRange = dashboard.runningProgress.previousWeek?.rangeLabel.orEmpty(),
                        onEditGoals = { showGoalsSheet = true }
                    )
                },
                second = {
                    WeeklyTrainingLogCard(
                        week = selectedWeek
                    )
                }
            )

            StatsSectionOverline(text = stringResource(R.string.stats_predictions_title))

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

            val ringsSectionTitle = when (timeframe) {
                StatsTimeframe.TODAY -> stringResource(R.string.stats_today_rings_title)
                StatsTimeframe.WEEK_7D -> stringResource(R.string.stats_7d_rings_title)
                StatsTimeframe.MONTH_30D -> stringResource(R.string.stats_30d_rings_title)
            }
            StatsSectionOverline(text = ringsSectionTitle)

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
                }
            )

            AdaptiveStatsCardPair(
                isWide = isWide,
                first = {
                    FitnessTrendChartCard(
                        buckets = dashboard.chartBuckets,
                        settings = settings,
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

            PeriodDataAnalyticsCard(dashboard = dashboard)

            AdaptiveStatsCardPair(
                isWide = isWide,
                first = {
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
                },
                second = {
                    CategoryBreakdownCard(
                        categories = dashboard.categoryBreakdown,
                        timeframe = timeframe
                    )
                }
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
