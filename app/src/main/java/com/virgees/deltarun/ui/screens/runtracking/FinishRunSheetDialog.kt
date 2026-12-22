package com.virgees.deltarun.ui.screens.runtracking

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.virgees.deltarun.R
import com.virgees.deltarun.domain.model.AppSettings
import com.virgees.deltarun.domain.model.GpsRunTelemetry
import com.virgees.deltarun.domain.model.RunActivityType
import com.virgees.deltarun.domain.model.RunSessionTags
import com.virgees.deltarun.domain.model.SessionLogMetadata
import com.virgees.deltarun.domain.model.SprintDistance
import com.virgees.deltarun.domain.model.TrailMapStylePreset
import com.virgees.deltarun.map.OfflineMapUiState
import com.virgees.deltarun.ui.StopwatchUiState
import com.virgees.deltarun.ui.components.ReferenceAmberInk
import com.virgees.deltarun.ui.components.ReferenceAmberSolid
import com.virgees.deltarun.ui.components.ReferenceBodyMutedDark
import com.virgees.deltarun.ui.components.ReferenceCircularIconButton
import com.virgees.deltarun.ui.components.ReferenceCreamPillButton
import com.virgees.deltarun.ui.components.ReferenceDangerRed
import com.virgees.deltarun.ui.components.ReferenceInsetBorderDark
import com.virgees.deltarun.ui.components.ReferenceInsetFillDark
import com.virgees.deltarun.ui.components.ReferenceModalBorderDark
import com.virgees.deltarun.ui.components.ReferenceModalFillDark
import com.virgees.deltarun.ui.components.ReferenceRoseAccent
import com.virgees.deltarun.ui.components.ReferenceSecondaryPillButton
import com.virgees.deltarun.ui.components.RunMapView
import com.virgees.deltarun.ui.theme.LocalDeltaRunColors
import com.virgees.deltarun.ui.theme.RobotoCondensedFontFamily
import com.virgees.deltarun.ui.theme.SoraFontFamily
import com.virgees.deltarun.util.TimeFormatter
import java.util.Calendar
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun FinishRunSheetDialog(
    modeLabel: String,
    uiState: StopwatchUiState,
    gpsTelemetry: GpsRunTelemetry,
    settings: AppSettings,
    offlineMapState: OfflineMapUiState = OfflineMapUiState(),
    onSave: (SessionLogMetadata) -> Unit,
    onResume: () -> Unit,
    onDiscard: () -> Unit
) {
    val colors = LocalDeltaRunColors.current
    val sheetBg = if (colors.isDark) ReferenceModalFillDark else colors.cardBackground
    val sheetBorder = if (colors.isDark) ReferenceModalBorderDark else colors.hairline
    val titleColor = if (colors.isDark) Color(0xFFF6ECE8) else colors.primaryText
    val mutedColor = if (colors.isDark) ReferenceBodyMutedDark else colors.secondaryText
    val insetBg = if (colors.isDark) ReferenceInsetFillDark else colors.surfaceSubtle
    val insetBorder = if (colors.isDark) ReferenceInsetBorderDark else colors.hairline
    val accentBorder = if (colors.isDark) ReferenceRoseAccent else colors.accent

    val defaultActivity = remember(uiState.selectedDistance) {
        RunActivityType.defaultForDistance(uiState.selectedDistance)
    }
    val defaultTitle = remember(uiState.selectedDistance, modeLabel) {
        suggestDefaultSessionTitle(uiState.selectedDistance, modeLabel)
    }
    val initialMapPreset = remember(settings.mapVisualStyle, settings.mapType) {
        TrailMapStylePreset.fromCurrentSettings(settings.mapVisualStyle, settings.mapType)
    }

    var titleText by remember { mutableStateOf(defaultTitle) }
    var descriptionText by remember { mutableStateOf("") }
    var selectedActivity by remember { mutableStateOf(defaultActivity) }
    val selectedTags = remember { mutableStateListOf<String>() }
    var selectedMapPreset by remember { mutableStateOf(initialMapPreset) }

    val formattedTime = TimeFormatter.formatStopwatch(
        uiState.elapsedMs,
        showCentiseconds = settings.showCentiseconds && !uiState.selectedDistance.isGpsTracked
    )
    val distanceKmText = String.format(Locale.US, "%.2f KM", gpsTelemetry.exactDistanceCm / 100_000.0)
    val avgPaceText = if (gpsTelemetry.avgPaceSecPerKm > 0) {
        "${TimeFormatter.formatPace(gpsTelemetry.avgPaceSecPerKm)} /KM"
    } else {
        "—"
    }
    val elevText = if (gpsTelemetry.elevationGainMeters > 0) "+${gpsTelemetry.elevationGainMeters} M" else "—"
    val kcalText = if (gpsTelemetry.caloriesKcal > 0) "${gpsTelemetry.caloriesKcal}" else "—"
    val hasTrail = gpsTelemetry.routePoints.size >= 2

    Dialog(
        onDismissRequest = onResume,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.72f))
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .imePadding()
                .padding(horizontal = 12.dp, vertical = 14.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = sheetBg,
                border = BorderStroke(1.dp, sheetBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .heightIn(max = 840.dp)
                    .testTag("finish_run_sheet_dialog")
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Fixed Header
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 20.dp, end = 12.dp, top = 16.dp, bottom = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Surface(
                                color = ReferenceAmberSolid,
                                shape = CircleShape
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Flag,
                                        contentDescription = null,
                                        tint = ReferenceAmberInk,
                                        modifier = Modifier.size(11.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.finish_run_badge),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = RobotoCondensedFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 0.8.sp,
                                            fontSize = 10.sp,
                                            color = ReferenceAmberInk
                                        )
                                    )
                                }
                            }
                            Text(
                                text = stringResource(R.string.finish_run_title),
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontFamily = RobotoCondensedFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.6.sp,
                                    color = titleColor
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = stringResource(R.string.finish_run_subtitle),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = SoraFontFamily,
                                    color = mutedColor,
                                    fontSize = 11.5.sp
                                ),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        ReferenceCircularIconButton(
                            icon = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.finish_run_resume_cta),
                            onClick = onResume,
                            visualSize = 38.dp,
                            modifier = Modifier.testTag("finish_run_close_button")
                        )
                    }

                    HorizontalDivider(color = insetBorder, thickness = 0.75.dp)

                    // Scrollable Body
                    Column(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Live Trail Map Preview Card
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(168.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(insetBg)
                                .border(1.dp, insetBorder, RoundedCornerShape(18.dp))
                                .testTag("finish_run_map_preview")
                        ) {
                            if (hasTrail) {
                                RunMapView(
                                    points = gpsTelemetry.routePoints,
                                    currentLat = gpsTelemetry.currentLatitude,
                                    currentLon = gpsTelemetry.currentLongitude,
                                    currentBearingDeg = gpsTelemetry.currentBearingDeg,
                                    isActive = false,
                                    animationsEnabled = false,
                                    mapState = offlineMapState,
                                    interactiveGestures = false,
                                    showBuiltInHud = false,
                                    visualStyleOverride = selectedMapPreset.visualStyle,
                                    mapType = selectedMapPreset.mapType,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Surface(
                                    color = sheetBg.copy(alpha = 0.9f),
                                    shape = CircleShape,
                                    border = BorderStroke(0.75.dp, insetBorder),
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(10.dp)
                                ) {
                                    Text(
                                        text = "$distanceKmText · ${selectedMapPreset.label.uppercase()}",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = RobotoCondensedFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 0.7.sp,
                                            fontSize = 10.sp,
                                            color = titleColor
                                        ),
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            } else {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 20.dp),
                                    verticalArrangement = Arrangement.Center,
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Route,
                                        contentDescription = null,
                                        tint = mutedColor.copy(alpha = 0.55f),
                                        modifier = Modifier.size(30.dp)
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = stringResource(R.string.finish_run_no_route_hint),
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontFamily = SoraFontFamily,
                                            color = mutedColor.copy(alpha = 0.8f),
                                            fontSize = 11.5.sp
                                        ),
                                        maxLines = 2
                                    )
                                }
                            }
                        }

                        // Trail Map Style Selector
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Map,
                                    contentDescription = null,
                                    tint = mutedColor,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = stringResource(R.string.finish_run_trail_style_label),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = RobotoCondensedFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.8.sp,
                                        fontSize = 11.sp,
                                        color = mutedColor
                                    )
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                TrailMapStylePreset.entries.forEach { preset ->
                                    FinishSelectableChip(
                                        label = preset.label,
                                        selected = selectedMapPreset == preset,
                                        accentColor = accentBorder,
                                        onClick = { selectedMapPreset = preset },
                                        testTag = "finish_map_style_${preset.id}"
                                    )
                                }
                            }
                        }

                        // Compact Run Summary Strip
                        Surface(
                            color = insetBg,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(0.75.dp, insetBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                SummaryMetricCell(label = "TIME", value = formattedTime, modifier = Modifier.weight(1.2f))
                                if (uiState.selectedDistance.isGpsTracked || gpsTelemetry.exactDistanceCm > 0L) {
                                    SummaryMetricCell(label = "DIST", value = String.format(Locale.US, "%.2f", gpsTelemetry.exactDistanceCm / 100_000.0), modifier = Modifier.weight(0.95f))
                                    SummaryMetricCell(label = "PACE", value = avgPaceText.removeSuffix(" /KM"), modifier = Modifier.weight(0.95f))
                                    SummaryMetricCell(label = "ELEV", value = elevText.removeSuffix(" M"), modifier = Modifier.weight(0.85f))
                                    SummaryMetricCell(label = "KCAL", value = kcalText, modifier = Modifier.weight(0.85f))
                                } else {
                                    SummaryMetricCell(label = "MODE", value = modeLabel.uppercase(), modifier = Modifier.weight(1.2f))
                                }
                            }
                        }

                        // Title Field
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = stringResource(R.string.finish_run_field_title),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = RobotoCondensedFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.8.sp,
                                    fontSize = 11.sp,
                                    color = mutedColor
                                )
                            )
                            OutlinedTextField(
                                value = titleText,
                                onValueChange = { if (it.length <= 64) titleText = it },
                                singleLine = true,
                                placeholder = {
                                    Text(
                                        text = stringResource(R.string.finish_run_field_title_hint),
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontFamily = SoraFontFamily,
                                            color = mutedColor.copy(alpha = 0.55f)
                                        )
                                    )
                                },
                                textStyle = MaterialTheme.typography.bodyMedium.copy(
                                    fontFamily = SoraFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    color = titleColor
                                ),
                                shape = RoundedCornerShape(14.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = insetBg,
                                    unfocusedContainerColor = insetBg,
                                    focusedBorderColor = accentBorder,
                                    unfocusedBorderColor = insetBorder,
                                    focusedTextColor = titleColor,
                                    unfocusedTextColor = titleColor
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("finish_run_title_input")
                            )
                        }

                        // Description Field
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = stringResource(R.string.finish_run_field_description),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = RobotoCondensedFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.8.sp,
                                    fontSize = 11.sp,
                                    color = mutedColor
                                )
                            )
                            OutlinedTextField(
                                value = descriptionText,
                                onValueChange = { if (it.length <= 400) descriptionText = it },
                                minLines = 2,
                                maxLines = 4,
                                placeholder = {
                                    Text(
                                        text = stringResource(R.string.finish_run_field_description_hint),
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontFamily = SoraFontFamily,
                                            color = mutedColor.copy(alpha = 0.55f)
                                        )
                                    )
                                },
                                textStyle = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = SoraFontFamily,
                                    color = titleColor
                                ),
                                shape = RoundedCornerShape(14.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = insetBg,
                                    unfocusedContainerColor = insetBg,
                                    focusedBorderColor = accentBorder,
                                    unfocusedBorderColor = insetBorder,
                                    focusedTextColor = titleColor,
                                    unfocusedTextColor = titleColor
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("finish_run_description_input")
                            )
                        }

                        // Activity Type Horizontal Selector
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = stringResource(R.string.finish_run_activity_type_label),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = RobotoCondensedFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.8.sp,
                                    fontSize = 11.sp,
                                    color = mutedColor
                                )
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                RunActivityType.entries.forEach { activity ->
                                    FinishSelectableChip(
                                        label = activity.label,
                                        selected = selectedActivity == activity,
                                        accentColor = accentBorder,
                                        onClick = { selectedActivity = activity },
                                        testTag = "finish_activity_${activity.id}"
                                    )
                                }
                            }
                        }

                        // Tags Multi-Select FlowRow
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = stringResource(R.string.finish_run_tags_label),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = RobotoCondensedFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.8.sp,
                                    fontSize = 11.sp,
                                    color = mutedColor
                                )
                            )
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                RunSessionTags.presets.forEach { tag ->
                                    val isSelected = selectedTags.contains(tag)
                                    FinishSelectableChip(
                                        label = tag,
                                        selected = isSelected,
                                        accentColor = ReferenceAmberSolid,
                                        showCheckWhenSelected = true,
                                        onClick = {
                                            if (isSelected) selectedTags.remove(tag)
                                            else selectedTags.add(tag)
                                        },
                                        testTag = "finish_tag_${tag.lowercase(Locale.US).replace(" ", "_")}"
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = insetBorder, thickness = 0.75.dp)

                    // Fixed Footer Actions
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ReferenceCreamPillButton(
                            text = stringResource(R.string.finish_run_save_cta),
                            leadingIcon = Icons.Filled.Check,
                            onClick = {
                                onSave(
                                    SessionLogMetadata(
                                        title = titleText.trim(),
                                        description = descriptionText.trim(),
                                        activityType = selectedActivity,
                                        tags = selectedTags.toList(),
                                        mapStylePreset = selectedMapPreset
                                    )
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("finish_run_save_button")
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ReferenceSecondaryPillButton(
                                text = stringResource(R.string.finish_run_resume_cta),
                                leadingIcon = Icons.Filled.PlayArrow,
                                onClick = onResume,
                                modifier = Modifier
                                    .weight(1.2f)
                                    .height(48.dp)
                                    .testTag("finish_run_resume_button")
                            )

                            TextButton(
                                onClick = onDiscard,
                                modifier = Modifier
                                    .weight(0.8f)
                                    .heightIn(min = 48.dp)
                                    .testTag("finish_run_discard_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = null,
                                    tint = ReferenceDangerRed,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = stringResource(R.string.finish_run_discard_cta),
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontFamily = RobotoCondensedFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.7.sp,
                                        fontSize = 12.5.sp,
                                        color = ReferenceDangerRed
                                    ),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryMetricCell(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val colors = LocalDeltaRunColors.current
    val titleColor = if (colors.isDark) Color(0xFFF6ECE8) else colors.primaryText
    val mutedColor = if (colors.isDark) ReferenceBodyMutedDark else colors.secondaryText

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = RobotoCondensedFontFamily,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.6.sp,
                fontSize = 9.5.sp,
                color = mutedColor
            ),
            maxLines = 1
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(
                fontFamily = SoraFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                fontFeatureSettings = "tnum",
                color = titleColor
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun FinishSelectableChip(
    label: String,
    selected: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    testTag: String,
    showCheckWhenSelected: Boolean = false
) {
    val colors = LocalDeltaRunColors.current
    val bg = when {
        selected -> accentColor.copy(alpha = if (colors.isDark) 0.24f else 0.16f)
        colors.isDark -> ReferenceInsetFillDark
        else -> colors.surfaceSubtle
    }
    val border = when {
        selected -> BorderStroke(1.25.dp, accentColor)
        colors.isDark -> BorderStroke(0.75.dp, ReferenceInsetBorderDark)
        else -> BorderStroke(0.75.dp, colors.hairline)
    }
    val ink = when {
        selected -> if (colors.isDark) Color(0xFFF6ECE8) else colors.primaryText
        colors.isDark -> ReferenceBodyMutedDark
        else -> colors.secondaryText
    }

    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = bg,
            border = border,
            shape = CircleShape
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)
            ) {
                if (selected && showCheckWhenSelected) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(13.dp)
                    )
                }
                Text(
                    text = label.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = RobotoCondensedFontFamily,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp,
                        fontSize = 11.sp,
                        color = ink
                    ),
                    maxLines = 1
                )
            }
        }
    }
}

private fun suggestDefaultSessionTitle(distance: SprintDistance, modeLabel: String): String {
    if (distance == SprintDistance.D100M || distance == SprintDistance.D200M || distance == SprintDistance.D400M) {
        return "${distance.code.uppercase()} Sprint"
    }
    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    val timeOfDay = when (hour) {
        in 4..11 -> "Morning"
        in 12..16 -> "Afternoon"
        in 17..20 -> "Evening"
        else -> "Night"
    }
    return when (distance) {
        SprintDistance.LONG_RUN -> "$timeOfDay Run"
        SprintDistance.CUSTOM -> "$timeOfDay ${modeLabel.ifBlank { "Run" }}"
        else -> "$timeOfDay Session"
    }
}
