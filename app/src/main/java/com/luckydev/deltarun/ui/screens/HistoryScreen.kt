package com.luckydev.deltarun.ui.screens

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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.google.android.gms.ads.nativead.NativeAd
import com.luckydev.deltarun.R
import com.luckydev.deltarun.ads.AdLoadStatus
import com.luckydev.deltarun.ads.DeltaRunNativeAdCard
import com.luckydev.deltarun.ads.suppressNextAppOpenFromContext
import com.luckydev.deltarun.config.LocalFeatureFlagsProvider
import com.luckydev.deltarun.data.transfer.DataTransferModalState
import com.luckydev.deltarun.domain.model.AppSettings
import com.luckydev.deltarun.domain.model.StopwatchSession
import com.luckydev.deltarun.engine.StopwatchSessionLogic
import com.luckydev.deltarun.map.OfflineMapUiState
import com.luckydev.deltarun.share.HighlightShareData
import com.luckydev.deltarun.share.HighlightTemplateStyle
import com.luckydev.deltarun.ui.HistoryFilter
import com.luckydev.deltarun.ui.HistoryUiState
import com.luckydev.deltarun.ui.LocalReportRunDialogOpen
import com.luckydev.deltarun.ui.components.DataTransferDialogs
import com.luckydev.deltarun.ui.components.ProAnalyticsCard
import com.luckydev.deltarun.ui.components.ShareHighlightStudioDialog
import com.luckydev.deltarun.ui.screens.history.DeleteSessionConfirmDialog
import com.luckydev.deltarun.ui.screens.history.EmptyHistoryState
import com.luckydev.deltarun.ui.screens.history.HistoryFiltersRow
import com.luckydev.deltarun.ui.screens.history.HistoryPersonalBestSection
import com.luckydev.deltarun.ui.screens.history.HistoryRecordCard
import com.luckydev.deltarun.ui.screens.history.HistorySessionDetailSheet
import com.luckydev.deltarun.ui.screens.history.LoadingHistoryState
import com.luckydev.deltarun.ui.theme.LocalDeltaRunColors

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
    modifier: Modifier = Modifier
) {
    val colors = LocalDeltaRunColors.current
    val context = LocalContext.current
    val featureFlags = LocalFeatureFlagsProvider.current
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

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 620.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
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
                        Text(
                            text = stringResource(R.string.history_title),
                            style = MaterialTheme.typography.headlineLarge.copy(
                                color = colors.primaryText
                            )
                        )
                        AnimatedVisibility(
                            visible = allSessionsCount > 0,
                            enter = fadeIn(tween(if (settings.animationsEnabled) 200 else 0)) +
                                scaleIn(initialScale = if (settings.animationsEnabled) 0.9f else 1f),
                            exit = fadeOut(tween(if (settings.animationsEnabled) 150 else 0)) +
                                scaleOut(targetScale = if (settings.animationsEnabled) 0.9f else 1f)
                        ) {
                            Surface(
                                color = colors.surfaceSubtle,
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(0.5.dp, colors.hairline)
                            ) {
                                Text(
                                    text = stringResource(R.string.history_runs_count_badge, allSessionsCount),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = colors.secondaryAccent,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = stringResource(R.string.history_subtitle),
                        style = MaterialTheme.typography.bodyMedium.copy(color = colors.secondaryText)
                    )
                }
            }

            item {
                HistoryPersonalBestSection(
                    best100m = best100m,
                    best200m = best200m,
                    best400m = best400m,
                    longestRunSession = longestRunSession,
                    totalLongRunMeters = totalLongRunMeters,
                    showCentiseconds = settings.showCentiseconds,
                    onSelectSession = openSessionDetail
                )
            }

            item {
                HistoryFiltersRow(
                    activeFilter = activeFilter,
                    onSelectFilter = onSelectFilter
                )
            }

            item {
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
                    itemsIndexed(
                        items = contentSessions,
                        key = { _, item -> item.id }
                    ) { index, session ->
                        val sessionNumber = totalFiltered - index
                        val isPb = bestIds.contains(session.id)
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
                                modifier = Modifier
                                    .animateItem()
                                    .testTag("history_record_${session.id}")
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
    }

    val reportDialogOpen = LocalReportRunDialogOpen.current
    val anyHistoryModalOpen = selectedSession != null ||
        shareTargetData != null ||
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
            onDownloadMap = onDownloadMap,
            onUpdateNotes = onUpdateNotes,
            onRequestShare = { shareTargetData = it },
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
