package com.virgees.deltarun.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.virgees.deltarun.R
import com.virgees.deltarun.share.HighlightAspectRatio
import com.virgees.deltarun.share.HighlightShareData
import com.virgees.deltarun.ui.theme.LocalDeltaRunColors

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
    val colors = LocalDeltaRunColors.current
    val drawerBg = if (colors.isDark) ReferenceModalFillDark else colors.cardBackground
    val inactiveFill = if (colors.isDark) ReferenceInsetFillDark else colors.surfaceSubtle
    val inactiveBorder = if (colors.isDark) ReferenceInsetBorderDark else colors.hairline
    val activeFill = if (colors.isDark) ReferencePrimaryBtnTopDark else colors.accent
    val activeBorder = if (colors.isDark) ReferencePrimaryBtnBorderDark else colors.accent
    val activeInk = Color(0xFFFFFFFF)
    val inactiveInk = if (colors.isDark) ReferenceBodyMutedDark else colors.secondaryText

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(drawerBg)
            .padding(horizontal = 16.dp, vertical = 12.dp),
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
                    shape = CircleShape,
                    color = if (active) activeFill else inactiveFill,
                    border = BorderStroke(1.dp, if (active) activeBorder else inactiveBorder),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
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
                                color = if (active) activeInk else inactiveInk,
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
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = inactiveFill,
                    unfocusedContainerColor = inactiveFill,
                    focusedBorderColor = if (colors.isDark) ReferencePrimaryBtnBorderDark else colors.accent,
                    unfocusedBorderColor = inactiveBorder,
                    focusedLabelColor = if (colors.isDark) ReferenceRoseAccent else colors.accent,
                    unfocusedLabelColor = inactiveInk,
                    focusedTextColor = colors.primaryText,
                    unfocusedTextColor = colors.primaryText
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("share_headline_input")
            )

            Surface(
                shape = CircleShape,
                color = if (showPromoFooter) activeFill else inactiveFill,
                border = BorderStroke(1.dp, if (showPromoFooter) activeBorder else inactiveBorder),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .clickable(onClick = onTogglePromoFooter)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (showPromoFooter) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = null,
                            tint = activeInk,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Text(
                        text = stringResource(R.string.share_toggle_brand),
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = if (showPromoFooter) activeInk else colors.primaryText,
                            fontWeight = FontWeight.Bold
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
                    shape = CircleShape,
                    color = if (isActive) activeFill else inactiveFill,
                    border = BorderStroke(1.dp, if (isActive) activeBorder else inactiveBorder),
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable { onHeadlineChange(preset) }
                ) {
                    Text(
                        text = preset,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = if (isActive) activeInk else inactiveInk,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.sp
                        ),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }
            }
        }
    }
}
