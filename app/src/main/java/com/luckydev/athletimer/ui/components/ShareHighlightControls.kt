package com.luckydev.athletimer.ui.components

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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayCircleFilled
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.luckydev.athletimer.R
import com.luckydev.athletimer.ads.AdLoadStatus
import com.luckydev.athletimer.share.HighlightAspectRatio
import com.luckydev.athletimer.share.HighlightShareData
import com.luckydev.athletimer.share.HighlightTemplateStyle
import com.luckydev.athletimer.ui.theme.BebasNeueFontFamily
import com.luckydev.athletimer.ui.theme.InstagramStudioGrad1
import com.luckydev.athletimer.ui.theme.InstagramStudioGrad2
import com.luckydev.athletimer.ui.theme.InstagramStudioGrad3
import com.luckydev.athletimer.ui.theme.LocalAthletimerColors
import com.luckydev.athletimer.ui.theme.WhatsAppGradStart
import com.luckydev.athletimer.ui.theme.WhatsAppStudioEnd

@Composable
internal fun ShareHighlightTopBar(
    showCustomizePanel: Boolean,
    onDismiss: () -> Unit,
    onToggleCustomize: () -> Unit
) {
    val colors = LocalAthletimerColors.current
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
            AthletimerMark(
                accentColor = colors.brandAccent,
                secondaryColor = colors.accent,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = stringResource(R.string.share_templates_title),
                style = TextStyle(
                    fontFamily = BebasNeueFontFamily,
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
internal fun CustomizeTemplateDrawer(
    data: HighlightShareData,
    headlineInput: String,
    selectedRatio: HighlightAspectRatio,
    showPromoFooter: Boolean,
    onHeadlineChange: (String) -> Unit,
    onRatioSelect: (HighlightAspectRatio) -> Unit,
    onTogglePromoFooter: () -> Unit
) {
    val colors = LocalAthletimerColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.secondaryBackground)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val ratios = listOf(
                HighlightAspectRatio.STORY_9_16 to stringResource(R.string.share_ratio_story),
                HighlightAspectRatio.FEED_4_5 to stringResource(R.string.share_ratio_feed),
                HighlightAspectRatio.SQUARE_1_1 to stringResource(R.string.share_ratio_square)
            )
            ratios.forEach { (ratio, label) ->
                val active = selectedRatio == ratio
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (active) colors.brandAccent.copy(alpha = 0.16f) else colors.cardBackground,
                    border = BorderStroke(1.dp, if (active) colors.brandAccent else colors.divider),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onRatioSelect(ratio) }
                        .testTag("share_ratio_${ratio.name.lowercase()}")
                ) {
                    Box(
                        modifier = Modifier.padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = if (active) colors.brandAccent else colors.secondaryText,
                                fontWeight = FontWeight.Bold
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = headlineInput,
                onValueChange = { if (it.length <= 36) onHeadlineChange(it) },
                label = { Text(stringResource(R.string.share_headline_label)) },
                placeholder = { Text(stringResource(R.string.share_headline_placeholder)) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.brandAccent,
                    unfocusedBorderColor = colors.divider,
                    focusedLabelColor = colors.brandAccent,
                    unfocusedLabelColor = colors.secondaryText,
                    focusedTextColor = colors.primaryText,
                    unfocusedTextColor = colors.primaryText
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("share_headline_input")
            )

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (showPromoFooter) colors.brandAccent.copy(alpha = 0.16f) else colors.cardBackground,
                border = BorderStroke(1.dp, if (showPromoFooter) colors.brandAccent else colors.divider),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onTogglePromoFooter)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (showPromoFooter) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = null,
                            tint = colors.brandAccent,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Text(
                        text = stringResource(R.string.share_toggle_brand),
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = colors.primaryText,
                            fontWeight = FontWeight.SemiBold
                        ),
                        maxLines = 1
                    )
                }
            }
        }

        val context = LocalContext.current
        val morningRunPreset = stringResource(R.string.share_preset_morning_run)
        val tempoPushPreset = stringResource(R.string.share_preset_tempo_push)
        val eveningMilesPreset = stringResource(R.string.share_preset_evening_miles)
        val raceReadyPreset = stringResource(R.string.share_preset_race_ready)
        val trackSessionPreset = stringResource(R.string.share_preset_track_session)
        val speedWorkPreset = stringResource(R.string.share_preset_speed_work)
        val presets = remember(
            context,
            data.hasGpsRoute,
            data.isPersonalBest,
            morningRunPreset,
            tempoPushPreset,
            eveningMilesPreset,
            raceReadyPreset,
            trackSessionPreset,
            speedWorkPreset
        ) {
            buildList {
                add(data.defaultHeadline(context))
                if (data.hasGpsRoute) {
                    add(morningRunPreset)
                    add(tempoPushPreset)
                    add(eveningMilesPreset)
                    add(raceReadyPreset)
                } else {
                    add(trackSessionPreset)
                    add(speedWorkPreset)
                    add(raceReadyPreset)
                }
            }.distinct()
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            presets.forEach { preset ->
                val isActive = headlineInput.equals(preset, ignoreCase = true)
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (isActive) colors.brandAccent.copy(alpha = 0.16f) else colors.cardBackground,
                    border = BorderStroke(1.dp, if (isActive) colors.brandAccent else colors.divider),
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onHeadlineChange(preset) }
                ) {
                    Text(
                        text = preset,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = if (isActive) colors.brandAccent else colors.secondaryText,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.sp
                        ),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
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
    val colors = LocalAthletimerColors.current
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
    val colors = LocalAthletimerColors.current
    val ctaText = when {
        !isNetworkConnected -> stringResource(R.string.ad_status_offline)
        rewardedAdStatus == AdLoadStatus.LOADING -> stringResource(R.string.ad_status_loading)
        rewardedAdStatus == AdLoadStatus.UNAVAILABLE -> stringResource(R.string.ad_status_retry)
        else -> stringResource(R.string.share_template_unlock_dialog_cta)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.cardBackground,
        titleContentColor = colors.primaryText,
        textContentColor = colors.secondaryText,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = null,
                    tint = colors.brandAccent
                )
                Text(
                    text = stringResource(R.string.share_template_unlock_dialog_title),
                    style = MaterialTheme.typography.titleLarge.copy(color = colors.primaryText)
                )
            }
        },
        text = {
            Text(
                text = stringResource(R.string.share_template_unlock_dialog_msg, template.displayName),
                style = MaterialTheme.typography.bodyMedium.copy(color = colors.secondaryText)
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirmUnlock,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.brandAccent,
                    contentColor = Color.White
                ),
                modifier = Modifier.testTag("confirm_unlock_share_template")
            ) {
                Icon(
                    imageVector = Icons.Filled.PlayCircleFilled,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = ctaText,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = stringResource(R.string.action_cancel),
                    color = colors.secondaryText
                )
            }
        }
    )
}

@Composable
internal fun AthletimerTemplateBottomDock(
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
    val colors = LocalAthletimerColors.current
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
    val colors = LocalAthletimerColors.current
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
