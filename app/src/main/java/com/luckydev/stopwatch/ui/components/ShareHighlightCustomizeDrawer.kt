package com.luckydev.stopwatch.ui.components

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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.luckydev.stopwatch.R
import com.luckydev.stopwatch.share.HighlightAspectRatio
import com.luckydev.stopwatch.share.HighlightShareData
import com.luckydev.stopwatch.ui.theme.LocalAthletimerColors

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
    val colors = LocalAthletimerColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.secondaryBackground)
            .padding(horizontal = 16.dp, vertical = 10.dp),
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
                    shape = RoundedCornerShape(10.dp),
                    color = if (active) colors.brandAccent.copy(alpha = 0.16f) else colors.cardBackground,
                    border = BorderStroke(1.dp, if (active) colors.brandAccent else colors.divider),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(10.dp))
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
                                color = if (active) colors.brandAccent else colors.secondaryText,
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
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.brandAccent,
                    unfocusedBorderColor = colors.divider,
                    focusedLabelColor = colors.brandAccent,
                    unfocusedLabelColor = colors.secondaryText,
                    focusedTextColor = colors.primaryText,
                    unfocusedTextColor = colors.primaryText
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("share_headline_input")
            )

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (showPromoFooter) colors.brandAccent.copy(alpha = 0.16f) else colors.cardBackground,
                border = BorderStroke(1.dp, if (showPromoFooter) colors.brandAccent else colors.divider),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onTogglePromoFooter)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (showPromoFooter) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = null,
                            tint = colors.brandAccent,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Text(
                        text = stringResource(R.string.share_toggle_brand),
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = colors.primaryText,
                            fontWeight = FontWeight.SemiBold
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
                    shape = RoundedCornerShape(8.dp),
                    color = if (isActive) colors.brandAccent.copy(alpha = 0.16f) else colors.cardBackground,
                    border = BorderStroke(1.dp, if (isActive) colors.brandAccent else colors.divider),
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onHeadlineChange(preset) }
                ) {
                    Text(
                        text = preset,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = if (isActive) colors.brandAccent else colors.secondaryText,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.sp
                        ),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}
