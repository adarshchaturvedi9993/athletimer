package com.virgees.deltarun.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Terrain
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.outlined.Contrast
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.virgees.deltarun.R
import com.virgees.deltarun.domain.model.AppSettings
import com.virgees.deltarun.domain.model.SprintDistance
import com.virgees.deltarun.domain.model.StopwatchSession
import com.virgees.deltarun.domain.model.UnifiedWorkoutItem
import com.virgees.deltarun.engine.StopwatchSessionLogic
import com.virgees.deltarun.map.OfflineMapUiState
import com.virgees.deltarun.share.HighlightShareData
import com.virgees.deltarun.ui.components.ReferenceAmber
import com.virgees.deltarun.ui.components.ReferenceAmberBgDark
import com.virgees.deltarun.ui.components.ReferenceAmberInk
import com.virgees.deltarun.ui.components.ReferenceAmberSolid
import com.virgees.deltarun.ui.components.ReferenceBodyMutedDark
import com.virgees.deltarun.ui.components.ReferenceCircularIconButton
import com.virgees.deltarun.ui.components.ReferenceCreamPillButton
import com.virgees.deltarun.ui.components.ReferenceEmeraldBgDark
import com.virgees.deltarun.ui.components.ReferenceEmeraldBright
import com.virgees.deltarun.ui.components.ReferenceEmeraldPillButton
import com.virgees.deltarun.ui.components.ReferenceInsetBorderDark
import com.virgees.deltarun.ui.components.ReferenceInsetFillDark
import com.virgees.deltarun.ui.components.ReferenceModalBorderDark
import com.virgees.deltarun.ui.components.ReferenceModalCard
import com.virgees.deltarun.ui.components.ReferenceModalFillDark
import com.virgees.deltarun.ui.components.ReferencePrimaryPillButton
import com.virgees.deltarun.ui.components.ReferenceSecondaryPillButton
import com.virgees.deltarun.ui.components.RunMapView
import com.virgees.deltarun.ui.theme.LocalDeltaRunColors
import com.virgees.deltarun.ui.theme.RobotoCondensedFontFamily
import com.virgees.deltarun.ui.theme.SoraFontFamily
import com.virgees.deltarun.util.TimeFormatter
import java.text.NumberFormat

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun StatsWorkoutDetailSheet(
    workout: UnifiedWorkoutItem,
    session: StopwatchSession?,
    allSessions: List<StopwatchSession>,
    best100m: StopwatchSession?,
    best200m: StopwatchSession?,
    best400m: StopwatchSession?,
    settings: AppSettings,
    offlineMapState: OfflineMapUiState,
    isHealthConnectSyncing: Boolean,
    onDownloadMap: () -> Unit,
    onSyncWorkoutNow: (StopwatchSession) -> Unit,
    onUpdateNotes: (Long, String?) -> Unit,
    onShareWorkout: (HighlightShareData) -> Unit,
    onExportGpx: (StopwatchSession) -> Unit,
    onToggleTheme: (() -> Unit)? = null,
    onStartCoolDown: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val colors = LocalDeltaRunColors.current
    val context = LocalContext.current
    val currentLocale = LocalLocale.current.platformLocale
    val numberFmt = remember(currentLocale) { NumberFormat.getIntegerInstance(currentLocale) }
    val dash = stringResource(R.string.dash_placeholder)
    val notesSavedMsg = stringResource(R.string.notes_saved_msg)
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var noteText by remember(workout.id, session?.id) {
        mutableStateOf(session?.notes ?: workout.notes.orEmpty())
    }

    val isPersonalBest = remember(session?.id, best100m?.id, best200m?.id, best400m?.id, allSessions) {
        session != null && (
            session.id == best100m?.id ||
                session.id == best200m?.id ||
                session.id == best400m?.id ||
                session.id in StopwatchSessionLogic.findCustomPersonalBestIds(allSessions)
            )
    }

    val sheetBg = if (colors.isDark) Color(0xFF15060B) else colors.background
    val titleColor = if (colors.isDark) Color(0xFFF6ECE8) else colors.primaryText
    val mutedText = if (colors.isDark) ReferenceBodyMutedDark else colors.secondaryText
    val insetFill = if (colors.isDark) ReferenceInsetFillDark else colors.surfaceSubtle
    val insetBorder = if (colors.isDark) ReferenceInsetBorderDark else colors.hairline
    val heroFill = if (colors.isDark) ReferenceModalFillDark else colors.cardBackground
    val cardBorder = if (colors.isDark) ReferenceModalBorderDark else colors.hairline

    val eyebrowText = remember(workout, currentLocale) {
        if (workout.distanceMeters > 0) {
            "${workout.title.uppercase(currentLocale)} · ${TimeFormatter.formatKilometers(workout.distanceMeters).uppercase(currentLocale)}"
        } else {
            "${workout.title.uppercase(currentLocale)} · ${TimeFormatter.formatDateUpper(workout.timestampMs)}"
        }
    }

    val heroTimeText = remember(session?.elapsedTimeMs, workout.durationMs, settings.showCentiseconds) {
        if (session != null) {
            TimeFormatter.formatStopwatch(session.elapsedTimeMs, settings.showCentiseconds)
        } else {
            TimeFormatter.formatDurationCompact(workout.durationMs)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = sheetBg,
        contentColor = titleColor,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 4.dp)
                    .size(width = 44.dp, height = 4.dp)
                    .clip(CircleShape)
                    .background(if (colors.isDark) ReferenceModalBorderDark else colors.hairline)
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .padding(top = 6.dp, bottom = 28.dp)
                .testTag("stats_workout_detail_sheet"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Reference Top Header: circular X | eyebrow + POST-RUN SUMMARY | circular theme toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ReferenceCircularIconButton(
                    icon = Icons.Filled.Close,
                    contentDescription = stringResource(R.string.action_close),
                    onClick = onDismiss,
                    modifier = Modifier.testTag("stats_detail_close_button")
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(
                        text = eyebrowText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = RobotoCondensedFontFamily,
                            color = mutedText,
                            letterSpacing = 0.9.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.5.sp
                        )
                    )
                    Text(
                        text = stringResource(R.string.post_run_summary_title).uppercase(currentLocale),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = RobotoCondensedFontFamily,
                            color = titleColor,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                            fontSize = 22.sp
                        )
                    )
                }
                if (onToggleTheme != null) {
                    ReferenceCircularIconButton(
                        icon = Icons.Outlined.Contrast,
                        contentDescription = stringResource(R.string.settings_theme_label),
                        onClick = onToggleTheme
                    )
                }
            }

            // Amber-bordered Hero Card matching 20_post_run_summary.png
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = heroFill,
                border = BorderStroke(
                    1.dp,
                    if (isPersonalBest) {
                        if (colors.isDark) ReferenceAmber else colors.warning
                    } else if (colors.isDark) {
                        ReferenceAmber.copy(alpha = 0.6f)
                    } else {
                        colors.hairline
                    }
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = stringResource(R.string.post_run_elapsed_label),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = RobotoCondensedFontFamily,
                                color = mutedText,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.9.sp,
                                fontSize = 11.sp
                            )
                        )
                        Text(
                            text = heroTimeText,
                            style = TextStyle(
                                fontFamily = SoraFontFamily,
                                fontSize = 38.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp,
                                fontFeatureSettings = "tnum",
                                color = titleColor
                            ),
                            maxLines = 1
                        )
                        val subMeta = buildString {
                            if (workout.avgPaceSecPerKm > 0) {
                                append(stringResource(R.string.post_run_avg_pace_format, TimeFormatter.formatPace(workout.avgPaceSecPerKm)))
                            } else {
                                append(workout.subtitle.uppercase(currentLocale))
                            }
                        }
                        Text(
                            text = subMeta,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = RobotoCondensedFontFamily,
                                color = mutedText,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 0.6.sp
                            )
                        )
                    }

                    if (isPersonalBest) {
                        Surface(
                            shape = CircleShape,
                            color = ReferenceAmberSolid
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.EmojiEvents,
                                    contentDescription = stringResource(R.string.post_run_pb_badge),
                                    tint = ReferenceAmberInk,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = stringResource(R.string.post_run_pb_badge),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = RobotoCondensedFontFamily,
                                        color = ReferenceAmberInk,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 0.6.sp
                                    )
                                )
                            }
                        }
                    } else {
                        val isSynced = workout.isSyncedToHealthConnect || workout.isFromHealthConnectExternal
                        val badgeBg = when {
                            isSynced && colors.isDark -> ReferenceEmeraldBgDark
                            isSynced -> ReferenceEmeraldBright.copy(alpha = 0.14f)
                            colors.isDark -> ReferenceAmberBgDark
                            else -> ReferenceAmber.copy(alpha = 0.14f)
                        }
                        val badgeTint = if (isSynced) {
                            if (colors.isDark) ReferenceEmeraldBright else colors.success
                        } else {
                            if (colors.isDark) ReferenceAmberSolid else colors.warning
                        }
                        Surface(
                            shape = CircleShape,
                            color = badgeBg,
                            border = BorderStroke(0.75.dp, badgeTint.copy(alpha = 0.65f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = if (isSynced) Icons.Filled.CheckCircle else Icons.Filled.Schedule,
                                    contentDescription = null,
                                    tint = badgeTint,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = when {
                                        workout.isFromHealthConnectExternal -> stringResource(R.string.stats_detail_source_hc)
                                        workout.isSyncedToHealthConnect -> stringResource(R.string.stats_detail_synced)
                                        else -> stringResource(R.string.stats_detail_pending_sync)
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = badgeTint,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp
                                    )
                                )
                            }
                        }
                    }
                }
            }

            // GPS Route Map Card
            if (session != null && session.routePoints.isNotEmpty()) {
                ReferenceModalCard(shape = RoundedCornerShape(24.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(178.dp)
                            .padding(8.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .border(1.dp, cardBorder, RoundedCornerShape(18.dp))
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
                        Surface(
                            shape = CircleShape,
                            color = (if (colors.isDark) ReferenceInsetFillDark else colors.cardBackground).copy(alpha = 0.88f),
                            border = BorderStroke(0.75.dp, cardBorder),
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(10.dp)
                        ) {
                            Text(
                                text = workout.title.uppercase(currentLocale),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = RobotoCondensedFontFamily,
                                    color = titleColor,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.7.sp,
                                    fontSize = 10.5.sp
                                ),
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }

            // Telemetry & Metrics Card matching KM SPLITS container
            ReferenceModalCard(shape = RoundedCornerShape(24.dp)) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = stringResource(R.string.stats_detail_source_hc)
                            .takeIf { workout.isFromHealthConnectExternal }
                            ?: workout.subtitle.uppercase(currentLocale),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = RobotoCondensedFontFamily,
                            color = mutedText,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.9.sp,
                            fontSize = 11.sp
                        )
                    )

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MetricCell(
                            icon = Icons.Filled.Timer,
                            label = stringResource(R.string.stats_metric_duration),
                            value = heroTimeText,
                            modifier = Modifier.weight(1f)
                        )
                        MetricCell(
                            icon = Icons.Filled.Route,
                            label = stringResource(R.string.stats_metric_distance),
                            value = if (workout.distanceMeters > 0) {
                                TimeFormatter.formatKilometers(workout.distanceMeters)
                            } else {
                                dash
                            },
                            modifier = Modifier.weight(1f)
                        )
                        MetricCell(
                            icon = Icons.Filled.LocalFireDepartment,
                            label = stringResource(R.string.stats_metric_calories),
                            value = if (workout.caloriesKcal > 0) {
                                stringResource(R.string.stats_calories_kcal_format, numberFmt.format(workout.caloriesKcal))
                            } else {
                                dash
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MetricCell(
                            icon = Icons.Filled.Speed,
                            label = stringResource(R.string.pro_avg_speed_label),
                            value = if (workout.avgSpeedKmh > 0.2f) {
                                stringResource(R.string.stats_kmh_format, workout.avgSpeedKmh)
                            } else {
                                dash
                            },
                            modifier = Modifier.weight(1f)
                        )
                        MetricCell(
                            icon = Icons.Filled.Bolt,
                            label = stringResource(R.string.stats_metric_top_speed),
                            value = if (workout.topSpeedKmh > 0.2f) {
                                stringResource(R.string.stats_kmh_format, workout.topSpeedKmh)
                            } else {
                                dash
                            },
                            modifier = Modifier.weight(1f)
                        )
                        MetricCell(
                            icon = Icons.Filled.Terrain,
                            label = stringResource(R.string.stats_metric_elevation),
                            value = if (workout.elevationGainMeters > 0) {
                                stringResource(R.string.stats_elev_meters_format, workout.elevationGainMeters)
                            } else {
                                dash
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    val hasExtraBiomechanics = workout.stepsCount > 0 ||
                        workout.cadenceSpm > 0 ||
                        workout.avgHeartRateBpm > 0
                    if (hasExtraBiomechanics) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MetricCell(
                                icon = Icons.AutoMirrored.Filled.DirectionsRun,
                                label = stringResource(R.string.stats_metric_steps),
                                value = if (workout.stepsCount > 0) {
                                    numberFmt.format(workout.stepsCount)
                                } else {
                                    dash
                                },
                                modifier = Modifier.weight(1f)
                            )
                            MetricCell(
                                icon = Icons.AutoMirrored.Filled.DirectionsRun,
                                label = stringResource(R.string.widget_preview_cadence),
                                value = if (workout.cadenceSpm > 0) {
                                    stringResource(R.string.stats_spm_format, workout.cadenceSpm)
                                } else {
                                    dash
                                },
                                modifier = Modifier.weight(1f)
                            )
                            MetricCell(
                                icon = Icons.Filled.Favorite,
                                label = stringResource(R.string.widget_preview_avg_hr),
                                value = if (workout.avgHeartRateBpm > 0) {
                                    stringResource(R.string.vitals_bpm_format, workout.avgHeartRateBpm)
                                } else {
                                    dash
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Unsynced Health Connect action card
            if (session != null && !workout.isSyncedToHealthConnect) {
                val emeraldTone = if (colors.isDark) ReferenceEmeraldBright else colors.success
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = if (colors.isDark) ReferenceEmeraldBgDark else colors.success.copy(alpha = 0.1f),
                    border = BorderStroke(1.dp, emeraldTone.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.stats_detail_unsynced_title),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    color = titleColor,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            Text(
                                text = stringResource(R.string.stats_detail_auto_sync_hint),
                                style = MaterialTheme.typography.labelSmall.copy(color = mutedText)
                            )
                        }
                        ReferenceEmeraldPillButton(
                            text = stringResource(R.string.stats_detail_sync_cta),
                            enabled = !isHealthConnectSyncing,
                            leadingIcon = Icons.Filled.Sync,
                            onClick = { onSyncWorkoutNow(session) },
                            modifier = Modifier.testTag("stats_detail_sync_now_button")
                        )
                    }
                }
            }

            // Session Notes Card matching 20_post_run_summary.png
            if (session != null) {
                ReferenceModalCard(shape = RoundedCornerShape(24.dp)) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.notes_label).uppercase(currentLocale),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = RobotoCondensedFontFamily,
                                color = mutedText,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.9.sp,
                                fontSize = 11.sp
                            )
                        )
                        OutlinedTextField(
                            value = noteText,
                            onValueChange = { noteText = it },
                            placeholder = {
                                Text(
                                    text = stringResource(R.string.notes_placeholder),
                                    color = mutedText.copy(alpha = 0.65f)
                                )
                            },
                            maxLines = 3,
                            minLines = 2,
                            shape = RoundedCornerShape(16.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = insetFill,
                                unfocusedContainerColor = insetFill,
                                focusedBorderColor = if (colors.isDark) ReferenceAmber else colors.accent,
                                unfocusedBorderColor = insetBorder,
                                focusedTextColor = titleColor,
                                unfocusedTextColor = titleColor
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            } else if (!workout.notes.isNullOrBlank()) {
                ReferenceModalCard(shape = RoundedCornerShape(24.dp)) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.notes_label).uppercase(currentLocale),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = RobotoCondensedFontFamily,
                                color = mutedText,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.9.sp
                            )
                        )
                        Text(
                            text = workout.notes,
                            style = MaterialTheme.typography.bodyMedium.copy(color = titleColor)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(2.dp))

            // Bottom action row matching 20_post_run_summary.png: Cream SHARE | Secondary SAVE NOTES
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ReferenceCreamPillButton(
                    text = stringResource(R.string.history_detail_share_cta),
                    leadingIcon = Icons.Filled.Share,
                    onClick = {
                        val shareData = if (session != null) {
                            val trimmed = noteText.trim().ifEmpty { null }
                            if (trimmed != session.notes) {
                                onUpdateNotes(session.id, trimmed)
                            }
                            HighlightShareData.fromSession(session.copy(notes = trimmed), isPersonalBest = isPersonalBest)
                        } else {
                            HighlightShareData(
                                sessionId = 0L,
                                distance = SprintDistance.LONG_RUN,
                                elapsedTimeMs = workout.durationMs,
                                timestampMs = workout.timestampMs,
                                distanceMeters = workout.distanceMeters,
                                distanceCm = workout.distanceMeters.toLong() * 100L,
                                avgPaceSecPerKm = workout.avgPaceSecPerKm,
                                caloriesKcal = workout.caloriesKcal,
                                notes = workout.notes ?: workout.title
                            )
                        }
                        onShareWorkout(shareData)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("stats_detail_share_button")
                )

                if (session != null) {
                    ReferenceSecondaryPillButton(
                        text = stringResource(R.string.save_notes),
                        onClick = {
                            val trimmed = noteText.trim().ifEmpty { null }
                            onUpdateNotes(session.id, trimmed)
                            Toast.makeText(context, notesSavedMsg, Toast.LENGTH_SHORT).show()
                            onDismiss()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("stats_detail_save_notes_button")
                    )
                }
            }

            if (onStartCoolDown != null) {
                ReferencePrimaryPillButton(
                    text = stringResource(R.string.post_run_cool_down_cta),
                    leadingIcon = Icons.Filled.SelfImprovement,
                    onClick = {
                        onDismiss()
                        onStartCoolDown()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("stats_detail_cool_down_button")
                )
            }

            if (session != null) {
                ReferenceSecondaryPillButton(
                    text = stringResource(R.string.history_detail_export_gpx),
                    onClick = { onExportGpx(session) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("stats_detail_export_gpx_button")
                )
            }
        }
    }
}
