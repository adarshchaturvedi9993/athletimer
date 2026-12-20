package com.luckydev.deltarun.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Contrast
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.luckydev.deltarun.R
import com.luckydev.deltarun.ads.AdLoadStatus
import com.luckydev.deltarun.share.FitnessStatsShareData
import com.luckydev.deltarun.ui.LocalRewardUnavailableNotice
import com.luckydev.deltarun.ui.theme.LocalDeltaRunColors
import com.luckydev.deltarun.ui.theme.SoraFontFamily
import java.text.NumberFormat
import java.util.Locale

@Composable
fun ShareStatsStudioDialog(
    data: FitnessStatsShareData,
    isShareUnlocked: Boolean = true,
    rewardedAdStatus: AdLoadStatus = AdLoadStatus.IDLE,
    isNetworkConnected: Boolean = true,
    onWatchRewardedAd: (onUnlocked: () -> Unit) -> Unit = { it() },
    onToggleTheme: (() -> Unit)? = null,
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

    val titleColor = if (colors.isDark) Color(0xFFF6ECE8) else colors.primaryText
    val mutedColor = if (colors.isDark) ReferenceBodyMutedDark else colors.secondaryText
    val surfaceBg = if (colors.isDark) Color(0xFF14070B) else colors.background

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = surfaceBg
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Top bar: back button | centered title | theme toggle
                    Row(
                        modifier = Modifier
                            .widthIn(max = 560.dp)
                            .fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        ReferenceCircularIconButton(
                            icon = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.action_back),
                            onClick = onDismiss,
                            modifier = Modifier.testTag("share_stats_studio_close")
                        )
                        Text(
                            text = stringResource(R.string.share_stats_studio_title),
                            style = MaterialTheme.typography.titleMedium.copy(
                                color = titleColor,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                letterSpacing = 1.sp
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 8.dp)
                        )
                        if (onToggleTheme != null) {
                            ReferenceCircularIconButton(
                                icon = Icons.Outlined.Contrast,
                                contentDescription = stringResource(R.string.cooldown_toggle_theme_desc),
                                onClick = onToggleTheme,
                                modifier = Modifier.testTag("share_stats_theme_toggle")
                            )
                        } else {
                            Spacer(modifier = Modifier.size(40.dp))
                        }
                    }

                    Column(
                        modifier = Modifier
                            .widthIn(max = 560.dp)
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = stringResource(R.string.share_stats_studio_subtitle).uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = mutedColor,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 1.sp,
                                fontSize = 11.sp
                            ),
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        ReferenceStatsShareCard(
                            data = data,
                            showRings = state.showVisualStage,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        // Toggle row: RINGS & BARS
                        ReferenceModalCard(
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .clickable { state.showVisualStage = !state.showVisualStage }
                                    .padding(horizontal = 18.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = stringResource(R.string.share_stats_toggle_rings_row),
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        color = titleColor,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.8.sp,
                                        fontSize = 13.sp
                                    )
                                )
                                ReferenceCrimsonSwitch(
                                    checked = state.showVisualStage,
                                    onCheckedChange = { state.showVisualStage = it },
                                    modifier = Modifier.testTag("share_stats_rings_switch")
                                )
                            }
                        }

                    }

                    AnimatedVisibility(visible = !isShareUnlocked) {
                        Column(
                            modifier = Modifier
                                .widthIn(max = 560.dp)
                                .fillMaxWidth()
                        ) {
                            Spacer(modifier = Modifier.height(10.dp))
                            val unlockLabel = when {
                                !isNetworkConnected -> stringResource(R.string.ad_status_offline)
                                rewardedAdStatus == AdLoadStatus.LOADING -> stringResource(R.string.ad_status_loading)
                                rewardedAdStatus == AdLoadStatus.UNAVAILABLE -> stringResource(R.string.ad_status_retry)
                                else -> stringResource(R.string.share_reward_unlock_cta)
                            }
                            val isStatusLabel = !isNetworkConnected ||
                                rewardedAdStatus == AdLoadStatus.LOADING ||
                                rewardedAdStatus == AdLoadStatus.UNAVAILABLE
                            ReferenceAmberPillButton(
                                text = unlockLabel,
                                isLoading = rewardedAdStatus == AdLoadStatus.LOADING && isNetworkConnected,
                                uppercaseText = !isStatusLabel,
                                leadingIcon = Icons.Outlined.PlayCircle,
                                onClick = { onWatchRewardedAd {} },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("share_unlock_rewarded_button")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Bottom equal-width pill buttons: STORIES | SAVE CARD
                    Row(
                        modifier = Modifier
                            .widthIn(max = 560.dp)
                            .fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ReferencePrimaryPillButton(
                            text = stringResource(R.string.share_stats_stories_cta),
                            enabled = !state.isExporting,
                            onClick = { state.dispatchExport("ig_story") },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("share_ig_story_button")
                        )
                        ReferenceCreamPillButton(
                            text = stringResource(R.string.share_stats_save_card_cta),
                            enabled = !state.isExporting,
                            onClick = { state.dispatchExport("save") },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("share_save_png_button")
                        )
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

@Composable
private fun ReferenceStatsShareCard(
    data: FitnessStatsShareData,
    showRings: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = LocalDeltaRunColors.current
    val numFmt = remember { NumberFormat.getIntegerInstance(Locale.US) }
    val distLabel = remember(data.distanceMeters) {
        String.format(Locale.US, "%.1f KM", data.distanceMeters / 1000.0)
    }
    val readinessPct = remember(data.stepsGoalProgress, data.distanceGoalProgress, data.activeMinutesGoalProgress) {
        val avg = (data.stepsGoalProgress.coerceIn(0f, 1f) +
            data.distanceGoalProgress.coerceIn(0f, 1f) +
            data.activeMinutesGoalProgress.coerceIn(0f, 1f)) / 3f
        (avg * 100f).toInt().coerceIn(0, 100)
    }
    val streakText = remember(data.activeStreakDays) {
        val weeks = if (data.activeStreakDays >= 7) data.activeStreakDays / 7 else 0
        if (weeks > 0) "${weeks}W STREAK" else "${data.activeStreakDays}D STREAK"
    }

    val cardBrush = if (colors.isDark) {
        Brush.linearGradient(listOf(Color(0xFF3E0F1D), Color(0xFF1F0A10)))
    } else {
        Brush.linearGradient(listOf(colors.cardBackground, colors.surfaceSubtle))
    }
    val borderColor = if (colors.isDark) ReferencePrimaryBtnBorderDark.copy(alpha = 0.55f) else colors.hairline
    val titleColor = if (colors.isDark) Color(0xFFF6ECE8) else colors.primaryText
    val labelMuted = if (colors.isDark) ReferenceBodyMutedDark else colors.secondaryText

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .clip(RoundedCornerShape(24.dp))
            .background(cardBrush)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    ReferenceAppIconBadge(size = 24.dp)
                    Text(
                        text = stringResource(R.string.share_stats_brand_eyebrow),
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = titleColor,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                            fontSize = 11.5.sp
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = CircleShape,
                    color = ReferenceAmberSolid
                ) {
                    Text(
                        text = streakText,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = ReferenceAmberInk,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp,
                            fontSize = 10.sp
                        ),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                if (showRings) {
                    val outerProgress = data.stepsGoalProgress.coerceIn(0.08f, 1f)
                    val innerProgress = data.distanceGoalProgress.coerceIn(0.08f, 1f)
                    Canvas(modifier = Modifier.size(86.dp)) {
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val outerStroke = 7.dp.toPx()
                        val innerStroke = 7.dp.toPx()
                        val outerRadius = size.minDimension / 2f - outerStroke / 2f
                        val innerRadius = outerRadius - outerStroke - 4.dp.toPx()

                        drawCircle(
                            color = Color(0xFF471A26),
                            radius = outerRadius,
                            center = center,
                            style = Stroke(width = outerStroke)
                        )
                        drawArc(
                            color = ReferenceRoseAccent,
                            startAngle = -90f,
                            sweepAngle = outerProgress * 360f,
                            useCenter = false,
                            topLeft = Offset(center.x - outerRadius, center.y - outerRadius),
                            size = Size(outerRadius * 2f, outerRadius * 2f),
                            style = Stroke(width = outerStroke, cap = StrokeCap.Round)
                        )
                        drawCircle(
                            color = Color(0xFF35131D),
                            radius = innerRadius,
                            center = center,
                            style = Stroke(width = innerStroke)
                        )
                        drawArc(
                            color = ReferenceCreamFill,
                            startAngle = -90f,
                            sweepAngle = innerProgress * 360f,
                            useCenter = false,
                            topLeft = Offset(center.x - innerRadius, center.y - innerRadius),
                            size = Size(innerRadius * 2f, innerRadius * 2f),
                            style = Stroke(width = innerStroke, cap = StrokeCap.Round)
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        ShareStatMetricItem(
                            label = stringResource(R.string.share_stats_steps_label),
                            value = numFmt.format(data.steps),
                            labelColor = labelMuted,
                            valueColor = titleColor,
                            modifier = Modifier.weight(1f)
                        )
                        ShareStatMetricItem(
                            label = stringResource(R.string.share_stats_distance_label),
                            value = distLabel,
                            labelColor = labelMuted,
                            valueColor = titleColor,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth()) {
                        ShareStatMetricItem(
                            label = stringResource(R.string.share_stats_readiness_label),
                            value = "$readinessPct%",
                            labelColor = labelMuted,
                            valueColor = ReferenceEmeraldBright,
                            modifier = Modifier.weight(1f)
                        )
                        ShareStatMetricItem(
                            label = stringResource(R.string.share_stats_effort_label),
                            value = numFmt.format(data.caloriesKcal),
                            labelColor = labelMuted,
                            valueColor = ReferenceRoseAccent,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ShareStatMetricItem(
    label: String,
    value: String,
    labelColor: Color,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                color = labelColor,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.7.sp,
                fontSize = 10.sp
            ),
            maxLines = 1
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(
                color = valueColor,
                fontFamily = SoraFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                fontFeatureSettings = "tnum"
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ReferenceCrimsonSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val trackBg = if (checked) Color(0xFF7D192C) else Color(0xFF3A1A25)
    val rim = if (checked) ReferencePrimaryBtnBorderDark else ReferenceSecondaryBtnBorderDark
    val thumbColor = if (checked) ReferenceCreamFill else ReferenceBodyMutedDark

    Box(
        modifier = modifier
            .size(width = 48.dp, height = 28.dp)
            .clip(CircleShape)
            .background(trackBg)
            .clickable { onCheckedChange(!checked) }
            .padding(2.dp),
        contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart
    ) {
        Surface(
            modifier = Modifier.matchParentSize(),
            shape = CircleShape,
            color = Color.Transparent,
            border = BorderStroke(1.dp, rim)
        ) {}
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(thumbColor)
        )
    }
}
