package com.luckydev.athletimer.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.luckydev.athletimer.ads.AdLoadStatus
import com.luckydev.athletimer.share.HighlightShareData
import com.luckydev.athletimer.ui.theme.LocalAthletimerColors

@Composable
fun ShareHighlightStudioDialog(
    data: HighlightShareData,
    showCentiseconds: Boolean,
    isShareUnlocked: Boolean = true,
    rewardedAdStatus: AdLoadStatus = AdLoadStatus.IDLE,
    isNetworkConnected: Boolean = true,
    onWatchRewardedAd: (onUnlocked: () -> Unit) -> Unit = { it() },
    onDismiss: () -> Unit
) {
    val state = rememberShareHighlightStudioState(
        data = data,
        showCentiseconds = showCentiseconds,
        isShareUnlocked = isShareUnlocked,
        onWatchRewardedAd = onWatchRewardedAd
    )
    val colors = LocalAthletimerColors.current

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
            ) {
                ShareHighlightTopBar(
                    showCustomizePanel = state.showCustomizePanel,
                    onDismiss = onDismiss,
                    onToggleCustomize = { state.showCustomizePanel = !state.showCustomizePanel }
                )

                AnimatedVisibility(
                    visible = state.showCustomizePanel,
                    enter = expandVertically(),
                    exit = shrinkVertically()
                ) {
                    CustomizeTemplateDrawer(
                        data = data,
                        headlineInput = state.headlineInput,
                        selectedRatio = state.selectedRatio,
                        showPromoFooter = state.showPromoFooter,
                        onHeadlineChange = { state.headlineInput = it },
                        onRatioSelect = { state.selectedRatio = it },
                        onTogglePromoFooter = { state.showPromoFooter = !state.showPromoFooter }
                    )
                }

                ShareHighlightTemplateGrid(
                    state = state,
                    isShareUnlocked = isShareUnlocked,
                    modifier = Modifier.weight(1f)
                )

                if (state.isExporting) {
                    LinearProgressIndicator(
                        color = colors.brandAccent,
                        trackColor = colors.divider,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                    )
                } else {
                    HorizontalDivider(color = colors.divider, thickness = 1.dp)
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.secondaryBackground)
                        .padding(top = 10.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (!isShareUnlocked) {
                        RewardUnlockInlineBar(
                            isExporting = state.isExporting,
                            rewardedAdStatus = rewardedAdStatus,
                            isNetworkConnected = isNetworkConnected,
                            onWatchAdClick = { onWatchRewardedAd {} }
                        )
                    }

                    AthletimerTemplateBottomDock(
                        isExporting = state.isExporting,
                        onAction = { target -> state.dispatchExport(target) }
                    )
                }
            }
        }
    }
}
