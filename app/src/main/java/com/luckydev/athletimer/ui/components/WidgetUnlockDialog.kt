package com.luckydev.athletimer.ui.components

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import com.luckydev.athletimer.R
import com.luckydev.athletimer.ui.theme.LocalAthletimerColors
import com.luckydev.athletimer.widget.AthletimerWidgetSpec

@Composable
fun WidgetUnlockDialog(
    widgetSpec: AthletimerWidgetSpec,
    onConfirmUnlock: () -> Unit,
    onDismiss: () -> Unit
) {
    val widgetName = stringResource(widgetSpec.titleRes)
    val dialogColors = LocalAthletimerColors.current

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
                    contentColor = if (dialogColors.isDark) dialogColors.background else Color.White
                ),
                modifier = Modifier.testTag("widget_unlock_confirm_btn")
            ) {
                Text(
                    text = stringResource(R.string.widget_unlock_dialog_cta),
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
