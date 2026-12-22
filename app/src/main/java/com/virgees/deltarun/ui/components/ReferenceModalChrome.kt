package com.virgees.deltarun.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.virgees.deltarun.R
import com.virgees.deltarun.ui.theme.LocalDeltaRunColors

internal val ReferenceModalFillDark = Color(0xFF281118)
internal val ReferenceModalBorderDark = Color(0xFF421E2A)
internal val ReferenceInsetFillDark = Color(0xFF190A0F)
internal val ReferenceInsetBorderDark = Color(0xFF3A1A25)
internal val ReferenceSecondaryBtnDark = Color(0xFF341822)
internal val ReferenceSecondaryBtnBorderDark = Color(0xFF4B2533)
internal val ReferencePrimaryBtnTopDark = Color(0xFF8C1D32)
internal val ReferencePrimaryBtnBottomDark = Color(0xFF6B1525)
internal val ReferencePrimaryBtnBorderDark = Color(0xFFC94B63)
internal val ReferenceBadgeBgDark = Color(0xFF361923)
internal val ReferenceBadgeBorderDark = Color(0xFF522836)
internal val ReferenceEmeraldBright = Color(0xFF1BE06B)
internal val ReferenceEmeraldBgDark = Color(0xFF103320)
internal val ReferenceCreamFill = Color(0xFFF3ECE0)
internal val ReferenceCreamInk = Color(0xFF18080D)
internal val ReferenceDangerRed = Color(0xFFE5484D)
internal val ReferenceDangerBgDark = Color(0xFF471521)
internal val ReferenceBodyMutedDark = Color(0xFFD9C5C8)
internal val ReferenceAmber = Color(0xFFE5A030)
internal val ReferenceAmberSolid = Color(0xFFF59E0B)
internal val ReferenceAmberBgDark = Color(0xFF3B2810)
internal val ReferenceAmberInk = Color(0xFF18080D)
internal val ReferenceEmeraldInk = Color(0xFF0B2414)
internal val ReferenceRoseAccent = Color(0xFFE55B75)

@Composable
internal fun ReferenceAppIconBadge(
    size: Dp = 36.dp,
    modifier: Modifier = Modifier
) {
    Image(
        painter = painterResource(id = R.drawable.deltarun_brand_logo_round),
        contentDescription = stringResource(R.string.app_name),
        contentScale = ContentScale.Crop,
        modifier = modifier
            .size(size)
            .clip(CircleShape)
    )
}

@Composable
internal fun ReferenceModalCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(26.dp),
    borderColor: Color? = null,
    borderWidth: Dp = 1.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = LocalDeltaRunColors.current
    val fill = if (colors.isDark) ReferenceModalFillDark else colors.cardBackground
    val strokeColor = borderColor ?: if (colors.isDark) ReferenceModalBorderDark else colors.hairline

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        color = fill,
        shadowElevation = 0.dp,
        tonalElevation = 0.dp,
        border = BorderStroke(borderWidth, strokeColor)
    ) {
        Box(content = content)
    }
}

@Composable
internal fun ReferenceIconBadge(
    modifier: Modifier = Modifier,
    size: Dp = 42.dp,
    tintBackground: Color? = null,
    tintBorder: Color? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = LocalDeltaRunColors.current
    val bg = tintBackground ?: if (colors.isDark) ReferenceBadgeBgDark else colors.surfaceSubtle
    val border = tintBorder ?: if (colors.isDark) ReferenceBadgeBorderDark else colors.hairline

    Surface(
        modifier = modifier.size(size),
        shape = CircleShape,
        color = bg,
        border = BorderStroke(1.dp, border)
    ) {
        Box(contentAlignment = Alignment.Center, content = content)
    }
}

@Composable
internal fun ReferencePrimaryPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null
) {
    val colors = LocalDeltaRunColors.current
    val brush = if (colors.isDark) {
        Brush.verticalGradient(
            listOf(
                ReferencePrimaryBtnTopDark.copy(alpha = if (enabled) 1f else 0.45f),
                ReferencePrimaryBtnBottomDark.copy(alpha = if (enabled) 1f else 0.45f)
            )
        )
    } else {
        Brush.verticalGradient(
            listOf(
                colors.accent.copy(alpha = if (enabled) 1f else 0.45f),
                colors.maroonSurface.copy(alpha = if (enabled) 1f else 0.45f)
            )
        )
    }
    val rimColor = if (colors.isDark) {
        ReferencePrimaryBtnBorderDark.copy(alpha = if (enabled) 0.85f else 0.3f)
    } else {
        colors.accent.copy(alpha = 0.35f)
    }

    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        color = Color.Transparent,
        border = BorderStroke(1.dp, rimColor),
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(CircleShape)
            .background(brush)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = text.uppercase(),
                style = MaterialTheme.typography.labelLarge.copy(
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                    fontSize = 13.sp
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
internal fun ReferenceSecondaryPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null
) {
    val colors = LocalDeltaRunColors.current
    val bg = if (colors.isDark) ReferenceSecondaryBtnDark else colors.surfaceSubtle
    val border = if (colors.isDark) ReferenceSecondaryBtnBorderDark else colors.hairline
    val ink = if (colors.isDark) Color(0xFFF6ECE8) else colors.primaryText

    Button(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = bg,
            contentColor = ink,
            disabledContainerColor = bg.copy(alpha = 0.5f),
            disabledContentColor = ink.copy(alpha = 0.5f)
        ),
        border = BorderStroke(0.75.dp, border),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        modifier = modifier.heightIn(min = 48.dp)
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(
            text = text.uppercase(),
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
                fontSize = 13.sp
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
internal fun ReferenceCreamPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null
) {
    val colors = LocalDeltaRunColors.current
    val bg = if (colors.isDark) ReferenceCreamFill else colors.accent
    val ink = if (colors.isDark) ReferenceCreamInk else colors.onAccent

    Button(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = bg,
            contentColor = ink
        ),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        modifier = modifier.heightIn(min = 48.dp)
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(
            text = text.uppercase(),
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
                fontSize = 13.sp
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
internal fun ReferenceAmberPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    uppercaseText: Boolean = true,
    leadingIcon: ImageVector? = null
) {
    val bg = ReferenceAmberSolid.copy(alpha = if (enabled) 1f else 0.55f)
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = bg,
            contentColor = ReferenceAmberInk,
            disabledContainerColor = bg,
            disabledContentColor = ReferenceAmberInk.copy(alpha = 0.65f)
        ),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        modifier = modifier.heightIn(min = 48.dp)
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                strokeWidth = 2.dp,
                color = ReferenceAmberInk,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
        } else if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(
            text = if (uppercaseText) text.uppercase() else text,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.6.sp,
                fontSize = 12.5.sp
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
internal fun ReferenceEmeraldPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null
) {
    val bg = ReferenceEmeraldBright.copy(alpha = if (enabled) 1f else 0.5f)
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = bg,
            contentColor = ReferenceEmeraldInk,
            disabledContainerColor = bg,
            disabledContentColor = ReferenceEmeraldInk.copy(alpha = 0.65f)
        ),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        modifier = modifier.heightIn(min = 48.dp)
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
        }
        Text(
            text = text.uppercase(),
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.5.sp,
                fontSize = 12.sp
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
internal fun ReferenceCircularIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    visualSize: Dp = 40.dp
) {
    val colors = LocalDeltaRunColors.current
    val bg = if (colors.isDark) ReferenceBadgeBgDark else colors.surfaceSubtle
    val border = if (colors.isDark) ReferenceBadgeBorderDark else colors.hairline
    val iconTint = if (colors.isDark) Color(0xFFF6ECE8) else colors.primaryText

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(visualSize)
            .clip(CircleShape)
            .background(bg)
            .clickable(onClick = onClick)
    ) {
        Surface(
            modifier = Modifier.size(visualSize),
            shape = CircleShape,
            color = Color.Transparent,
            border = BorderStroke(0.75.dp, border)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = iconTint,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
internal fun ReferenceDangerPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null
) {
    val bg = ReferenceDangerRed.copy(alpha = if (enabled) 1f else 0.45f)

    Button(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = bg,
            contentColor = Color.White,
            disabledContainerColor = bg,
            disabledContentColor = Color.White.copy(alpha = 0.6f)
        ),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        modifier = modifier.heightIn(min = 48.dp)
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(
            text = text.uppercase(),
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
                fontSize = 13.sp
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
internal fun FinishTimingSessionDialog(
    modeLabel: String,
    formattedTime: String,
    onConfirmSave: () -> Unit,
    onDismissKeep: () -> Unit
) {
    val colors = LocalDeltaRunColors.current
    val titleColor = if (colors.isDark) Color(0xFFF6ECE8) else colors.primaryText
    val bodyColor = if (colors.isDark) ReferenceBodyMutedDark else colors.secondaryText
    val badgeBg = if (colors.isDark) ReferenceDangerBgDark else colors.accent.copy(alpha = 0.12f)
    val badgeBorder = if (colors.isDark) ReferencePrimaryBtnBorderDark else colors.accent.copy(alpha = 0.4f)
    val iconTint = if (colors.isDark) Color(0xFFF6ECE8) else colors.accent

    Dialog(
        onDismissRequest = onDismissKeep,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            ReferenceModalCard(
                modifier = Modifier.testTag("finish_timing_session_dialog")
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
                            tintBorder = badgeBorder
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Flag,
                                contentDescription = stringResource(R.string.dialog_stop_title),
                                tint = iconTint,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Text(
                            text = stringResource(R.string.dialog_stop_title).uppercase(),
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
                        text = stringResource(
                            R.string.dialog_stop_message_ref,
                            modeLabel,
                            formattedTime
                        ),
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
                            text = stringResource(R.string.action_keep_session),
                            onClick = onDismissKeep,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("finish_session_keep_button")
                        )
                        ReferencePrimaryPillButton(
                            text = stringResource(R.string.action_save_record),
                            onClick = onConfirmSave,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("finish_session_save_button")
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun ReferenceDangerConfirmDialog(
    title: String,
    message: String,
    confirmText: String,
    icon: ImageVector,
    solidBadge: Boolean,
    dangerTitle: Boolean,
    dialogTestTag: String,
    confirmTestTag: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalDeltaRunColors.current
    val titleColor = when {
        dangerTitle -> ReferenceDangerRed
        colors.isDark -> Color(0xFFF6ECE8)
        else -> colors.primaryText
    }
    val bodyColor = if (colors.isDark) ReferenceBodyMutedDark else colors.secondaryText
    val badgeBg = if (solidBadge) {
        ReferenceDangerRed
    } else if (colors.isDark) {
        ReferenceDangerBgDark
    } else {
        ReferenceDangerRed.copy(alpha = 0.12f)
    }
    val badgeBorder = ReferenceDangerRed
    val iconTint = if (solidBadge) Color.White else ReferenceDangerRed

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
            ReferenceModalCard(
                borderColor = ReferenceDangerRed.copy(alpha = 0.85f),
                borderWidth = 1.dp,
                modifier = Modifier.testTag(dialogTestTag)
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
                            tintBorder = badgeBorder
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = title,
                                tint = iconTint,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Text(
                            text = title.uppercase(),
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
                        text = message,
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
                        ReferenceDangerPillButton(
                            text = confirmText,
                            onClick = onConfirm,
                            modifier = Modifier
                                .weight(1f)
                                .testTag(confirmTestTag)
                        )
                    }
                }
            }
        }
    }
}

