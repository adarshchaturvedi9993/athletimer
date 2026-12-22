package com.virgees.deltarun.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.virgees.deltarun.R
import com.virgees.deltarun.ads.AdLoadStatus
import com.virgees.deltarun.ui.theme.LocalDeltaRunColors
import com.virgees.deltarun.widget.DeltaRunWidgetSpec

@Composable
fun WidgetUnlockDialog(
    widgetSpec: DeltaRunWidgetSpec,
    rewardedAdStatus: AdLoadStatus = AdLoadStatus.IDLE,
    isNetworkConnected: Boolean = true,
    onConfirmUnlock: () -> Unit,
    onDismiss: () -> Unit
) {
    val widgetName = stringResource(widgetSpec.titleRes)
    val colors = LocalDeltaRunColors.current
    val titleColor = if (colors.isDark) Color(0xFFF6ECE8) else colors.primaryText
    val bodyColor = if (colors.isDark) ReferenceBodyMutedDark else colors.secondaryText
    val badgeBg = if (colors.isDark) ReferenceAmberBgDark else ReferenceAmber.copy(alpha = 0.14f)
    val isLoading = isNetworkConnected && rewardedAdStatus == AdLoadStatus.LOADING
    val ctaText = when {
        !isNetworkConnected -> stringResource(R.string.ad_status_offline)
        rewardedAdStatus == AdLoadStatus.LOADING -> stringResource(R.string.ad_status_loading)
        rewardedAdStatus == AdLoadStatus.UNAVAILABLE -> stringResource(R.string.ad_status_retry)
        else -> stringResource(R.string.widget_unlock_dialog_cta)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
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
                modifier = Modifier.testTag("widget_unlock_dialog")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp, vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    ReferenceIconBadge(
                        size = 46.dp,
                        tintBackground = badgeBg,
                        tintBorder = amberAccent
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Widgets,
                            contentDescription = stringResource(R.string.widget_unlock_dialog_title),
                            tint = amberAccent,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = stringResource(R.string.widget_unlock_dialog_title).uppercase(),
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = titleColor,
                            fontWeight = FontWeight.Bold,
                            fontSize = 19.sp,
                            letterSpacing = 0.8.sp
                        ),
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = stringResource(R.string.widget_unlock_dialog_msg, widgetName),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = bodyColor,
                            lineHeight = 21.sp
                        ),
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(22.dp))
                    val isStatusLabel = !isNetworkConnected ||
                        rewardedAdStatus == AdLoadStatus.LOADING ||
                        rewardedAdStatus == AdLoadStatus.UNAVAILABLE
                    ReferenceAmberPillButton(
                        text = ctaText,
                        isLoading = isLoading,
                        uppercaseText = !isStatusLabel,
                        leadingIcon = if (!isLoading) Icons.Outlined.PlayCircle else null,
                        onClick = onConfirmUnlock,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("widget_unlock_confirm_btn")
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    ReferenceSecondaryPillButton(
                        text = stringResource(R.string.action_cancel),
                        onClick = onDismiss,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("widget_unlock_cancel_btn")
                    )
                }
            }
        }
    }
}

