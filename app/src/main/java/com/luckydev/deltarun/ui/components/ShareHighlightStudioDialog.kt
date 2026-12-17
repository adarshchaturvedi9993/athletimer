package com.luckydev.deltarun.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.luckydev.deltarun.R
import com.luckydev.deltarun.ads.AdLoadStatus
import com.luckydev.deltarun.share.HighlightShareData
import com.luckydev.deltarun.share.HighlightTemplateStyle
import com.luckydev.deltarun.ui.LocalRewardUnavailableNotice
import com.luckydev.deltarun.ui.theme.LocalDeltaRunColors

@Composable
fun ShareHighlightStudioDialog(
    data: HighlightShareData,
    showCentiseconds: Boolean,
    unlockedTemplateIds: Set<String> = emptySet(),
    rewardedAdStatus: AdLoadStatus = AdLoadStatus.IDLE,
    isNetworkConnected: Boolean = true,
    onWatchAdToUnlockTemplate: (HighlightTemplateStyle, onUnlocked: () -> Unit) -> Unit = { _, onUnlocked -> onUnlocked() },
    onDismiss: () -> Unit
) {
    val state = rememberShareHighlightStudioState(
        data = data,
        showCentiseconds = showCentiseconds,
        unlockedTemplateIds = unlockedTemplateIds,
        onWatchAdToUnlockTemplate = onWatchAdToUnlockTemplate
    )
    val colors = LocalDeltaRunColors.current
    var pendingUnlockTemplate by remember { mutableStateOf<HighlightTemplateStyle?>(null) }
    val isSelectedUnlocked = HighlightTemplateStyle.isTemplateUnlocked(state.selectedStyle, unlockedTemplateIds)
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
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.safeDrawing),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Column(
                        modifier = Modifier
                            .widthIn(max = 1040.dp)
                            .fillMaxSize()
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
                    unlockedTemplateIds = unlockedTemplateIds,
                    onLockedTemplateClick = { lockedStyle ->
                        pendingUnlockTemplate = lockedStyle
                    },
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
                    if (!isSelectedUnlocked) {
                        RewardUnlockInlineBar(
                            isExporting = state.isExporting,
                            rewardedAdStatus = rewardedAdStatus,
                            isNetworkConnected = isNetworkConnected,
                            bannerText = stringResource(
                                R.string.share_template_reward_banner,
                                state.selectedStyle.displayName
                            ),
                            ctaLabelOverride = stringResource(R.string.share_template_reward_cta),
                            onWatchAdClick = {
                                val styleToUnlock = state.selectedStyle
                                onWatchAdToUnlockTemplate(styleToUnlock) {
                                    state.selectedStyle = styleToUnlock
                                }
                            }
                        )
                    }

                    DeltaRunTemplateBottomDock(
                        isExporting = state.isExporting,
                        onAction = { target -> state.dispatchExport(target) }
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

    pendingUnlockTemplate?.let { template ->
        ShareTemplateUnlockDialog(
            template = template,
            rewardedAdStatus = rewardedAdStatus,
            isNetworkConnected = isNetworkConnected,
            onConfirmUnlock = {
                pendingUnlockTemplate = null
                onWatchAdToUnlockTemplate(template) {
                    state.selectedStyle = template
                }
            },
            onDismiss = { pendingUnlockTemplate = null }
        )
    }
}
