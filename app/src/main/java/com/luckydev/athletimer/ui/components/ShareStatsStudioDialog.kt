package com.luckydev.athletimer.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.luckydev.athletimer.ads.AdLoadStatus
import com.luckydev.athletimer.share.FitnessStatsShareData
import com.luckydev.athletimer.ui.theme.LocalAthletimerColors

@Composable
fun ShareStatsStudioDialog(
    data: FitnessStatsShareData,
    isShareUnlocked: Boolean = true,
    rewardedAdStatus: AdLoadStatus = AdLoadStatus.IDLE,
    isNetworkConnected: Boolean = true,
    onWatchRewardedAd: (onUnlocked: () -> Unit) -> Unit = { it() },
    onDismiss: () -> Unit
) {
    val colors = LocalAthletimerColors.current
    val state = rememberShareStatsStudioState(
        data = data,
        isShareUnlocked = isShareUnlocked,
        onWatchRewardedAd = onWatchRewardedAd
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = colors.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ShareStatsTopBar(onDismiss = onDismiss)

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
