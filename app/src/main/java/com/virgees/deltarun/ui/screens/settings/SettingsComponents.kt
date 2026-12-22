package com.virgees.deltarun.ui.screens.settings

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.virgees.deltarun.ui.components.ReferenceBodyMutedDark
import com.virgees.deltarun.ui.components.ReferenceCreamFill
import com.virgees.deltarun.ui.components.ReferenceInsetBorderDark
import com.virgees.deltarun.ui.components.ReferenceInsetFillDark
import com.virgees.deltarun.ui.components.ReferenceModalCard
import com.virgees.deltarun.ui.components.ReferencePrimaryBtnBorderDark
import com.virgees.deltarun.ui.components.ReferencePrimaryBtnTopDark
import com.virgees.deltarun.ui.theme.LocalDeltaRunColors
import com.virgees.deltarun.ui.theme.RobotoCondensedFontFamily
import com.virgees.deltarun.util.DeltaRunLog

/**
 * Matches 22_settings.png: section title sits inside the top of the rounded card
 * with optional trailing metadata or status pill.
 */
@Composable
internal fun SettingsSection(
    title: String,
    borderColor: Color? = null,
    trailingContent: (@Composable RowScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = LocalDeltaRunColors.current
    ReferenceModalCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        borderColor = borderColor
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 15.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (title.isNotEmpty() || trailingContent != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = title.uppercase(),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = RobotoCondensedFontFamily,
                            color = if (colors.isDark) ReferenceBodyMutedDark else colors.secondaryText,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.5.sp,
                            letterSpacing = 0.9.sp
                        ),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = if (trailingContent != null) 10.dp else 0.dp)
                    )
                    if (trailingContent != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            content = trailingContent
                        )
                    }
                }
            }
            content()
        }
    }
}

@Composable
internal fun SettingsToggleRow(
    title: String,
    subtitle: String = "",
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
    showSubtitle: Boolean = false
) {
    val colors = LocalDeltaRunColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 1.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title.uppercase(),
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = RobotoCondensedFontFamily,
                    color = if (colors.isDark) Color(0xFFF6ECE8) else colors.primaryText,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.5.sp,
                    letterSpacing = 0.6.sp
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (showSubtitle && subtitle.isNotBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = if (colors.isDark) ReferenceBodyMutedDark else colors.secondaryText
                    )
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = if (colors.isDark) ReferenceCreamFill else colors.onAccent,
                checkedTrackColor = if (colors.isDark) ReferencePrimaryBtnTopDark else colors.accent,
                checkedBorderColor = if (colors.isDark) ReferencePrimaryBtnBorderDark else colors.accent,
                uncheckedThumbColor = if (colors.isDark) ReferenceBodyMutedDark else colors.secondaryText,
                uncheckedTrackColor = if (colors.isDark) ReferenceInsetFillDark else colors.surfaceSubtle,
                uncheckedBorderColor = if (colors.isDark) ReferenceInsetBorderDark else colors.hairline
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
internal fun <T> SegmentedSelector(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    tagPrefix: String
) {
    val colors = LocalDeltaRunColors.current
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val isCompactRow = maxWidth < 310.dp
        val labelSp = when {
            isCompactRow && options.size >= 4 -> 11.sp
            isCompactRow -> 11.5.sp
            options.size >= 4 -> 11.5.sp
            else -> 12.5.sp
        }
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = CircleShape,
            color = if (colors.isDark) ReferenceInsetFillDark else colors.surfaceSubtle,
            border = BorderStroke(1.dp, if (colors.isDark) ReferenceInsetBorderDark else colors.hairline)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                options.forEach { (value, label) ->
                    val isSelected = value == selected
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .clickable { onSelect(value) }
                            .testTag("${tagPrefix}_${label.lowercase()}"),
                        shape = CircleShape,
                        color = when {
                            isSelected && colors.isDark -> ReferencePrimaryBtnTopDark
                            isSelected -> colors.accent
                            else -> Color.Transparent
                        },
                        border = if (isSelected && colors.isDark) {
                            BorderStroke(0.75.dp, ReferencePrimaryBtnBorderDark.copy(alpha = 0.7f))
                        } else {
                            null
                        }
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label.uppercase(),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFamily = RobotoCondensedFontFamily,
                                    color = when {
                                        isSelected -> Color.White
                                        colors.isDark -> ReferenceBodyMutedDark
                                        else -> colors.secondaryText
                                    },
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.6.sp,
                                    fontSize = labelSp
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

internal const val INSTAGRAM_PROFILE_URL = com.virgees.deltarun.ui.legal.LegalConfig.INSTAGRAM_URL

internal fun openExternalLink(
    context: Context,
    url: String,
    fallbackError: String
) {
    try {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        com.virgees.deltarun.ads.suppressNextAppOpenFromContext(context)
        context.startActivity(intent)
    } catch (e: ActivityNotFoundException) {
        DeltaRunLog.w("SettingsLinks", "No browser/activity available for $url", e)
        Toast.makeText(context, fallbackError, Toast.LENGTH_SHORT).show()
    }
}

internal fun openInstagramProfile(
    context: Context,
    fallbackError: String
) {
    openExternalLink(
        context = context,
        url = com.virgees.deltarun.ui.legal.LegalConfig.INSTAGRAM_URL,
        fallbackError = fallbackError
    )
}

internal fun openWebsite(
    context: Context,
    fallbackError: String
) {
    openExternalLink(
        context = context,
        url = com.virgees.deltarun.ui.legal.LegalConfig.OFFICIAL_WEBSITE_URL,
        fallbackError = fallbackError
    )
}

internal fun openXProfile(
    context: Context,
    fallbackError: String
) {
    openExternalLink(
        context = context,
        url = com.virgees.deltarun.ui.legal.LegalConfig.X_URL,
        fallbackError = fallbackError
    )
}

internal fun openSupportEmail(
    context: Context,
    fallbackError: String
) {
    try {
        val intent = Intent(
            Intent.ACTION_SENDTO,
            Uri.fromParts("mailto", com.virgees.deltarun.ui.legal.LegalConfig.LEGAL_CONTACT_EMAIL, null)
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        com.virgees.deltarun.ads.suppressNextAppOpenFromContext(context)
        context.startActivity(intent)
    } catch (e: ActivityNotFoundException) {
        DeltaRunLog.w("SettingsLinks", "No email app available for support email", e)
        Toast.makeText(context, fallbackError, Toast.LENGTH_SHORT).show()
    }
}
