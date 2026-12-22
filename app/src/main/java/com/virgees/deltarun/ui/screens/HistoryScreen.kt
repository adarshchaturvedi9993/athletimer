package com.virgees.deltarun.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Contrast
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.android.gms.ads.nativead.NativeAd
import com.virgees.deltarun.R
import com.virgees.deltarun.ads.AdLoadStatus
import com.virgees.deltarun.ads.DeltaRunNativeAdCard
import com.virgees.deltarun.ads.suppressNextAppOpenFromContext
import com.virgees.deltarun.config.LocalFeatureFlagsProvider
import com.virgees.deltarun.data.transfer.DataTransferModalState
import com.virgees.deltarun.domain.model.AppSettings
import com.virgees.deltarun.domain.model.StopwatchSession
import com.virgees.deltarun.engine.StopwatchSessionLogic
import com.virgees.deltarun.map.OfflineMapUiState
import com.virgees.deltarun.share.HighlightShareData
import com.virgees.deltarun.share.HighlightTemplateStyle
import com.virgees.deltarun.ui.HistoryFilter
import com.virgees.deltarun.ui.HistoryUiState
import com.virgees.deltarun.ui.LocalReportRunDialogOpen
import com.virgees.deltarun.ui.components.DataTransferDialogs
import com.virgees.deltarun.ui.components.ProAnalyticsCard
import com.virgees.deltarun.ui.components.ReferenceAppIconBadge
import com.virgees.deltarun.ui.components.ReferenceBodyMutedDark
import com.virgees.deltarun.ui.components.ReferenceCircularIconButton
import com.virgees.deltarun.ui.components.ScrollToTopFab
import com.virgees.deltarun.ui.components.ShareHighlightStudioDialog
import com.virgees.deltarun.ui.screens.history.DeleteSessionConfirmDialog
import com.virgees.deltarun.ui.screens.history.EmptyHistoryState
import com.virgees.deltarun.ui.screens.history.HistoryFiltersRow
import com.virgees.deltarun.ui.screens.history.HistoryLongestRunCard
import com.virgees.deltarun.ui.screens.history.HistoryPersonalBestSection
import com.virgees.deltarun.ui.screens.history.HistoryRecordCard
import com.virgees.deltarun.ui.screens.history.HistorySessionDetailSheet
import com.virgees.deltarun.ui.screens.history.LoadingHistoryState
import com.virgees.deltarun.ui.screens.history.RouteReplayDialog
import com.virgees.deltarun.ui.theme.LocalDeltaRunColors
import com.virgees.deltarun.ui.theme.RobotoCondensedFontFamily
import kotlinx.coroutines.launch

@Composable
fun HistoryScreen(
    sessions: List<StopwatchSession>,
    allSessions: List<StopwatchSession> = sessions,
    allSessionsCount: Int,
    activeFilter: HistoryFilter,
    settings: AppSettings,
    best100m: StopwatchSession?,
    best200m: StopwatchSession?,
    best400m: StopwatchSession?,
    longestRunSession: StopwatchSession?,
    totalLongRunMeters: Int,
    isFocusModeActive: Boolean,
    proInsightsUnlocked: Boolean,
    historyUiState: HistoryUiState = if (sessions.isEmpty()) {
        HistoryUiState.Empty(hasAnySessions = allSessionsCount > 0)
    } else {
        HistoryUiState.Content(sessions)
    },
    rewardedAdStatus: AdLoadStatus = AdLoadStatus.IDLE,
    isNetworkConnected: Boolean = true,
    isSdkInitialized: Boolean = true,
    cachedNativeAd: NativeAd? = null,
    offlineMapState: OfflineMapUiState = OfflineMapUiState(),
    unlockedTemplateIds: Set<String> = emptySet(),
    onWatchAdToUnlockTemplate: (HighlightTemplateStyle, onUnlocked: () -> Unit) -> Unit = { _, onUnlocked -> onUnlocked() },
    onDownloadMap: () -> Unit = {},
    onRequestNativeLoad: (() -> Unit)? = null,
    onUnlockProInsights: () -> Unit,
    onExportCsv: () -> Unit,
    onSelectFilter: (HistoryFilter) -> Unit,
    onUpdateNotes: (Long, String?) -> Unit,
    onDeleteSession: (Long) -> Unit,
    onStartRunning: () -> Unit,
    dataTransferState: DataTransferModalState = DataTransferModalState.Idle,
    onPrepareSingleGpxExport: (StopwatchSession, () -> Unit) -> Unit = { _, onReady -> onReady() },
    onExportSingleGpxUri: (StopwatchSession, Uri) -> Unit = { _, _ -> },
    onCancelDataTransfer: () -> Unit = {},
    onDismissDataTransferModal: () -> Unit = {},
    onSuppressNextAppOpen: () -> Unit = {},
    syncedHealthConnectSessionIds: Set<String> = emptySet(),
    onSyncSingleHealthConnect: (StopwatchSession) -> Unit = {},
    onToggleTheme: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = LocalDeltaRunColors.current
    val context = LocalContext.current
    val featureFlags = LocalFeatureFlagsProvider.current
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val showScrollToTop by remember { derivedStateOf { listState.firstVisibleItemIndex >= 2 } }
    var selectedSessionId by rememberSaveable { mutableStateOf<Long?>(null) }
    var selectedSessionFallback by remember { mutableStateOf<StopwatchSession?>(null) }
    val selectedSession = remember(selectedSessionId, allSessions, sessions, selectedSessionFallback) {
        selectedSessionId?.let { id ->
            allSessions.firstOrNull { it.id == id }
                ?: sessions.firstOrNull { it.id == id }
                ?: selectedSessionFallback?.takeIf { it.id == id }
        }
    }
    val openSessionDetail: (StopwatchSession) -> Unit = { session ->
        selectedSessionId = session.id
        selectedSessionFallback = session
    }
    var pendingDeleteSession by remember { mutableStateOf<StopwatchSession?>(null) }
    var shareTargetData by remember { mutableStateOf<HighlightShareData?>(null) }
    var replaySessionId by rememberSaveable { mutableStateOf<Long?>(null) }
    var replaySessionFallback by remember { mutableStateOf<StopwatchSession?>(null) }
    val replaySession = remember(replaySessionId, allSessions, sessions, replaySessionFallback) {
        replaySessionId?.let { id ->
            allSessions.firstOrNull { it.id == id }
                ?: sessions.firstOrNull { it.id == id }
                ?: replaySessionFallback?.takeIf { it.id == id }
        }
    }
    val openRouteReplay: (StopwatchSession) -> Unit = { target ->
        replaySessionId = target.id
        replaySessionFallback = target
    }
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

    val bestIds = remember(best100m, best200m, best400m, longestRunSession, allSessions) {
        setOfNotNull(best100m?.id, best200m?.id, best400m?.id, longestRunSession?.id) +
            StopwatchSessionLogic.findCustomPersonalBestIds(allSessions)
    }

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val isWide = maxWidth >= 700.dp
        val pbSectionContent: @Composable () -> Unit = {
            HistoryPersonalBestSection(
                best100m = best100m,
                best200m = best200m,
                best400m = best400m,
                showCentiseconds = settings.showCentiseconds,
                onSelectSession = openSessionDetail
            )
        }
        val longestRunCardContent: @Composable () -> Unit = {
            HistoryLongestRunCard(
                longestRunSession = longestRunSession,
                totalLongRunMeters = totalLongRunMeters,
                onSelectSession = openSessionDetail
            )
        }
        val proAnalyticsContent: @Composable () -> Unit = {
            ProAnalyticsCard(
                proInsightsUnlocked = proInsightsUnlocked,
                sessions = allSessions,
                best100m = best100m,
                best200m = best200m,
                best400m = best400m,
                hasSessions = allSessionsCount > 0,
                rewardedAdStatus = rewardedAdStatus,
                isNetworkConnected = isNetworkConnected,
                onUnlockClick = onUnlockProInsights,
                onExportCsvClick = onExportCsv
            )
        }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .widthIn(max = if (isWide) 1040.dp else 620.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.animateContentSize(
                        animationSpec = if (settings.animationsEnabled) spring() else snap()
                    )
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.history_title).uppercase(),
                                style = MaterialTheme.typography.headlineLarge.copy(
                                    fontFamily = RobotoCondensedFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 28.sp,
                                    lineHeight = 30.sp,
                                    letterSpacing = 0.8.sp,
                                    color = if (colors.isDark) androidx.compose.ui.graphics.Color(0xFFF6ECE8) else colors.primaryText
                                )
                            )
                            Text(
                                text = stringResource(R.string.history_subtitle).uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = RobotoCondensedFontFamily,
                                    color = if (colors.isDark) ReferenceBodyMutedDark else colors.secondaryText,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    letterSpacing = 0.9.sp
                                )
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (onToggleTheme != null) {
                                ReferenceCircularIconButton(
                                    icon = Icons.Outlined.Contrast,
                                    contentDescription = stringResource(R.string.cooldown_toggle_theme_desc),
                                    onClick = onToggleTheme,
                                    visualSize = 40.dp
                                )
                            }
                            ReferenceAppIconBadge(size = 40.dp)
                        }
                    }
                }
            }

            if (isWide) {
                item {
                    HistoryFiltersRow(
                        activeFilter = activeFilter,
                        onSelectFilter = onSelectFilter
                    )
                }
                item(key = "history_pb_and_pro_wide") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Box(modifier = Modifier.weight(1f)) { pbSectionContent() }
                        Box(modifier = Modifier.weight(1f)) { proAnalyticsContent() }
                    }
                }
            } else {
                item {
                    HistoryFiltersRow(
                        activeFilter = activeFilter,
                        onSelectFilter = onSelectFilter
                    )
                }
                item {
                    pbSectionContent()
                }
            }

            when (historyUiState) {
                HistoryUiState.Loading -> {
                    item(key = "history_loading") {
                        LoadingHistoryState()
                    }
                }

                is HistoryUiState.Empty -> {
                    item(key = "history_empty") {
                        EmptyHistoryState(
                            hasAnySessions = historyUiState.hasAnySessions || allSessionsCount > 0,
                            onStartRunning = onStartRunning,
                            onShowAll = { onSelectFilter(HistoryFilter.ALL) }
                        )
                    }
                    if (featureFlags.enableNativeAds) {
                        item(key = "native_ad_empty_history") {
                            DeltaRunNativeAdCard(
                                isFocusModeActive = isFocusModeActive,
                                isNetworkConnected = isNetworkConnected,
                                isSdkInitialized = isSdkInitialized,
                                cachedNativeAd = cachedNativeAd,
                                onRequestNativeLoad = onRequestNativeLoad
                            )
                        }
                    }
                }

                is HistoryUiState.Content -> {
                    val contentSessions = historyUiState.sessions
                    val totalFiltered = contentSessions.size
                    val renderRecordCard: @Composable (StopwatchSession, Int, Modifier) -> Unit =
                        { session, sessionNumber, itemModifier ->
                            val isPb = bestIds.contains(session.id)
                            HistoryRecordCard(
                                session = session,
                                sessionNumber = sessionNumber,
                                isPersonalBest = isPb,
                                showCentiseconds = settings.showCentiseconds,
                                onClick = { openSessionDetail(session) },
                                onShareClick = {
                                    shareTargetData = HighlightShareData.fromSession(
                                        session = session,
                                        isPersonalBest = isPb
                                    )
                                },
                                onReplayClick = if (session.routePoints.size >= 2) {
                                    { openRouteReplay(session) }
                                } else null,
                                modifier = itemModifier.testTag("history_record_${session.id}")
                            )
                        }

                    if (isWide) {
                        val rows = contentSessions.chunked(2)
                        itemsIndexed(
                            items = rows,
                            key = { _, row -> row.first().id }
                        ) { rowIndex, pair ->
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .animateItem(
                                            placementSpec = if (settings.animationsEnabled) {
                                                spring(dampingRatio = 0.85f, stiffness = 420f)
                                            } else {
                                                null
                                            }
                                        ),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    pair.forEachIndexed { colIndex, session ->
                                        val globalIndex = rowIndex * 2 + colIndex
                                        Box(modifier = Modifier.weight(1f)) {
                                            renderRecordCard(
                                                session,
                                                totalFiltered - globalIndex,
                                                Modifier
                                            )
                                        }
                                    }
                                    if (pair.size == 1) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                                if (featureFlags.enableNativeAds && rowIndex == 0) {
                                    DeltaRunNativeAdCard(
                                        isFocusModeActive = isFocusModeActive,
                                        isNetworkConnected = isNetworkConnected,
                                        isSdkInitialized = isSdkInitialized,
                                        cachedNativeAd = cachedNativeAd,
                                        onRequestNativeLoad = onRequestNativeLoad
                                    )
                                }
                            }
                        }
                    } else {
                        itemsIndexed(
                            items = contentSessions,
                            key = { _, item -> item.id }
                        ) { index, session ->
                            val sessionNumber = totalFiltered - index
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                renderRecordCard(
                                    session,
                                    sessionNumber,
                                    Modifier.animateItem(
                                        placementSpec = if (settings.animationsEnabled) {
                                            spring(dampingRatio = 0.85f, stiffness = 420f)
                                        } else {
                                            null
                                        }
                                    )
                                )
                                if (featureFlags.enableNativeAds && contentSessions.size >= 2 && index == 1) {
                                    DeltaRunNativeAdCard(
                                        isFocusModeActive = isFocusModeActive,
                                        isNetworkConnected = isNetworkConnected,
                                        isSdkInitialized = isSdkInitialized,
                                        cachedNativeAd = cachedNativeAd,
                                        onRequestNativeLoad = onRequestNativeLoad
                                    )
                                }
                            }
                        }

                        if (featureFlags.enableNativeAds && contentSessions.size == 1) {
                            item(key = "native_ad_single_post") {
                                DeltaRunNativeAdCard(
                                    isFocusModeActive = isFocusModeActive,
                                    isNetworkConnected = isNetworkConnected,
                                    isSdkInitialized = isSdkInitialized,
                                    cachedNativeAd = cachedNativeAd,
                                    onRequestNativeLoad = onRequestNativeLoad
                                )
                            }
                        }
                    }
                }
            }

            if (longestRunSession != null || totalLongRunMeters > 0) {
                item(key = "history_longest_run_footer") {
                    longestRunCardContent()
                }
            }

            if (!isWide) {
                item(key = "history_pro_analytics_footer") {
                    proAnalyticsContent()
                }
            }
        }

        ScrollToTopFab(
            visible = showScrollToTop,
            animationsEnabled = settings.animationsEnabled,
            onClick = { scope.launch { listState.animateScrollToItem(0) } },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = 20.dp),
            testTag = "history_scroll_top_button"
        )
    }

    val reportDialogOpen = LocalReportRunDialogOpen.current
    val anyHistoryModalOpen = selectedSession != null ||
        shareTargetData != null ||
        replaySession != null ||
        pendingDeleteSession != null ||
        dataTransferState !is DataTransferModalState.Idle
    DisposableEffect(anyHistoryModalOpen) {
        reportDialogOpen("history_dialogs", anyHistoryModalOpen)
        onDispose { reportDialogOpen("history_dialogs", false) }
    }

    selectedSession?.let { session ->
        HistorySessionDetailSheet(
            session = session,
            isPersonalBest = bestIds.contains(session.id),
            settings = settings,
            offlineMapState = offlineMapState,
            isSyncedToHealthConnect = syncedHealthConnectSessionIds.contains(session.id.toString()),
            onToggleTheme = onToggleTheme,
            onSyncHealthConnect = onSyncSingleHealthConnect,
            onDownloadMap = onDownloadMap,
            onUpdateNotes = onUpdateNotes,
            onRequestShare = { shareTargetData = it },
            onRequestReplay = { targetSession -> openRouteReplay(targetSession) },
            onRequestExportGpx = { targetSession ->
                onPrepareSingleGpxExport(targetSession) {
                    pendingGpxSession = targetSession
                    pendingGpxSessionId = targetSession.id
                    val safeDate = targetSession.sessionDate.ifBlank { "run" }
                    onSuppressNextAppOpen()
                    suppressNextAppOpenFromContext(context)
                    singleGpxLauncher.launch("deltarun_run_${safeDate}.gpx")
                }
            },
            onRequestDelete = { pendingDeleteSession = it },
            onDismiss = {
                selectedSessionId = null
                selectedSessionFallback = null
            }
        )
    }

    replaySession?.let { target ->
        RouteReplayDialog(
            session = target,
            settings = settings,
            offlineMapState = offlineMapState,
            onUpdateNotes = onUpdateNotes,
            onDismiss = {
                replaySessionId = null
                replaySessionFallback = null
            }
        )
    }

    shareTargetData?.let { target ->
        ShareHighlightStudioDialog(
            data = target,
            showCentiseconds = settings.showCentiseconds,
            unlockedTemplateIds = unlockedTemplateIds,
            rewardedAdStatus = rewardedAdStatus,
            isNetworkConnected = isNetworkConnected,
            onWatchAdToUnlockTemplate = onWatchAdToUnlockTemplate,
            onDismiss = { shareTargetData = null }
        )
    }

    pendingDeleteSession?.let { target ->
        DeleteSessionConfirmDialog(
            target = target,
            showCentiseconds = settings.showCentiseconds,
            onConfirmDelete = { sessionId ->
                onDeleteSession(sessionId)
                pendingDeleteSession = null
                selectedSessionId = null
                selectedSessionFallback = null
            },
            onDismiss = { pendingDeleteSession = null }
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
