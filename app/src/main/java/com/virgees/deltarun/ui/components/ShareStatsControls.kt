package com.virgees.deltarun.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.virgees.deltarun.R
import com.virgees.deltarun.share.HighlightAspectRatio
import com.virgees.deltarun.share.HighlightCardTheme
import com.virgees.deltarun.ui.theme.SoraFontFamily
import com.virgees.deltarun.ui.theme.LocalDeltaRunColors
import com.virgees.deltarun.ui.theme.ShareSwatchDrone
import com.virgees.deltarun.ui.theme.ShareSwatchEditorial
import com.virgees.deltarun.ui.theme.ShareSwatchSatellite
import com.virgees.deltarun.ui.theme.ShareSwatchSticker

@Composable
internal fun ShareStatsTopBar(
    onDismiss: () -> Unit
) {
    val colors = LocalDeltaRunColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f)
        ) {
            ReferenceAppIconBadge(size = 32.dp)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.share_stats_studio_title).uppercase(),
                    style = TextStyle(
                        fontFamily = com.virgees.deltarun.ui.theme.RobotoCondensedFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        letterSpacing = 0.8.sp,
                        color = if (colors.isDark) Color(0xFFF6ECE8) else colors.primaryText
                    )
                )
                Text(
                    text = stringResource(R.string.share_stats_studio_subtitle),
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = if (colors.isDark) ReferenceBodyMutedDark else colors.secondaryText
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        ReferenceCircularIconButton(
            icon = Icons.Filled.Close,
            contentDescription = stringResource(R.string.action_close),
            onClick = onDismiss,
            modifier = Modifier.testTag("share_stats_studio_close")
        )
    }
}

@Composable
internal fun ShareStatsCustomizationControls(
    state: ShareStatsStudioState,
    isShareUnlocked: Boolean
) {
    val colors = LocalDeltaRunColors.current

    // Theme Swatch Pills
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        val themeItems = listOf(
            Triple(HighlightCardTheme.SATELLITE_CRIMSON, stringResource(R.string.share_theme_satellite), ShareSwatchSatellite),
            Triple(HighlightCardTheme.DRONE_MONO, stringResource(R.string.share_theme_drone), ShareSwatchDrone),
            Triple(HighlightCardTheme.EDITORIAL_CREAM, stringResource(R.string.share_theme_editorial), ShareSwatchEditorial),
            Triple(HighlightCardTheme.TRANSPARENT_STICKER, stringResource(R.string.share_theme_sticker), ShareSwatchSticker)
        )
        themeItems.forEach { (theme, label, dotColor) ->
            val isSelected = state.selectedTheme == theme
            Surface(
                shape = CircleShape,
                color = if (isSelected) {
                    if (colors.isDark) ReferencePrimaryBtnTopDark else colors.accent
                } else {
                    if (colors.isDark) ReferenceBadgeBgDark else colors.cardBackground
                },
                border = BorderStroke(
                    1.dp,
                    if (isSelected) ReferencePrimaryBtnBorderDark else if (colors.isDark) ReferenceBadgeBorderDark else colors.divider
                ),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .clickable { state.selectedTheme = theme }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(dotColor)
                            .border(1.dp, Color.White.copy(alpha = 0.65f), CircleShape)
                    )
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = if (isSelected) {
                                if (colors.isDark) colors.background else Color.White
                            } else {
                                colors.primaryText
                            },
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }
        }
    }

    // Aspect Ratio Selector
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val ratios = listOf(
            HighlightAspectRatio.STORY_9_16 to stringResource(R.string.share_ratio_story),
            HighlightAspectRatio.FEED_4_5 to stringResource(R.string.share_ratio_feed),
            HighlightAspectRatio.SQUARE_1_1 to stringResource(R.string.share_ratio_square)
        )
        ratios.forEach { (ratio, label) ->
            val isSelected = state.selectedRatio == ratio
            Surface(
                shape = CircleShape,
                color = if (isSelected) {
                    if (colors.isDark) ReferencePrimaryBtnTopDark else colors.accent.copy(alpha = 0.16f)
                } else {
                    if (colors.isDark) ReferenceInsetFillDark else colors.cardBackground
                },
                border = BorderStroke(
                    1.dp,
                    if (isSelected) ReferencePrimaryBtnBorderDark else if (colors.isDark) ReferenceInsetBorderDark else colors.divider
                ),
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .clickable { state.selectedRatio = ratio }
            ) {
                Box(
                    modifier = Modifier.padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = if (isSelected) colors.accent else colors.secondaryText,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }

    // Headline Editor + Preset Chips
    OutlinedTextField(
        value = state.headlineInput,
        onValueChange = { if (it.length <= 36) state.headlineInput = it },
        label = { Text(stringResource(R.string.share_headline_label)) },
        placeholder = { Text(stringResource(R.string.share_headline_placeholder)) },
        singleLine = true,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = colors.accent,
            unfocusedBorderColor = colors.divider,
            focusedLabelColor = colors.accent,
            unfocusedLabelColor = colors.secondaryText,
            focusedTextColor = colors.primaryText,
            unfocusedTextColor = colors.primaryText
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("share_stats_headline_input")
    )

    val context = LocalContext.current
    val presetWeeklyGrit = stringResource(R.string.share_stats_preset_weekly_grit)
    val presetStreakMode = stringResource(R.string.share_stats_preset_streak_mode)
    val presetAthleteForm = stringResource(R.string.share_stats_preset_athlete_form)
    val presetMileagePush = stringResource(R.string.share_stats_preset_mileage_push)
    val presets = remember(
        context,
        state.data.timeframe,
        presetWeeklyGrit,
        presetStreakMode,
        presetAthleteForm,
        presetMileagePush
    ) {
        listOf(
            state.data.defaultHeadline(context),
            presetWeeklyGrit,
            presetStreakMode,
            presetAthleteForm,
            presetMileagePush
        ).distinct()
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        presets.forEach { preset ->
            val isActivePreset = state.headlineInput.equals(preset, ignoreCase = true)
            Surface(
                shape = CircleShape,
                color = if (isActivePreset) {
                    if (colors.isDark) ReferencePrimaryBtnTopDark.copy(alpha = 0.5f) else colors.accent.copy(alpha = 0.16f)
                } else {
                    if (colors.isDark) ReferenceInsetFillDark else colors.secondaryBackground
                },
                border = BorderStroke(
                    1.dp,
                    if (isActivePreset) ReferencePrimaryBtnBorderDark else if (colors.isDark) ReferenceInsetBorderDark else colors.divider
                ),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .clickable { state.headlineInput = preset }
            ) {
                Text(
                    text = preset,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = if (isActivePreset) colors.accent else colors.secondaryText,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp
                    ),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        val toggles = listOf(
            Triple(state.showVisualStage, stringResource(R.string.share_toggle_rings)) {
                state.showVisualStage = !state.showVisualStage
            },
            Triple(state.showSecondaryMetrics, stringResource(R.string.share_toggle_metrics)) {
                state.showSecondaryMetrics = !state.showSecondaryMetrics
            },
            Triple(state.showPromoFooter, stringResource(R.string.share_toggle_brand)) {
                state.showPromoFooter = !state.showPromoFooter
            }
        )
        toggles.forEach { (active, label, onToggle) ->
            Surface(
                shape = RoundedCornerShape(50),
                color = if (active) colors.accent.copy(alpha = 0.16f) else colors.cardBackground,
                border = BorderStroke(1.dp, if (active) colors.accent else colors.divider),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onToggle)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    if (active) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = if (active) colors.primaryText else colors.secondaryText,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(50),
            color = colors.cardBackground,
            border = BorderStroke(1.dp, colors.divider),
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(50))
                .clickable { state.copyCaption() }
                .testTag("share_stats_copy_caption_button")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = if (isShareUnlocked) Icons.Filled.ContentCopy else Icons.Filled.Lock,
                    contentDescription = null,
                    tint = if (isShareUnlocked) colors.secondaryAccent else colors.accent,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = stringResource(R.string.share_btn_copy_caption),
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = colors.primaryText,
                        fontWeight = FontWeight.SemiBold
                    )
                )
            }
        }
    }
}
