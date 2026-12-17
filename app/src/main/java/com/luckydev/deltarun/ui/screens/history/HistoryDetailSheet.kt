package com.luckydev.deltarun.ui.screens.history

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.luckydev.deltarun.R
import com.luckydev.deltarun.domain.model.AppSettings
import com.luckydev.deltarun.domain.model.SprintDistance
import com.luckydev.deltarun.domain.model.StopwatchSession
import com.luckydev.deltarun.map.OfflineMapUiState
import com.luckydev.deltarun.share.HighlightShareData
import com.luckydev.deltarun.ui.components.RunMapView
import com.luckydev.deltarun.ui.theme.BebasNeueFontFamily
import com.luckydev.deltarun.ui.theme.LocalDeltaRunColors
import com.luckydev.deltarun.util.TimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HistorySessionDetailSheet(
    session: StopwatchSession,
    isPersonalBest: Boolean,
    settings: AppSettings,
    offlineMapState: OfflineMapUiState,
    onDownloadMap: () -> Unit,
    onUpdateNotes: (Long, String?) -> Unit,
    onRequestShare: (HighlightShareData) -> Unit,
    onRequestExportGpx: (StopwatchSession) -> Unit = {},
    onRequestDelete: (StopwatchSession) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalDeltaRunColors.current
    val context = LocalContext.current
    val notesSavedMsg = stringResource(R.string.notes_saved_msg)
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var noteText by remember(session.id) { mutableStateOf(session.notes.orEmpty()) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.cardBackground,
        contentColor = colors.primaryText
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = when {
                        session.distance == SprintDistance.CUSTOM && session.targetMeters > 0 ->
                            stringResource(R.string.distance_target_upper_format, session.targetMeters)
                        session.distance == SprintDistance.CUSTOM && session.targetTimeSeconds > 0 ->
                            stringResource(
                                R.string.distance_custom_time_title,
                                TimeFormatter.formatDurationCompact(session.targetTimeSeconds * 1000L)
                            )
                        else -> session.distance.title
                    },
                    style = MaterialTheme.typography.labelLarge.copy(
                        color = colors.secondaryAccent,
                        letterSpacing = 1.4.sp
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (isTargetRunAchieved(session)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(colors.success.copy(alpha = 0.16f))
                                .padding(horizontal = 9.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Flag,
                                contentDescription = stringResource(R.string.target_achieved_short),
                                tint = colors.success,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = stringResource(R.string.target_achieved_short),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = colors.success,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }
                    if (isPersonalBest) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(colors.accent)
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.EmojiEvents,
                                contentDescription = stringResource(R.string.personal_best_badge),
                                tint = if (colors.isDark) colors.background else Color.White,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = stringResource(R.string.personal_best_badge),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = if (colors.isDark) colors.background else Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }
                }
            }

            if (session.distance == SprintDistance.CUSTOM && (session.targetMeters > 0 || session.targetTimeSeconds > 0)) {
                val goalParts = buildList {
                    if (session.targetMeters > 0) {
                        add(TimeFormatter.formatKilometers(session.targetMeters))
                    }
                    if (session.targetTimeSeconds > 0) {
                        add(TimeFormatter.formatDurationCompact(session.targetTimeSeconds * 1000L))
                    }
                }.joinToString(" · ")
                Surface(
                    color = colors.surfaceSubtle,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(0.5.dp, colors.hairline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.history_target_goal_format, goalParts),
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = colors.secondaryAccent,
                            fontWeight = FontWeight.SemiBold
                        ),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }
            }

            if (session.distance.isGpsTracked && session.effectiveDistanceCm > 0L) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column {
                        Text(
                            text = TimeFormatter.formatCentimeterDistance(session.effectiveDistanceCm),
                            style = TextStyle(
                                fontFamily = BebasNeueFontFamily,
                                fontSize = 48.sp,
                                letterSpacing = 1.8.sp,
                                fontFeatureSettings = "tnum",
                                color = colors.primaryText
                            )
                        )
                        Text(
                            text = stringResource(
                                R.string.two_part_dot_format,
                                TimeFormatter.formatKilometers(session.distanceMeters),
                                TimeFormatter.formatStopwatch(session.elapsedTimeMs, settings.showCentiseconds)
                            ),
                            style = MaterialTheme.typography.bodyMedium.copy(color = colors.secondaryAccent)
                        )
                    }
                    Text(
                        text = stringResource(
                            R.string.pace_per_km_spaced_format,
                            TimeFormatter.formatPace(session.avgPaceSecPerKm)
                        ),
                        style = TextStyle(
                            fontFamily = BebasNeueFontFamily,
                            fontSize = 28.sp,
                            letterSpacing = 1.2.sp,
                            fontFeatureSettings = "tnum",
                            color = colors.accent
                        )
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = stringResource(
                            R.string.history_top_speed_format,
                            TimeFormatter.formatSpeedKmh(session.topSpeedKmh)
                        ),
                        style = MaterialTheme.typography.labelMedium.copy(color = colors.secondaryText)
                    )
                    if (session.cadenceSpm > 0) {
                        Text(
                            text = stringResource(
                                R.string.history_cadence_steps_format,
                                session.cadenceSpm,
                                session.stepsCount
                            ),
                            style = MaterialTheme.typography.labelMedium.copy(color = colors.secondaryText)
                        )
                    }
                    Text(
                        text = stringResource(R.string.history_elev_plus_format, session.elevationGainMeters),
                        style = MaterialTheme.typography.labelMedium.copy(color = colors.secondaryText)
                    )
                    Text(
                        text = stringResource(R.string.history_calories_format, session.caloriesKcal),
                        style = MaterialTheme.typography.labelMedium.copy(color = colors.secondaryText)
                    )
                }

                if (session.routePoints.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(165.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .border(1.dp, colors.divider, RoundedCornerShape(14.dp))
                    ) {
                        RunMapView(
                            points = session.routePoints,
                            currentLat = session.routePoints.lastOrNull()?.latitude,
                            currentLon = session.routePoints.lastOrNull()?.longitude,
                            currentBearingDeg = 0f,
                            isActive = false,
                            animationsEnabled = settings.animationsEnabled,
                            mapState = offlineMapState,
                            onDownloadMap = onDownloadMap,
                            interactiveGestures = true,
                            compactHud = true,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            } else {
                Text(
                    text = TimeFormatter.formatStopwatch(session.elapsedTimeMs, settings.showCentiseconds),
                    style = TextStyle(
                        fontFamily = BebasNeueFontFamily,
                        fontSize = 56.sp,
                        letterSpacing = 2.sp,
                        fontFeatureSettings = "tnum",
                        color = colors.primaryText
                    )
                )
            }

            Text(
                text = stringResource(
                    R.string.two_part_dot_format,
                    TimeFormatter.formatDateUpper(session.sessionTimestamp),
                    TimeFormatter.formatTimeOfDay(session.sessionTimestamp)
                ),
                style = MaterialTheme.typography.bodyMedium.copy(color = colors.secondaryText)
            )

            HorizontalDivider(color = colors.divider)

            OutlinedTextField(
                value = noteText,
                onValueChange = { noteText = it },
                label = { Text(stringResource(R.string.notes_label)) },
                placeholder = { Text(stringResource(R.string.notes_placeholder)) },
                maxLines = 3,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.accent,
                    unfocusedBorderColor = colors.divider,
                    focusedLabelColor = colors.accent,
                    unfocusedLabelColor = colors.secondaryText,
                    focusedTextColor = colors.primaryText,
                    unfocusedTextColor = colors.primaryText
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = {
                    val trimmed = noteText.trim().ifEmpty { null }
                    if (trimmed != session.notes) {
                        onUpdateNotes(session.id, trimmed)
                    }
                    onRequestShare(
                        HighlightShareData.fromSession(
                            session = session.copy(notes = trimmed),
                            isPersonalBest = isPersonalBest
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accent,
                    contentColor = if (colors.isDark) colors.background else Color.White
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("detail_share_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Share,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (session.routePoints.size >= 2) {
                        stringResource(R.string.share_highlight_cta)
                    } else {
                        stringResource(R.string.share_run_highlight_cta)
                    },
                    fontWeight = FontWeight.Bold
                )
            }

            OutlinedButton(
                onClick = { onRequestExportGpx(session) },
                border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.65f)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("detail_export_gpx_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Route,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.history_detail_export_gpx),
                    color = colors.accent,
                    fontWeight = FontWeight.Bold
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { onRequestDelete(session) },
                    border = BorderStroke(1.dp, colors.danger.copy(alpha = 0.7f)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("detail_delete_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Delete,
                        contentDescription = null,
                        tint = colors.danger,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.action_delete),
                        color = colors.danger,
                        fontWeight = FontWeight.Bold
                    )
                }

                OutlinedButton(
                    onClick = {
                        val trimmed = noteText.trim().ifEmpty { null }
                        onUpdateNotes(session.id, trimmed)
                        Toast.makeText(context, notesSavedMsg, Toast.LENGTH_SHORT).show()
                        onDismiss()
                    },
                    border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.65f)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                ) {
                    Text(
                        text = stringResource(R.string.save_notes),
                        color = colors.accent,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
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
    val colors = LocalDeltaRunColors.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.cardBackground,
        titleContentColor = colors.primaryText,
        textContentColor = colors.secondaryText,
        title = {
            Text(
                text = stringResource(R.string.dialog_delete_record_title),
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Text(
                text = stringResource(
                    R.string.dialog_delete_record_message,
                    target.distance.code,
                    TimeFormatter.formatStopwatch(target.elapsedTimeMs, showCentiseconds)
                ),
                style = MaterialTheme.typography.bodyLarge
            )
        },
        confirmButton = {
            Button(
                onClick = { onConfirmDelete(target.id) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.danger,
                    contentColor = Color.White
                ),
                modifier = Modifier.testTag("confirm_delete_record_button")
            ) {
                Text(stringResource(R.string.action_delete), fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel), color = colors.secondaryText)
            }
        }
    )
}
