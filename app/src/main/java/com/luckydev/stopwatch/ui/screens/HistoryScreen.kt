package com.luckydev.stopwatch.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.google.android.gms.ads.nativead.NativeAd
import com.luckydev.stopwatch.R
import com.luckydev.stopwatch.ads.AdLoadStatus
import com.luckydev.stopwatch.ads.AthletimerNativeAdCard
import com.luckydev.stopwatch.config.LocalFeatureFlagsProvider
import com.luckydev.stopwatch.data.transfer.DataTransferModalState
import com.luckydev.stopwatch.domain.model.AppSettings
import com.luckydev.stopwatch.domain.model.StopwatchSession
import com.luckydev.stopwatch.map.OfflineMapUiState
import com.luckydev.stopwatch.share.HighlightShareData
import com.luckydev.stopwatch.share.HighlightTemplateStyle
import com.luckydev.stopwatch.ui.HistoryFilter
import com.luckydev.stopwatch.ui.HistoryUiState
import com.luckydev.stopwatch.ui.components.DataTransferDialogs
import com.luckydev.stopwatch.ui.components.ProAnalyticsCard
import com.luckydev.stopwatch.ui.components.ShareHighlightStudioDialog
import com.luckydev.stopwatch.ui.screens.history.DeleteSessionConfirmDialog
import com.luckydev.stopwatch.ui.screens.history.EmptyHistoryState
import com.luckydev.stopwatch.ui.screens.history.HistoryFiltersRow
import com.luckydev.stopwatch.ui.screens.history.HistoryPersonalBestSection
import com.luckydev.stopwatch.ui.screens.history.HistoryRecordCard
import com.luckydev.stopwatch.ui.screens.history.HistorySessionDetailSheet
import com.luckydev.stopwatch.ui.screens.history.LoadingHistoryState
import com.luckydev.stopwatch.ui.theme.LocalAthletimerColors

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
    modifier: Modifier = Modifier
) {
    val colors = LocalAthletimerColors.current
    val featureFlags = LocalFeatureFlagsProvider.current
    var selectedSession by remember { mutableStateOf<StopwatchSession?>(null) }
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

    val bestIds = remember(best100m, best200m, best400m, longestRunSession) {
        setOfNotNull(best100m?.id, best200m?.id, best400m?.id, longestRunSession?.id)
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
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = stringResource(R.string.history_title),
                        style = MaterialTheme.typography.headlineLarge.copy(
                            color = colors.primaryText
                        )
                    )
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
                    onSelectSession = { selectedSession = it }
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
                                onClick = { selectedSession = session },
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
                                AthletimerNativeAdCard(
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
                            AthletimerNativeAdCard(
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
                    singleGpxLauncher.launch("athletimer_run_${safeDate}.gpx")
                }
            },
            onRequestDelete = { pendingDeleteSession = it },
            onDismiss = { selectedSession = null }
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
                selectedSession = null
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
