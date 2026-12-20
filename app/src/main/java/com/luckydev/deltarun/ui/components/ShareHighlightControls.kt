package com.luckydev.deltarun.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayCircleFilled
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.luckydev.deltarun.R
import com.luckydev.deltarun.ads.AdLoadStatus
import com.luckydev.deltarun.share.HighlightTemplateStyle
import com.luckydev.deltarun.ui.theme.SoraFontFamily
import com.luckydev.deltarun.ui.theme.InstagramStudioGrad1
import com.luckydev.deltarun.ui.theme.InstagramStudioGrad2
import com.luckydev.deltarun.ui.theme.InstagramStudioGrad3
import com.luckydev.deltarun.ui.theme.LocalDeltaRunColors
import com.luckydev.deltarun.ui.theme.WhatsAppGradStart
import com.luckydev.deltarun.ui.theme.WhatsAppStudioEnd

@Composable
internal fun ShareHighlightTopBar(
    showCustomizePanel: Boolean,
    onDismiss: () -> Unit,
    onToggleCustomize: () -> Unit
) {
    val colors = LocalDeltaRunColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onDismiss)
                    .testTag("share_studio_close"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = stringResource(R.string.action_close),
                    tint = colors.primaryText,
                    modifier = Modifier.size(24.dp)
                )
            }
            DeltaRunMark(
                accentColor = colors.brandAccent,
                secondaryColor = colors.accent,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = stringResource(R.string.share_templates_title),
                style = TextStyle(
                    fontFamily = SoraFontFamily,
                    fontSize = 23.sp,
                    letterSpacing = 1.4.sp,
                    color = colors.primaryText
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Surface(
            shape = RoundedCornerShape(50),
            color = if (showCustomizePanel) colors.brandAccent.copy(alpha = 0.16f) else colors.cardBackground,
            border = BorderStroke(
                1.dp,
                if (showCustomizePanel) colors.brandAccent else colors.divider
            ),
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(50))
                .clickable(onClick = onToggleCustomize)
                .testTag("share_customize_button")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Tune,
                    contentDescription = stringResource(R.string.share_customize_cta),
                    tint = if (showCustomizePanel) colors.brandAccent else colors.primaryText,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = stringResource(R.string.share_customize_cta),
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = if (showCustomizePanel) colors.brandAccent else colors.primaryText,
                        fontWeight = FontWeight.SemiBold
                    )
                )
            }
        }
    }
}

@Composable
internal fun RewardUnlockInlineBar(
    isExporting: Boolean,
    rewardedAdStatus: AdLoadStatus,
    isNetworkConnected: Boolean,
    bannerText: String? = null,
    ctaLabelOverride: String? = null,
    onWatchAdClick: () -> Unit
) {
    val colors = LocalDeltaRunColors.current
    val unlockLabel = when {
        !isNetworkConnected -> stringResource(R.string.ad_status_offline)
        rewardedAdStatus == AdLoadStatus.LOADING -> stringResource(R.string.ad_status_loading)
        rewardedAdStatus == AdLoadStatus.UNAVAILABLE -> stringResource(R.string.ad_status_retry)
        else -> ctaLabelOverride ?: stringResource(R.string.share_reward_unlock_cta)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(colors.cardBackground)
            .border(1.dp, colors.brandAccent.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = Icons.Filled.Lock,
            contentDescription = null,
            tint = colors.brandAccent,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = bannerText ?: stringResource(R.string.share_reward_gate_banner),
            style = MaterialTheme.typography.labelSmall.copy(
                color = colors.primaryText,
                fontSize = 11.sp
            ),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Button(
            onClick = onWatchAdClick,
            enabled = !isExporting,
            colors = ButtonDefaults.buttonColors(
                containerColor = colors.brandAccent,
                contentColor = Color.White
            ),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .height(40.dp)
                .testTag("share_unlock_rewarded_button")
        ) {
            if (rewardedAdStatus == AdLoadStatus.LOADING && isNetworkConnected) {
                CircularProgressIndicator(
                    strokeWidth = 2.dp,
                    color = Color.White,
                    modifier = Modifier.size(14.dp)
                )
            } else {
                Icon(
                    imageVector = Icons.Filled.PlayCircleFilled,
                    contentDescription = null,
                    modifier = Modifier.size(15.dp)
                )
            }
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = unlockLabel,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                maxLines = 1
            )
        }
    }
}

@Composable
internal fun ShareTemplateUnlockDialog(
    template: HighlightTemplateStyle,
    rewardedAdStatus: AdLoadStatus,
    isNetworkConnected: Boolean,
    onConfirmUnlock: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalDeltaRunColors.current
    val titleColor = if (colors.isDark) Color(0xFFF6ECE8) else colors.primaryText
    val bodyColor = if (colors.isDark) ReferenceBodyMutedDark else colors.secondaryText
    val badgeBg = if (colors.isDark) ReferenceAmberBgDark else ReferenceAmber.copy(alpha = 0.14f)
    val isLoading = rewardedAdStatus == AdLoadStatus.LOADING && isNetworkConnected
    val ctaText = when {
        !isNetworkConnected -> stringResource(R.string.ad_status_offline)
        rewardedAdStatus == AdLoadStatus.LOADING -> stringResource(R.string.ad_status_loading)
        rewardedAdStatus == AdLoadStatus.UNAVAILABLE -> stringResource(R.string.ad_status_retry)
        else -> stringResource(R.string.share_template_unlock_dialog_cta)
    }

    androidx.compose.ui.window.Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            ReferenceModalCard(
                borderColor = ReferenceAmber.copy(alpha = 0.85f),
                borderWidth = 1.dp,
                modifier = Modifier.testTag("share_template_unlock_dialog")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp, vertical = 22.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        ReferenceIconBadge(
                            size = 42.dp,
                            tintBackground = badgeBg,
                            tintBorder = ReferenceAmber
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ReceiptLong,
                                contentDescription = stringResource(R.string.share_template_unlock_dialog_title),
                                tint = ReferenceAmber,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Text(
                            text = stringResource(R.string.share_template_unlock_dialog_title).uppercase(),
                            style = MaterialTheme.typography.titleMedium.copy(
                                color = titleColor,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                letterSpacing = 0.6.sp
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = stringResource(R.string.share_template_unlock_dialog_msg, template.displayName),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = bodyColor,
                            lineHeight = 21.sp
                        )
                    )
                    Spacer(modifier = Modifier.height(22.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ReferenceSecondaryPillButton(
                            text = stringResource(R.string.action_cancel),
                            onClick = onDismiss,
                            modifier = Modifier.weight(1f)
                        )
                        ReferenceAmberPillButton(
                            text = ctaText,
                            isLoading = isLoading,
                            onClick = onConfirmUnlock,
                            modifier = Modifier
                                .weight(1.25f)
                                .testTag("confirm_unlock_share_template")
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun DeltaRunTemplateBottomDock(
    isExporting: Boolean,
    onAction: (String) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        DockCircleVectorButton(
            label = stringResource(R.string.share_dock_copy_caption),
            icon = Icons.Filled.Link,
            enabled = !isExporting,
            testTag = "share_copy_caption_button",
            onClick = { onAction("copy_caption") }
        )
        DockCircleVectorButton(
            label = stringResource(R.string.share_dock_save),
            icon = Icons.Filled.Download,
            enabled = !isExporting,
            testTag = "share_save_png_button",
            onClick = { onAction("save") }
        )
        DockCircleVectorButton(
            label = stringResource(R.string.share_dock_copy_clipboard),
            icon = Icons.Filled.ContentCopy,
            enabled = !isExporting,
            testTag = "share_copy_clipboard_button",
            onClick = { onAction("clipboard") }
        )
        DockCircleDrawableButton(
            label = stringResource(R.string.share_dock_stories),
            drawableRes = R.drawable.ic_instagram_logo,
            bgBrush = Brush.linearGradient(
                listOf(InstagramStudioGrad1, InstagramStudioGrad2, InstagramStudioGrad3)
            ),
            enabled = !isExporting,
            testTag = "share_ig_story_button",
            onClick = { onAction("ig_story") }
        )
        DockCircleDrawableButton(
            label = stringResource(R.string.share_dock_whatsapp),
            drawableRes = R.drawable.ic_whatsapp_logo,
            bgBrush = Brush.linearGradient(listOf(WhatsAppGradStart, WhatsAppStudioEnd)),
            enabled = !isExporting,
            testTag = "share_whatsapp_button",
            onClick = { onAction("whatsapp") }
        )
        DockCircleVectorButton(
            label = stringResource(R.string.share_dock_more),
            icon = Icons.Filled.Share,
            enabled = !isExporting,
            testTag = "share_more_apps_button",
            onClick = { onAction("chooser") }
        )
    }
}

@Composable
private fun DockCircleVectorButton(
    label: String,
    icon: ImageVector,
    enabled: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    val colors = LocalDeltaRunColors.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .width(66.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 2.dp)
            .testTag(testTag)
    ) {
        Box(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(54.dp)
                .clip(CircleShape)
                .background(colors.cardBackground)
                .border(1.dp, colors.divider, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label.replace("\n", " "),
                tint = colors.primaryText,
                modifier = Modifier.size(23.dp)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                color = colors.primaryText.copy(alpha = 0.88f),
                fontSize = 11.sp,
                lineHeight = 13.sp,
                fontWeight = FontWeight.Medium
            ),
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun DockCircleDrawableButton(
    label: String,
    drawableRes: Int,
    bgBrush: Brush,
    enabled: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    val colors = LocalDeltaRunColors.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .width(66.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 2.dp)
            .testTag(testTag)
    ) {
        Box(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(54.dp)
                .clip(CircleShape)
                .background(bgBrush),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(drawableRes),
                contentDescription = label.replace("\n", " "),
                tint = Color.Unspecified,
                modifier = Modifier.size(26.dp)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                color = colors.primaryText.copy(alpha = 0.88f),
                fontSize = 11.sp,
                lineHeight = 13.sp,
                fontWeight = FontWeight.Medium
            ),
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}
