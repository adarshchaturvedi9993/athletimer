package com.virgees.deltarun.ui.screens.history

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Contrast
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.virgees.deltarun.domain.model.AppSettings
import com.virgees.deltarun.domain.model.SessionLogMetadata
import com.virgees.deltarun.domain.model.SprintDistance
import com.virgees.deltarun.domain.model.StopwatchSession
import com.virgees.deltarun.map.OfflineMapUiState
import com.virgees.deltarun.share.HighlightShareData
import com.virgees.deltarun.ui.components.ReferenceAmber
import com.virgees.deltarun.ui.components.ReferenceAmberInk
import com.virgees.deltarun.ui.components.ReferenceAmberSolid
import com.virgees.deltarun.ui.components.ReferenceBodyMutedDark
import com.virgees.deltarun.ui.components.ReferenceCircularIconButton
import com.virgees.deltarun.ui.components.ReferenceCreamPillButton
import com.virgees.deltarun.ui.components.ReferenceDangerConfirmDialog
import com.virgees.deltarun.ui.components.ReferenceDangerPillButton
import com.virgees.deltarun.ui.components.ReferenceEmeraldBright
import com.virgees.deltarun.ui.components.ReferenceEmeraldInk
import com.virgees.deltarun.ui.components.ReferenceEmeraldPillButton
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
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun HistorySessionDetailSheet(
    session: StopwatchSession,
    isPersonalBest: Boolean,
    settings: AppSettings,
    offlineMapState: OfflineMapUiState,
    isSyncedToHealthConnect: Boolean = false,
    onToggleTheme: (() -> Unit)? = null,
    onSyncHealthConnect: (StopwatchSession) -> Unit = {},
    onDownloadMap: () -> Unit,
    onUpdateNotes: (Long, String?) -> Unit,
    onRequestShare: (HighlightShareData) -> Unit,
    onRequestReplay: (StopwatchSession) -> Unit = {},
    onRequestExportGpx: (StopwatchSession) -> Unit = {},
    onRequestDelete: (StopwatchSession) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalDeltaRunColors.current
    val context = LocalContext.current
    val notesSavedMsg = stringResource(R.string.notes_saved_msg)
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val meta = remember(session.notes) { SessionLogMetadata.parse(session.notes) }
    val initialEditableNotes = remember(session.id, session.notes) {
        listOf(meta.title, meta.description)
            .filter { it.isNotBlank() }
            .joinToString("\n")
    }
    var noteText by remember(session.id) { mutableStateOf(initialEditableNotes) }

    val sheetBg = if (colors.isDark) ReferenceModalFillDark else colors.cardBackground
    val titleColor = if (colors.isDark) Color(0xFFF6ECE8) else colors.primaryText
    val mutedColor = if (colors.isDark) ReferenceBodyMutedDark else colors.secondaryText
    val insetBg = if (colors.isDark) ReferenceInsetFillDark else colors.surfaceSubtle
    val insetBorder = if (colors.isDark) ReferenceInsetBorderDark else colors.hairline

    val modeLabel = when {
        session.distance == SprintDistance.CUSTOM && session.targetMeters > 0 ->
            stringResource(R.string.distance_target_upper_format, session.targetMeters)
        session.distance == SprintDistance.CUSTOM && session.targetTimeSeconds > 0 ->
            stringResource(
                R.string.distance_custom_time_title,
                TimeFormatter.formatDurationCompact(session.targetTimeSeconds * 1000L)
            )
        else -> session.distance.title
    }.uppercase()

    val headlineTitle = meta.title.takeIf { it.isNotBlank() }?.uppercase() ?: modeLabel

    val buildEncodedNotes: () -> String? = {
        val cleaned = noteText.trim()
        val editedTitle = cleaned.lineSequence().firstOrNull()?.trim().orEmpty()
        val editedDesc = cleaned.lineSequence().drop(1).joinToString("\n").trim()
        meta.copy(title = editedTitle, description = editedDesc).encodeToNotes()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = sheetBg,
        contentColor = titleColor,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 6.dp)
                    .size(width = 44.dp, height = 4.dp)
                    .clip(CircleShape)
                    .background(if (colors.isDark) ReferenceModalBorderDark else colors.divider)
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header row: eyebrow + title | theme toggle + close button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = stringResource(R.string.history_detail_eyebrow_format, modeLabel, session.id),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = RobotoCondensedFontFamily,
                            color = if (colors.isDark) ReferenceRoseAccent else colors.accent,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.9.sp,
                            fontSize = 11.sp
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = headlineTitle,
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontFamily = RobotoCondensedFontFamily,
                            color = titleColor,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.6.sp
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (onToggleTheme != null) {
                        ReferenceCircularIconButton(
                            icon = Icons.Outlined.Contrast,
                            contentDescription = stringResource(R.string.cooldown_toggle_theme_desc),
                            onClick = onToggleTheme,
                            visualSize = 38.dp
                        )
                    }
                    ReferenceCircularIconButton(
                        icon = Icons.Filled.Close,
                        contentDescription = stringResource(R.string.action_close),
                        onClick = onDismiss,
                        visualSize = 38.dp
                    )
                }
            }

            // Optional Activity Type & Tags chips row
            if (meta.activityType != null || meta.tags.isNotEmpty() || meta.mapStylePreset != null) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    meta.activityType?.let { activity ->
                        Surface(
                            color = if (colors.isDark) ReferenceRoseAccent.copy(alpha = 0.2f) else colors.accent.copy(alpha = 0.14f),
                            border = BorderStroke(0.85.dp, if (colors.isDark) ReferenceRoseAccent else colors.accent),
                            shape = CircleShape
                        ) {
                            Text(
                                text = activity.label.uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = RobotoCondensedFontFamily,
                                    color = if (colors.isDark) Color(0xFFF6ECE8) else colors.primaryText,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.6.sp,
                                    fontSize = 10.sp
                                ),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                    meta.tags.forEach { tag ->
                        Surface(
                            color = insetBg,
                            border = BorderStroke(0.75.dp, insetBorder),
                            shape = CircleShape
                        ) {
                            Text(
                                text = tag.uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = RobotoCondensedFontFamily,
                                    color = if (colors.isDark) ReferenceAmber else colors.accent,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.5.sp,
                                    fontSize = 10.sp
                                ),
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }
                    meta.mapStylePreset?.let { preset ->
                        Surface(
                            color = insetBg,
                            border = BorderStroke(0.75.dp, insetBorder),
                            shape = CircleShape
                        ) {
                            Text(
                                text = "${preset.label.uppercase()} MAP",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = RobotoCondensedFontFamily,
                                    color = mutedColor,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.5.sp,
                                    fontSize = 10.sp
                                ),
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            // Amber-bordered Elapsed Time Hero Card matching 20_post_run_summary.png
            Surface(
                color = insetBg,
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(
                    1.dp,
                    if (isPersonalBest) {
                        if (colors.isDark) ReferenceAmber.copy(alpha = 0.85f) else colors.warning
                    } else {
                        insetBorder
                    }
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = stringResource(R.string.history_detail_duration_label).uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = RobotoCondensedFontFamily,
                                color = mutedColor,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp,
                                fontSize = 11.sp
                            )
                        )
                        Text(
                            text = TimeFormatter.formatDurationCompact(session.elapsedTimeMs),
                            style = MaterialTheme.typography.displaySmall.copy(
                                fontFamily = SoraFontFamily,
                                color = titleColor,
                                fontWeight = FontWeight.Bold,
                                fontSize = 36.sp,
                                letterSpacing = (-0.8).sp,
                                fontFeatureSettings = "tnum"
                            )
                        )
                        val paceSubtext = if (session.avgPaceSecPerKm > 0) {
                            "${stringResource(R.string.history_detail_avg_pace_label).uppercase()} ${TimeFormatter.formatPace(session.avgPaceSecPerKm)} /KM"
                        } else {
                            modeLabel
                        }
                        Text(
                            text = paceSubtext,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = RobotoCondensedFontFamily,
                                color = mutedColor,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.6.sp,
                                fontSize = 11.sp
                            )
                        )
                    }
                    if (isPersonalBest) {
                        Surface(
                            color = ReferenceAmberSolid,
                            shape = CircleShape
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.EmojiEvents,
                                    contentDescription = stringResource(R.string.personal_best_badge),
                                    tint = ReferenceAmberInk,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = stringResource(R.string.personal_best_badge).uppercase(),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = RobotoCondensedFontFamily,
                                        color = ReferenceAmberInk,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp,
                                        letterSpacing = 0.5.sp
                                    )
                                )
                            }
                        }
                    }
                }
            }

            // Live Trail Map preview card (real GPS trace using saved trail map style)
            if (session.routePoints.size >= 2) {
                val previewVisualStyle = meta.mapStylePreset?.visualStyle ?: settings.mapVisualStyle
                val previewMapType = meta.mapStylePreset?.mapType ?: settings.mapType
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(182.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(insetBg)
                        .border(1.dp, insetBorder, RoundedCornerShape(18.dp))
                        .clickable { onRequestReplay(session) }
                        .testTag("detail_route_map_preview")
                ) {
                    RunMapView(
                        points = session.routePoints,
                        currentLat = null,
                        currentLon = null,
                        currentBearingDeg = 0f,
                        isActive = false,
                        animationsEnabled = false,
                        mapState = offlineMapState,
                        interactiveGestures = false,
                        showBuiltInHud = false,
                        visualStyleOverride = previewVisualStyle,
                        mapType = previewMapType,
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
                            text = stringResource(
                                R.string.history_detail_route_badge_format,
                                String.format(Locale.US, "%.2f KM", session.effectiveDistanceCm / 100_000.0)
                            ),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = RobotoCondensedFontFamily,
                                color = titleColor,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.7.sp,
                                fontSize = 10.sp
                            ),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Surface(
                        color = if (colors.isDark) ReferenceAmberSolid else colors.accent,
                        shape = CircleShape,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(10.dp)
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .clickable { onRequestReplay(session) }
                            .testTag("detail_replay_route_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = stringResource(R.string.route_replay_cta),
                                tint = if (colors.isDark) ReferenceAmberInk else colors.onAccent,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = stringResource(R.string.route_replay_cta),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = RobotoCondensedFontFamily,
                                    color = if (colors.isDark) ReferenceAmberInk else colors.onAccent,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.7.sp,
                                    fontSize = 10.5.sp
                                )
                            )
                        }
                    }
                }
            }

            // 2x3 Metric grid
            val durationValue = TimeFormatter.formatDurationCompact(session.elapsedTimeMs)
            val paceValue = if (session.avgPaceSecPerKm > 0) {
                "${TimeFormatter.formatPace(session.avgPaceSecPerKm)} /KM"
            } else {
                stringResource(R.string.dash_placeholder)
            }
            val cadenceValue = if (session.cadenceSpm > 0) {
                "${session.cadenceSpm} SPM"
            } else {
                stringResource(R.string.dash_placeholder)
            }
            val elevValue = if (session.elevationGainMeters > 0) {
                "+${session.elevationGainMeters} M"
            } else {
                stringResource(R.string.dash_placeholder)
            }
            val caloriesValue = if (session.caloriesKcal > 0) {
                "${session.caloriesKcal} KCAL"
            } else {
                stringResource(R.string.dash_placeholder)
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DetailMetricCell(
                        label = stringResource(R.string.history_detail_duration_label),
                        value = durationValue,
                        modifier = Modifier.weight(1f)
                    )
                    DetailMetricCell(
                        label = stringResource(R.string.history_detail_avg_pace_label),
                        value = paceValue,
                        modifier = Modifier.weight(1f)
                    )
                    DetailMetricCell(
                        label = stringResource(R.string.history_detail_cadence_label),
                        value = cadenceValue,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DetailMetricCell(
                        label = stringResource(R.string.history_detail_elevation_label),
                        value = elevValue,
                        modifier = Modifier.weight(1f)
                    )
                    DetailMetricCell(
                        label = stringResource(R.string.history_detail_calories_label),
                        value = caloriesValue,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        color = insetBg,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(0.75.dp, insetBorder),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.history_detail_storage_label),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = mutedColor,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.6.sp,
                                    fontSize = 9.5.sp
                                ),
                                maxLines = 1
                            )
                            Surface(
                                color = ReferenceEmeraldBright,
                                shape = CircleShape
                            ) {
                                Text(
                                    text = stringResource(R.string.history_detail_on_device_badge),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = ReferenceEmeraldInk,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 9.sp,
                                        letterSpacing = 0.4.sp
                                    ),
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Session notes field
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = stringResource(R.string.history_detail_session_notes_label),
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = mutedColor,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                        fontSize = 11.sp
                    )
                )
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    placeholder = {
                        Text(
                            text = stringResource(R.string.notes_placeholder),
                            color = mutedColor.copy(alpha = 0.6f),
                            style = MaterialTheme.typography.bodySmall
                        )
                    },
                    maxLines = 3,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = insetBg,
                        unfocusedContainerColor = insetBg,
                        focusedBorderColor = if (colors.isDark) ReferenceRoseAccent else colors.accent,
                        unfocusedBorderColor = insetBorder,
                        focusedTextColor = titleColor,
                        unfocusedTextColor = titleColor
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Action row 1: SAVE NOTES | SYNC TO HEALTH CONNECT
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ReferenceSecondaryPillButton(
                    text = stringResource(R.string.save_notes),
                    onClick = {
                        val encoded = buildEncodedNotes()
                        onUpdateNotes(session.id, encoded)
                        Toast.makeText(context, notesSavedMsg, Toast.LENGTH_SHORT).show()
                        onDismiss()
                    },
                    modifier = Modifier.weight(0.88f)
                )
                ReferenceEmeraldPillButton(
                    text = stringResource(
                        if (isSyncedToHealthConnect) R.string.history_detail_synced_hc_cta
                        else R.string.history_detail_sync_hc_cta
                    ),
                    onClick = { onSyncHealthConnect(session) },
                    modifier = Modifier
                        .weight(1.25f)
                        .testTag("detail_sync_hc_button")
                )
            }

            // Action row 2: SHARE (cream) | DELETE (danger red)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ReferenceCreamPillButton(
                    text = stringResource(R.string.history_detail_share_cta),
                    leadingIcon = Icons.Filled.FileUpload,
                    onClick = {
                        val encoded = buildEncodedNotes()
                        if (encoded != session.notes) {
                            onUpdateNotes(session.id, encoded)
                        }
                        onRequestShare(
                            HighlightShareData.fromSession(
                                session = session.copy(notes = encoded),
                                isPersonalBest = isPersonalBest
                            )
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("detail_share_button")
                )
                ReferenceDangerPillButton(
                    text = stringResource(R.string.action_delete),
                    leadingIcon = Icons.Outlined.DeleteOutline,
                    onClick = { onRequestDelete(session) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("detail_delete_button")
                )
            }

            // Subtle GPX export link preserving full functionality
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                TextButton(
                    onClick = { onRequestExportGpx(session) },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("detail_export_gpx_button")
                ) {
                    Text(
                        text = stringResource(R.string.history_detail_export_gpx),
                        color = mutedColor,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium)
                    )
                }
            }
        }
    }
}

@Composable
private fun DetailMetricCell(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val colors = LocalDeltaRunColors.current
    val titleColor = if (colors.isDark) Color(0xFFF6ECE8) else colors.primaryText
    val mutedColor = if (colors.isDark) ReferenceBodyMutedDark else colors.secondaryText
    val insetBg = if (colors.isDark) ReferenceInsetFillDark else colors.surfaceSubtle
    val insetBorder = if (colors.isDark) ReferenceInsetBorderDark else colors.hairline

    Surface(
        color = insetBg,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(0.75.dp, insetBorder),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    color = mutedColor,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.6.sp,
                    fontSize = 9.5.sp
                ),
                maxLines = 1
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(
                    color = titleColor,
                    fontFamily = SoraFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    fontFeatureSettings = "tnum"
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
internal fun DeleteSessionConfirmDialog(
    target: StopwatchSession,
    showCentiseconds: Boolean,
    onConfirmDelete: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val meta = SessionLogMetadata.parse(target.notes)
    val label = meta.title.takeIf { it.isNotBlank() } ?: target.distance.code
    val metricText = if (target.distanceMeters > 0) {
        String.format(Locale.US, "%.1f km", target.distanceMeters / 1000.0)
    } else {
        TimeFormatter.formatStopwatch(target.elapsedTimeMs, showCentiseconds)
    }
    ReferenceDangerConfirmDialog(
        title = stringResource(R.string.dialog_delete_record_title),
        message = stringResource(
            R.string.dialog_delete_record_message_ref,
            target.id,
            label,
            metricText
        ),
        confirmText = stringResource(R.string.action_delete),
        icon = Icons.Outlined.DeleteOutline,
        solidBadge = false,
        dangerTitle = false,
        dialogTestTag = "delete_session_dialog",
        confirmTestTag = "confirm_delete_record_button",
        onConfirm = { onConfirmDelete(target.id) },
        onDismiss = onDismiss
    )
}
