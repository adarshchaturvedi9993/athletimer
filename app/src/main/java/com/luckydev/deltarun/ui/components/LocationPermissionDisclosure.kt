package com.luckydev.deltarun.ui.components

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
import com.luckydev.deltarun.R
import com.luckydev.deltarun.ui.legal.LegalDocumentType
import com.luckydev.deltarun.ui.screens.LegalDocumentDialog
import com.luckydev.deltarun.ui.theme.SoraFontFamily
import com.luckydev.deltarun.ui.theme.LocalDeltaRunColors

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
    val colors = LocalDeltaRunColors.current
    var showPrivacyPolicy by rememberSaveable { mutableStateOf(false) }

    val titleColor = if (colors.isDark) Color(0xFFF6ECE8) else colors.primaryText
    val bodyColor = if (colors.isDark) ReferenceBodyMutedDark else colors.secondaryText
    val badgeBg = if (colors.isDark) ReferenceDangerBgDark else colors.accent.copy(alpha = 0.12f)
    val badgeBorder = if (colors.isDark) ReferencePrimaryBtnBorderDark else colors.accent
    val iconTint = if (colors.isDark) Color(0xFFF6ECE8) else colors.accent

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = false
        )
    ) {
        androidx.compose.foundation.layout.Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            ReferenceModalCard(
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .testTag("location_disclosure_dialog")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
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
                            tintBorder = badgeBorder
                        ) {
                            Icon(
                                imageVector = Icons.Filled.LocationOn,
                                contentDescription = stringResource(R.string.location_disclosure_title_ref),
                                tint = iconTint,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Text(
                            text = stringResource(R.string.location_disclosure_title_ref).uppercase(),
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
                        text = stringResource(R.string.location_disclosure_message_ref),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = bodyColor,
                            lineHeight = 21.sp
                        )
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    TextButton(
                        onClick = { showPrivacyPolicy = true },
                        modifier = Modifier
                            .align(Alignment.Start)
                            .minimumInteractiveComponentSize()
                            .testTag("location_disclosure_privacy_policy_link")
                    ) {
                        Text(
                            text = stringResource(R.string.legal_read_privacy_policy),
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = if (colors.isDark) ReferencePrimaryBtnBorderDark else colors.accent,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ReferenceSecondaryPillButton(
                            text = stringResource(R.string.location_disclosure_not_now),
                            onClick = onDismiss,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("location_disclosure_cancel_button")
                        )
                        ReferencePrimaryPillButton(
                            text = stringResource(R.string.location_disclosure_allow_ref),
                            onClick = onContinue,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("location_disclosure_continue_button")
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
    val colors = LocalDeltaRunColors.current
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
