package com.luckydev.athletimer.ui.screens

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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.android.gms.ads.nativead.NativeAd
import com.luckydev.athletimer.R
import com.luckydev.athletimer.ads.AdLoadStatus
import com.luckydev.athletimer.ads.AthletimerNativeAdCard
import com.luckydev.athletimer.config.LocalFeatureFlagsProvider
import com.luckydev.athletimer.domain.model.AppSettings
import com.luckydev.athletimer.domain.model.StopwatchSession
import com.luckydev.athletimer.map.OfflineMapUiState
import com.luckydev.athletimer.share.HighlightShareData
import com.luckydev.athletimer.share.HighlightTemplateStyle
import com.luckydev.athletimer.ui.HistoryFilter
import com.luckydev.athletimer.ui.HistoryUiState
import com.luckydev.athletimer.ui.components.ProAnalyticsCard
import com.luckydev.athletimer.ui.components.ShareHighlightStudioDialog
import com.luckydev.athletimer.ui.screens.history.DeleteSessionConfirmDialog
import com.luckydev.athletimer.ui.screens.history.EmptyHistoryState
import com.luckydev.athletimer.ui.screens.history.HistoryFiltersRow
import com.luckydev.athletimer.ui.screens.history.HistoryPersonalBestSection
import com.luckydev.athletimer.ui.screens.history.HistoryRecordCard
import com.luckydev.athletimer.ui.screens.history.HistorySessionDetailSheet
import com.luckydev.athletimer.ui.screens.history.LoadingHistoryState
import com.luckydev.athletimer.ui.theme.BebasNeueFontFamily
import com.luckydev.athletimer.ui.theme.LocalAthletimerColors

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
    modifier: Modifier = Modifier
) {
    val colors = LocalAthletimerColors.current
    val featureFlags = LocalFeatureFlagsProvider.current
    var selectedSession by remember { mutableStateOf<StopwatchSession?>(null) }
    var pendingDeleteSession by remember { mutableStateOf<StopwatchSession?>(null) }
    var shareTargetData by remember { mutableStateOf<HighlightShareData?>(null) }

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
                        style = TextStyle(
                            fontFamily = BebasNeueFontFamily,
                            fontSize = 32.sp,
                            letterSpacing = 1.6.sp,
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
}
