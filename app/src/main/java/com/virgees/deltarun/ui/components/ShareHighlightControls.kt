package com.virgees.deltarun.ui.components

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
import androidx.compose.material.icons.outlined.Contrast
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.virgees.deltarun.R
import com.virgees.deltarun.ads.AdLoadStatus
import com.virgees.deltarun.share.HighlightTemplateStyle
import com.virgees.deltarun.ui.theme.InstagramStudioGrad1
import com.virgees.deltarun.ui.theme.InstagramStudioGrad2
import com.virgees.deltarun.ui.theme.InstagramStudioGrad3
import com.virgees.deltarun.ui.theme.LocalDeltaRunColors
import com.virgees.deltarun.ui.theme.RobotoCondensedFontFamily
import com.virgees.deltarun.ui.theme.WhatsAppGradStart
import com.virgees.deltarun.ui.theme.WhatsAppStudioEnd

@Composable
internal fun ShareHighlightTopBar(
    showCustomizePanel: Boolean,
    onDismiss: () -> Unit,
    onToggleTheme: (() -> Unit)? = null,
    onToggleCustomize: () -> Unit
) {
    val colors = LocalDeltaRunColors.current
    val chipBg = when {
        showCustomizePanel && colors.isDark -> ReferencePrimaryBtnTopDark.copy(alpha = 0.35f)
        showCustomizePanel -> colors.accent.copy(alpha = 0.14f)
        colors.isDark -> ReferenceBadgeBgDark
        else -> colors.surfaceSubtle
    }
    val chipBorder = when {
        showCustomizePanel && colors.isDark -> ReferencePrimaryBtnBorderDark
        showCustomizePanel -> colors.accent
        colors.isDark -> ReferenceBadgeBorderDark
        else -> colors.hairline
    }
    val chipInk = when {
        showCustomizePanel && colors.isDark -> Color(0xFFF6ECE8)
        showCustomizePanel -> colors.accent
        colors.isDark -> Color(0xFFF6ECE8)
        else -> colors.primaryText
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        ReferenceCircularIconButton(
            icon = Icons.Filled.Close,
            contentDescription = stringResource(R.string.action_close),
            onClick = onDismiss,
            modifier = Modifier.testTag("share_studio_close")
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            ReferenceAppIconBadge(size = 30.dp)
            Text(
                text = stringResource(R.string.share_studio_title_full).uppercase(),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = RobotoCondensedFontFamily,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                    color = if (colors.isDark) Color(0xFFF6ECE8) else colors.primaryText
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (onToggleTheme != null) {
            ReferenceCircularIconButton(
                icon = Icons.Outlined.Contrast,
                contentDescription = stringResource(R.string.settings_theme_label),
                onClick = onToggleTheme,
                visualSize = 38.dp
            )
        }
        Surface(
            shape = CircleShape,
            color = chipBg,
            border = BorderStroke(1.dp, chipBorder),
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .clip(CircleShape)
                .clickable(onClick = onToggleCustomize)
                .testTag("share_customize_button")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Tune,
                    contentDescription = stringResource(R.string.share_customize_cta),
                    tint = chipInk,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = stringResource(R.string.share_customize_cta).uppercase(),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = RobotoCondensedFontFamily,
                        color = chipInk,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp
                    ),
                    maxLines = 1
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
    val barBg = if (colors.isDark) ReferenceAmberBgDark else ReferenceAmber.copy(alpha = 0.14f)
    val barBorder = ReferenceAmber.copy(alpha = if (colors.isDark) 0.72f else 0.6f)
    val barInk = if (colors.isDark) Color(0xFFF6ECE8) else colors.primaryText
    val isLoading = rewardedAdStatus == AdLoadStatus.LOADING && isNetworkConnected

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(barBg)
            .border(1.dp, barBorder, RoundedCornerShape(18.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = Icons.Filled.Lock,
            contentDescription = null,
            tint = ReferenceAmberSolid,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = bannerText ?: stringResource(R.string.share_reward_gate_banner),
            style = MaterialTheme.typography.labelSmall.copy(
                color = barInk,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold
            ),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        ReferenceAmberPillButton(
            text = unlockLabel,
            enabled = !isExporting,
            isLoading = isLoading,
            leadingIcon = Icons.Filled.PlayCircleFilled,
            onClick = onWatchAdClick,
            modifier = Modifier.testTag("share_unlock_rewarded_button")
        )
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
            val amberAccent = if (colors.isDark) ReferenceAmber else colors.warning
            ReferenceModalCard(
                borderColor = amberAccent.copy(alpha = 0.85f),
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
                            tintBorder = amberAccent
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ReceiptLong,
                                contentDescription = stringResource(R.string.share_template_unlock_dialog_title),
                                tint = amberAccent,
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
    val colors = LocalDeltaRunColors.current
    val secBg = if (colors.isDark) ReferenceSecondaryBtnDark else colors.surfaceSubtle
    val secBorder = if (colors.isDark) ReferenceSecondaryBtnBorderDark else colors.hairline
    val titleColor = if (colors.isDark) Color(0xFFF6ECE8) else colors.primaryText

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Row 1: 3-column social share pills (IG STORY crimson | WHATSAPP | MORE APPS)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ReferencePrimaryPillButton(
                text = stringResource(R.string.share_btn_ig_story),
                enabled = !isExporting,
                onClick = { onAction("ig_story") },
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("share_ig_story_button")
            )
            Surface(
                onClick = { onAction("whatsapp") },
                enabled = !isExporting,
                shape = CircleShape,
                color = secBg,
                border = BorderStroke(1.dp, secBorder),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("share_whatsapp_button")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(horizontal = 8.dp)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_whatsapp_logo),
                        contentDescription = null,
                        tint = Color.Unspecified,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = stringResource(R.string.share_btn_whatsapp).uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = RobotoCondensedFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = titleColor,
                            letterSpacing = 0.4.sp
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Surface(
                onClick = { onAction("chooser") },
                enabled = !isExporting,
                shape = CircleShape,
                color = secBg,
                border = BorderStroke(1.dp, secBorder),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("share_more_apps_button")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(horizontal = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Share,
                        contentDescription = null,
                        tint = titleColor,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = stringResource(R.string.share_btn_more).uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = RobotoCondensedFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = titleColor,
                            letterSpacing = 0.4.sp
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Row 2: 2-column utility pills (SAVE PNG cream | COPY CAPTION dark)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ReferenceCreamPillButton(
                text = stringResource(R.string.share_btn_save),
                enabled = !isExporting,
                leadingIcon = Icons.Filled.Download,
                onClick = { onAction("save") },
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("share_save_png_button")
            )
            ReferenceSecondaryPillButton(
                text = stringResource(R.string.share_btn_copy_caption),
                enabled = !isExporting,
                leadingIcon = Icons.Filled.ContentCopy,
                onClick = { onAction("copy_caption") },
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("share_copy_caption_button")
            )
        }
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
                .background(if (colors.isDark) ReferenceSecondaryBtnDark else colors.surfaceSubtle)
                .border(
                    1.dp,
                    if (colors.isDark) ReferenceSecondaryBtnBorderDark else colors.hairline,
                    CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label.replace("\n", " "),
                tint = if (colors.isDark) Color(0xFFF6ECE8) else colors.primaryText,
                modifier = Modifier.size(22.dp)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = RobotoCondensedFontFamily,
                color = if (colors.isDark) ReferenceBodyMutedDark else colors.primaryText,
                fontSize = 11.sp,
                lineHeight = 13.sp,
                fontWeight = FontWeight.SemiBold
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
