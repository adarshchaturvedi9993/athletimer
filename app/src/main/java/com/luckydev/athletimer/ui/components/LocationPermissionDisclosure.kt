package com.luckydev.athletimer.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.luckydev.athletimer.R
import com.luckydev.athletimer.ui.legal.LegalDocumentType
import com.luckydev.athletimer.ui.screens.LegalDocumentDialog
import com.luckydev.athletimer.ui.theme.BebasNeueFontFamily
import com.luckydev.athletimer.ui.theme.LocalAthletimerColors

enum class LocationDisclosureMode {
    FOREGROUND,
    BACKGROUND
}

@Composable
fun LocationPermissionDisclosureDialog(
    mode: LocationDisclosureMode,
    onContinue: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalAthletimerColors.current
    val primaryContentColor = if (colors.isDark) colors.background else Color.White
    var showPrivacyPolicy by rememberSaveable { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = false
        )
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 560.dp)
                .testTag("location_disclosure_dialog"),
            shape = RoundedCornerShape(24.dp),
            color = colors.cardBackground,
            border = BorderStroke(1.dp, colors.divider),
            tonalElevation = 8.dp
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = if (mode == LocationDisclosureMode.BACKGROUND) {
                            Icons.Filled.LocationOn
                        } else {
                            Icons.Filled.MyLocation
                        },
                        contentDescription = null,
                        tint = colors.accent,
                        modifier = Modifier.size(28.dp)
                    )
                    Text(
                        text = stringResource(R.string.location_disclosure_title),
                        style = TextStyle(
                            fontFamily = BebasNeueFontFamily,
                            fontSize = 24.sp,
                            letterSpacing = 1.2.sp,
                            color = colors.primaryText
                        )
                    )
                }

                Text(
                    text = stringResource(R.string.location_disclosure_subtitle),
                    style = MaterialTheme.typography.bodyMedium.copy(color = colors.secondaryText)
                )

                if (mode == LocationDisclosureMode.BACKGROUND) {
                    Surface(
                        color = colors.accent.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = stringResource(R.string.location_disclosure_bg_focus_note),
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = colors.primaryText,
                                fontWeight = FontWeight.SemiBold,
                                lineHeight = 18.sp
                            ),
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                DisclosureInfoCard(
                    icon = Icons.Filled.MyLocation,
                    title = stringResource(R.string.location_disclosure_fg_title),
                    body = stringResource(R.string.location_disclosure_fg_desc),
                    highlighted = mode == LocationDisclosureMode.FOREGROUND
                )

                DisclosureInfoCard(
                    icon = Icons.Filled.LocationOn,
                    title = stringResource(R.string.location_disclosure_bg_title),
                    body = stringResource(R.string.location_disclosure_bg_desc),
                    highlighted = mode == LocationDisclosureMode.BACKGROUND
                )

                DisclosureInfoCard(
                    icon = Icons.Filled.NotificationsActive,
                    title = stringResource(R.string.notification_tracking_title),
                    body = stringResource(R.string.location_disclosure_privacy_note),
                    highlighted = false,
                    trailingIcon = Icons.Filled.Lock
                )

                TextButton(
                    onClick = { showPrivacyPolicy = true },
                    modifier = Modifier
                        .align(Alignment.Start)
                        .minimumInteractiveComponentSize()
                        .testTag("location_disclosure_privacy_policy_link")
                ) {
                    Text(
                        text = stringResource(R.string.legal_read_privacy_policy),
                        color = colors.accent,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        border = BorderStroke(1.dp, colors.divider),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(0.9f)
                            .heightIn(min = 48.dp)
                            .testTag("location_disclosure_cancel_button")
                    ) {
                        Text(
                            text = stringResource(R.string.location_disclosure_not_now),
                            color = colors.secondaryText,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Button(
                        onClick = onContinue,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.accent,
                            contentColor = primaryContentColor
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1.25f)
                            .heightIn(min = 48.dp)
                            .testTag("location_disclosure_continue_button")
                    ) {
                        Text(
                            text = stringResource(R.string.location_disclosure_continue),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }

    if (showPrivacyPolicy) {
        LegalDocumentDialog(
            docType = LegalDocumentType.PRIVACY_POLICY,
            onDismiss = { showPrivacyPolicy = false }
        )
    }
}

@Composable
private fun DisclosureInfoCard(
    icon: ImageVector,
    title: String,
    body: String,
    highlighted: Boolean,
    trailingIcon: ImageVector? = null
) {
    val colors = LocalAthletimerColors.current
    Surface(
        color = colors.secondaryBackground,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(
            width = 1.dp,
            color = if (highlighted) colors.accent.copy(alpha = 0.65f) else colors.divider
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.accent,
                modifier = Modifier.size(20.dp)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall.copy(
                            color = colors.primaryText,
                            fontWeight = FontWeight.Bold
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    if (trailingIcon != null) {
                        Icon(
                            imageVector = trailingIcon,
                            contentDescription = null,
                            tint = colors.secondaryAccent,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = colors.secondaryText,
                        lineHeight = 17.sp
                    )
                )
            }
        }
    }
}
