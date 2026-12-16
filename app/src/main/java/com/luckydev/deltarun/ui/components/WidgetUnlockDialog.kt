package com.luckydev.deltarun.ui.components

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.luckydev.deltarun.R
import com.luckydev.deltarun.ads.AdLoadStatus
import com.luckydev.deltarun.ui.theme.LocalDeltaRunColors
import com.luckydev.deltarun.widget.DeltaRunWidgetSpec

@Composable
fun WidgetUnlockDialog(
    widgetSpec: DeltaRunWidgetSpec,
    rewardedAdStatus: AdLoadStatus = AdLoadStatus.IDLE,
    isNetworkConnected: Boolean = true,
    onConfirmUnlock: () -> Unit,
    onDismiss: () -> Unit
) {
    val widgetName = stringResource(widgetSpec.titleRes)
    val dialogColors = LocalDeltaRunColors.current
    val buttonContentColor = if (dialogColors.isDark) dialogColors.background else Color.White
    val isLoading = isNetworkConnected && rewardedAdStatus == AdLoadStatus.LOADING
    val ctaText = when {
        !isNetworkConnected -> stringResource(R.string.ad_status_offline)
        rewardedAdStatus == AdLoadStatus.LOADING -> stringResource(R.string.ad_status_loading)
        rewardedAdStatus == AdLoadStatus.UNAVAILABLE -> stringResource(R.string.ad_status_retry)
        else -> stringResource(R.string.widget_unlock_dialog_cta)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = dialogColors.cardBackground,
        titleContentColor = dialogColors.primaryText,
        textContentColor = dialogColors.secondaryText,
        title = {
            Text(
                text = stringResource(R.string.widget_unlock_dialog_title),
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Text(
                text = stringResource(R.string.widget_unlock_dialog_msg, widgetName),
                style = MaterialTheme.typography.bodyLarge
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirmUnlock,
                colors = ButtonDefaults.buttonColors(
                    containerColor = dialogColors.accent,
                    contentColor = buttonContentColor
                ),
                modifier = Modifier.testTag("widget_unlock_confirm_btn")
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        strokeWidth = 2.dp,
                        color = buttonContentColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Text(
                    text = ctaText,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("widget_unlock_cancel_btn")
            ) {
                Text(
                    text = stringResource(R.string.action_cancel),
                    color = dialogColors.secondaryText
                )
            }
        }
    )
}
