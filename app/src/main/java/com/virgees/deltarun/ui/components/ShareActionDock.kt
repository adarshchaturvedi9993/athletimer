package com.virgees.deltarun.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayCircleFilled
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.virgees.deltarun.R
import com.virgees.deltarun.ads.AdLoadStatus
import com.virgees.deltarun.ui.theme.InstagramStudioGrad1
import com.virgees.deltarun.ui.theme.InstagramStudioGrad2
import com.virgees.deltarun.ui.theme.InstagramStudioGrad3
import com.virgees.deltarun.ui.theme.LocalDeltaRunColors
import com.virgees.deltarun.ui.theme.WhatsAppStudioEnd

@Composable
internal fun HighlightShareActionDock(
    isExporting: Boolean,
    isShareUnlocked: Boolean = true,
    rewardedAdStatus: AdLoadStatus = AdLoadStatus.IDLE,
    isNetworkConnected: Boolean = true,
    onWatchAdClick: () -> Unit = {},
    onExportTarget: (String) -> Unit
) {
    val colors = LocalDeltaRunColors.current
    val dockFill = if (colors.isDark) ReferenceModalFillDark else colors.cardBackground
    val dockBorder = when {
        !isShareUnlocked -> ReferenceAmber.copy(alpha = 0.65f)
        colors.isDark -> ReferenceModalBorderDark
        else -> colors.hairline
    }
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = dockFill,
        border = BorderStroke(1.dp, dockBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (!isShareUnlocked) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (colors.isDark) ReferenceAmberBgDark else ReferenceAmber.copy(alpha = 0.14f))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = null,
                        tint = ReferenceAmberSolid,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = stringResource(R.string.share_reward_gate_banner),
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = if (colors.isDark) Color(0xFFF6ECE8) else colors.primaryText,
                            fontWeight = FontWeight.SemiBold
                        ),
                        modifier = Modifier.weight(1f)
                    )
                }

                val unlockLabel = when {
                    !isNetworkConnected -> stringResource(R.string.ad_status_offline)
                    rewardedAdStatus == AdLoadStatus.LOADING -> stringResource(R.string.ad_status_loading)
                    rewardedAdStatus == AdLoadStatus.UNAVAILABLE -> stringResource(R.string.ad_status_retry)
                    else -> stringResource(R.string.share_reward_unlock_cta)
                }
                ReferenceAmberPillButton(
                    text = unlockLabel,
                    enabled = !isExporting,
                    isLoading = rewardedAdStatus == AdLoadStatus.LOADING && isNetworkConnected,
                    leadingIcon = Icons.Filled.PlayCircleFilled,
                    onClick = onWatchAdClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("share_unlock_rewarded_button")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(InstagramStudioGrad1, InstagramStudioGrad2, InstagramStudioGrad3)
                            ),
                            alpha = if (isShareUnlocked) 1f else 0.72f
                        )
                        .clickable(enabled = !isExporting) { onExportTarget("ig_story") }
                        .testTag("share_ig_story_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_instagram_logo),
                            contentDescription = null,
                            tint = Color.Unspecified,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = stringResource(R.string.share_btn_ig_story),
                            style = MaterialTheme.typography.labelLarge.copy(
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            ),
                            maxLines = 1
                        )
                        if (!isShareUnlocked) {
                            Icon(
                                imageVector = Icons.Filled.Lock,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.9f),
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(CircleShape)
                        .background(WhatsAppStudioEnd.copy(alpha = if (isShareUnlocked) 1f else 0.72f))
                        .clickable(enabled = !isExporting) { onExportTarget("whatsapp") }
                        .testTag("share_whatsapp_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_whatsapp_logo),
                            contentDescription = null,
                            tint = Color.Unspecified,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = stringResource(R.string.share_btn_whatsapp),
                            style = MaterialTheme.typography.labelLarge.copy(
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            ),
                            maxLines = 1
                        )
                        if (!isShareUnlocked) {
                            Icon(
                                imageVector = Icons.Filled.Lock,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.9f),
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ReferenceCreamPillButton(
                    text = stringResource(R.string.share_btn_save),
                    enabled = !isExporting,
                    leadingIcon = if (isShareUnlocked) Icons.Filled.Download else Icons.Filled.Lock,
                    onClick = { onExportTarget("save") },
                    modifier = Modifier
                        .weight(0.95f)
                        .testTag("share_save_png_button")
                )

                if (isShareUnlocked) {
                    ReferencePrimaryPillButton(
                        text = stringResource(R.string.share_btn_more),
                        enabled = !isExporting,
                        leadingIcon = if (isExporting) null else Icons.Filled.Share,
                        onClick = { onExportTarget("chooser") },
                        modifier = Modifier
                            .weight(1.25f)
                            .testTag("share_more_apps_button")
                    )
                } else {
                    ReferenceSecondaryPillButton(
                        text = stringResource(R.string.share_btn_more),
                        enabled = !isExporting,
                        onClick = { onExportTarget("chooser") },
                        modifier = Modifier
                            .weight(1.25f)
                            .testTag("share_more_apps_button")
                    )
                }
            }
        }
    }
}
