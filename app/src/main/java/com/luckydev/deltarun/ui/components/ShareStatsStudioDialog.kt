package com.luckydev.deltarun.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.luckydev.deltarun.ads.AdLoadStatus
import com.luckydev.deltarun.share.FitnessStatsShareData
import com.luckydev.deltarun.ui.LocalRewardUnavailableNotice
import com.luckydev.deltarun.ui.theme.LocalDeltaRunColors

@Composable
fun ShareStatsStudioDialog(
    data: FitnessStatsShareData,
    isShareUnlocked: Boolean = true,
    rewardedAdStatus: AdLoadStatus = AdLoadStatus.IDLE,
    isNetworkConnected: Boolean = true,
    onWatchRewardedAd: (onUnlocked: () -> Unit) -> Unit = { it() },
    onDismiss: () -> Unit
) {
    val colors = LocalDeltaRunColors.current
    val state = rememberShareStatsStudioState(
        data = data,
        isShareUnlocked = isShareUnlocked,
        onWatchRewardedAd = onWatchRewardedAd
    )
    val dialogSnackbarHostState = remember { SnackbarHostState() }
    val rewardUnavailableNotice = LocalRewardUnavailableNotice.current

    LaunchedEffect(rewardUnavailableNotice?.id) {
        val notice = rewardUnavailableNotice
        if (notice == null) {
            dialogSnackbarHostState.currentSnackbarData?.dismiss()
        } else {
            dialogSnackbarHostState.currentSnackbarData?.dismiss()
            val result = dialogSnackbarHostState.showSnackbar(
                message = notice.message,
                actionLabel = notice.retryLabel,
                duration = SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed) {
                notice.onRetry()
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = colors.background
            ) {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.safeDrawing),
                    contentAlignment = Alignment.TopCenter
                ) {
                    val isWide = maxWidth >= 700.dp
                    Column(
                        modifier = Modifier
                            .widthIn(max = if (isWide) 1040.dp else 620.dp)
                            .fillMaxSize()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ShareStatsTopBar(onDismiss = onDismiss)

                        if (isWide) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(20.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Box(
                                    modifier = Modifier
                                        .weight(0.45f)
                                        .fillMaxHeight(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    ShareStatsPreviewCard(
                                        previewBitmap = state.previewBitmap,
                                        selectedTheme = state.selectedTheme,
                                        aspectRatio = state.selectedRatio.ratio
                                    )
                                }

                                Column(
                                    modifier = Modifier
                                        .weight(0.55f)
                                        .fillMaxHeight(),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxWidth()
                                            .verticalScroll(rememberScrollState()),
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        ShareStatsCustomizationControls(
                                            state = state,
                                            isShareUnlocked = isShareUnlocked
                                        )
                                    }
                                    HighlightShareActionDock(
                                        isExporting = state.isExporting,
                                        isShareUnlocked = isShareUnlocked,
                                        rewardedAdStatus = rewardedAdStatus,
                                        isNetworkConnected = isNetworkConnected,
                                        onWatchAdClick = { onWatchRewardedAd {} },
                                        onExportTarget = { target -> state.dispatchExport(target) }
                                    )
                                }
                            }
                        } else {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .verticalScroll(rememberScrollState()),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                ShareStatsPreviewCard(
                                    previewBitmap = state.previewBitmap,
                                    selectedTheme = state.selectedTheme,
                                    aspectRatio = state.selectedRatio.ratio
                                )

                                ShareStatsCustomizationControls(
                                    state = state,
                                    isShareUnlocked = isShareUnlocked
                                )
                            }

                            HighlightShareActionDock(
                                isExporting = state.isExporting,
                                isShareUnlocked = isShareUnlocked,
                                rewardedAdStatus = rewardedAdStatus,
                                isNetworkConnected = isNetworkConnected,
                                onWatchAdClick = { onWatchRewardedAd {} },
                                onExportTarget = { target -> state.dispatchExport(target) }
                            )
                        }
                    }
                }
            }

            SnackbarHost(
                hostState = dialogSnackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 16.dp, vertical = 16.dp)
            )
        }
    }
}
