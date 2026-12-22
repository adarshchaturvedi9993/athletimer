package com.virgees.deltarun.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.virgees.deltarun.R
import com.virgees.deltarun.ads.AdLoadStatus
import com.virgees.deltarun.share.HighlightShareData
import com.virgees.deltarun.share.HighlightTemplateStyle
import com.virgees.deltarun.ui.LocalRewardUnavailableNotice
import com.virgees.deltarun.ui.theme.LocalDeltaRunColors

@Composable
fun ShareHighlightStudioDialog(
    data: HighlightShareData,
    showCentiseconds: Boolean,
    unlockedTemplateIds: Set<String> = emptySet(),
    rewardedAdStatus: AdLoadStatus = AdLoadStatus.IDLE,
    isNetworkConnected: Boolean = true,
    onWatchAdToUnlockTemplate: (HighlightTemplateStyle, onUnlocked: () -> Unit) -> Unit = { _, onUnlocked -> onUnlocked() },
    onToggleTheme: (() -> Unit)? = null,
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
    val dockFill = if (colors.isDark) ReferenceModalFillDark else colors.cardBackground
    val dockBorder = if (colors.isDark) ReferenceModalBorderDark else colors.hairline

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
                            onToggleTheme = onToggleTheme,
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

                // Always-visible 3-segment ratio pill row matching 23_share_highlight_studio.png
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val ratioOptions = listOf(
                        com.virgees.deltarun.share.HighlightAspectRatio.STORY_9_16 to stringResource(R.string.share_ratio_story),
                        com.virgees.deltarun.share.HighlightAspectRatio.FEED_4_5 to stringResource(R.string.share_ratio_feed),
                        com.virgees.deltarun.share.HighlightAspectRatio.SQUARE_1_1 to stringResource(R.string.share_ratio_square)
                    )
                    ratioOptions.forEach { (ratio, label) ->
                        val active = state.selectedRatio == ratio
                        androidx.compose.material3.Surface(
                            onClick = { state.selectedRatio = ratio },
                            shape = androidx.compose.foundation.shape.CircleShape,
                            color = if (active) {
                                if (colors.isDark) ReferencePrimaryBtnTopDark else colors.accent
                            } else {
                                if (colors.isDark) ReferenceModalFillDark else colors.surfaceSubtle
                            },
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                if (active) {
                                    if (colors.isDark) ReferencePrimaryBtnBorderDark else colors.accent
                                } else {
                                    dockBorder
                                }
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("share_ratio_pill_${ratio.name.lowercase()}")
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                androidx.compose.material3.Text(
                                    text = label.uppercase(),
                                    style = androidx.compose.material3.MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = com.virgees.deltarun.ui.theme.RobotoCondensedFontFamily,
                                        fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                                        letterSpacing = 0.5.sp,
                                        color = if (active) androidx.compose.ui.graphics.Color.White else colors.primaryText
                                    ),
                                    maxLines = 1
                                )
                            }
                        }
                    }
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
                        color = if (colors.isDark) ReferenceRoseAccent else colors.accent,
                        trackColor = dockBorder,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                    )
                } else {
                    HorizontalDivider(color = dockBorder, thickness = 1.dp)
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(dockFill)
                        .padding(top = 12.dp, bottom = 14.dp),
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
                            ctaLabelOverride = stringResource(R.string.share_unlock_short_cta),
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
