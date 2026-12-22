package com.virgees.deltarun.ui.screens.runtracking

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.SatelliteAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.virgees.deltarun.R
import com.virgees.deltarun.domain.model.GpsRunTelemetry
import com.virgees.deltarun.ui.components.ReferenceAmber
import com.virgees.deltarun.ui.components.ReferenceAmberBgDark
import com.virgees.deltarun.ui.components.ReferenceBadgeBgDark
import com.virgees.deltarun.ui.components.ReferenceBadgeBorderDark
import com.virgees.deltarun.ui.components.ReferenceBodyMutedDark
import com.virgees.deltarun.ui.components.ReferenceCreamFill
import com.virgees.deltarun.ui.components.ReferenceCreamInk
import com.virgees.deltarun.ui.components.ReferenceDangerBgDark
import com.virgees.deltarun.ui.components.ReferenceDangerRed
import com.virgees.deltarun.ui.components.ReferenceEmeraldBgDark
import com.virgees.deltarun.ui.components.ReferenceEmeraldBright
import com.virgees.deltarun.ui.components.ReferenceInsetBorderDark
import com.virgees.deltarun.ui.components.ReferenceInsetFillDark
import com.virgees.deltarun.ui.components.ReferenceModalBorderDark
import com.virgees.deltarun.ui.components.ReferenceModalFillDark
import com.virgees.deltarun.ui.components.ReferenceRoseAccent
import com.virgees.deltarun.ui.theme.LocalDeltaRunColors
import com.virgees.deltarun.ui.theme.RobotoCondensedFontFamily
import com.virgees.deltarun.ui.theme.SoraFontFamily
import kotlin.math.roundToInt

internal fun accuracyTierColor(accuracyMeters: Float?, isDark: Boolean): Color {
    val colorsFallback = if (isDark) ReferenceAmber else Color(0xFFB45309)
    val acc = accuracyMeters ?: return colorsFallback
    return when {
        acc <= 3.0f -> if (isDark) ReferenceEmeraldBright else Color(0xFF15803D)
        acc <= 10.0f -> if (isDark) ReferenceAmber else Color(0xFFB45309)
        else -> if (isDark) ReferenceDangerRed else Color(0xFFB91C1C)
    }
}

@Composable
internal fun formatCompactAccuracyText(accuracyMeters: Float): String {
    return if (accuracyMeters < 10f) {
        stringResource(R.string.gps_chip_accuracy_precise_format, accuracyMeters)
    } else {
        stringResource(R.string.gps_chip_accuracy_format, accuracyMeters.roundToInt())
    }
}

@Composable
internal fun formatTopPillAccuracyText(gpsTelemetry: GpsRunTelemetry): String {
    val acc = gpsTelemetry.accuracyMeters ?: return stringResource(R.string.run_hud_gps_acquired).uppercase()
    val base = if (acc < 10f) {
        stringResource(R.string.home_gps_accuracy_precise_pill_format, acc)
    } else {
        stringResource(R.string.home_gps_accuracy_pill_format, acc.roundToInt())
    }
    return if (gpsTelemetry.hasDualFrequencyL5) {
        base + stringResource(R.string.home_gps_l5_pill_suffix)
    } else {
        base
    }
}

/**
 * Displays live hardware GNSS diagnostics, Kalman filter uncertainty, multipath rejections,
 * and an honest explanation of smartphone GNSS vs external RTK/NTRIP accuracy limits.
 */
@Composable
internal fun GnssPrecisionDialog(
    gpsTelemetry: GpsRunTelemetry,
    onDismiss: () -> Unit
) {
    val colors = LocalDeltaRunColors.current
    val isDark = colors.isDark
    val modalBg = if (isDark) ReferenceModalFillDark else colors.cardBackground
    val modalBorder = if (isDark) ReferenceModalBorderDark else colors.hairline
    val insetBg = if (isDark) ReferenceInsetFillDark else colors.surfaceSubtle
    val insetBorder = if (isDark) ReferenceInsetBorderDark else colors.hairline
    val titleColor = if (isDark) ReferenceCreamFill else colors.primaryText
    val mutedColor = if (isDark) ReferenceBodyMutedDark else colors.secondaryText
    val naText = stringResource(R.string.gnss_diag_value_na)

    val rawAccTint = accuracyTierColor(gpsTelemetry.accuracyMeters, isDark)
    val rawAccValue = gpsTelemetry.accuracyMeters?.let {
        stringResource(R.string.gnss_diag_meters_format, it)
    } ?: naText
    val kalmanValue = gpsTelemetry.filteredUncertaintyMeters?.let {
        stringResource(R.string.gnss_diag_meters_format, it)
    } ?: naText
    val verticalValue = gpsTelemetry.verticalAccuracyMeters?.let {
        stringResource(R.string.gnss_diag_meters_format, it)
    } ?: naText
    val satsValue = if (gpsTelemetry.satellitesVisible > 0 || gpsTelemetry.satellitesUsed > 0) {
        stringResource(R.string.gnss_diag_sats_format, gpsTelemetry.satellitesUsed, gpsTelemetry.satellitesVisible)
    } else {
        naText
    }
    val cn0Value = if (gpsTelemetry.meanCn0DbHz > 0f) {
        stringResource(R.string.gnss_diag_cn0_format, gpsTelemetry.meanCn0DbHz)
    } else {
        naText
    }
    val constellationsValue = if (gpsTelemetry.constellationCount > 0) {
        gpsTelemetry.constellationCount.toString()
    } else {
        naText
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = modalBg,
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, modalBorder),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .testTag("gnss_precision_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isDark) ReferenceBadgeBgDark else colors.surfaceSubtle
                                )
                        ) {
                            Icon(
                                imageVector = Icons.Filled.SatelliteAlt,
                                contentDescription = stringResource(R.string.gnss_diag_title),
                                tint = if (isDark) ReferenceRoseAccent else colors.accent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column {
                            Text(
                                text = stringResource(R.string.gnss_diag_title),
                                style = TextStyle(
                                    fontFamily = RobotoCondensedFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 20.sp,
                                    letterSpacing = 0.8.sp,
                                    color = titleColor
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = stringResource(R.string.gnss_diag_subtitle),
                                style = TextStyle(
                                    fontFamily = SoraFontFamily,
                                    fontWeight = FontWeight.Normal,
                                    fontSize = 11.sp,
                                    color = mutedColor
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("gnss_diag_close_icon")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.gnss_diag_close),
                            tint = mutedColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Surface(
                    color = insetBg,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, insetBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = stringResource(R.string.gnss_diag_mode_label),
                            style = TextStyle(
                                fontFamily = RobotoCondensedFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                letterSpacing = 0.9.sp,
                                color = mutedColor
                            )
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = gpsTelemetry.gnssCorrectionMode,
                            style = TextStyle(
                                fontFamily = SoraFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp,
                                color = rawAccTint
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GnssMetricTile(
                        label = stringResource(R.string.gnss_diag_raw_acc_label),
                        value = rawAccValue,
                        valueColor = rawAccTint,
                        bg = insetBg,
                        border = insetBorder,
                        labelColor = mutedColor,
                        modifier = Modifier.weight(1f)
                    )
                    GnssMetricTile(
                        label = stringResource(R.string.gnss_diag_kalman_acc_label),
                        value = kalmanValue,
                        valueColor = titleColor,
                        bg = insetBg,
                        border = insetBorder,
                        labelColor = mutedColor,
                        modifier = Modifier.weight(1f)
                    )
                    GnssMetricTile(
                        label = stringResource(R.string.gnss_diag_vertical_acc_label),
                        value = verticalValue,
                        valueColor = titleColor,
                        bg = insetBg,
                        border = insetBorder,
                        labelColor = mutedColor,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Surface(
                    color = insetBg,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, insetBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
                        GnssDiagRow(
                            label = stringResource(R.string.gnss_diag_sats_label),
                            value = satsValue,
                            labelColor = mutedColor,
                            valueColor = titleColor
                        )
                        HorizontalDivider(color = insetBorder, thickness = 0.8.dp)
                        GnssDiagRow(
                            label = stringResource(R.string.gnss_diag_cn0_label),
                            value = cn0Value,
                            labelColor = mutedColor,
                            valueColor = titleColor
                        )
                        HorizontalDivider(color = insetBorder, thickness = 0.8.dp)
                        GnssDiagRow(
                            label = stringResource(R.string.gnss_diag_constellations_label),
                            value = constellationsValue,
                            labelColor = mutedColor,
                            valueColor = titleColor
                        )
                        HorizontalDivider(color = insetBorder, thickness = 0.8.dp)
                        GnssDiagStatusRow(
                            label = stringResource(R.string.gnss_diag_dual_freq_label),
                            active = gpsTelemetry.hasDualFrequencyL5,
                            activeLabel = stringResource(R.string.gnss_diag_status_active),
                            inactiveLabel = stringResource(R.string.gnss_diag_status_unavailable),
                            labelColor = mutedColor,
                            isDark = isDark
                        )
                        HorizontalDivider(color = insetBorder, thickness = 0.8.dp)
                        GnssDiagStatusRow(
                            label = stringResource(R.string.gnss_diag_adr_label),
                            active = gpsTelemetry.hasCarrierPhaseAdr,
                            activeLabel = stringResource(R.string.gnss_diag_status_active),
                            inactiveLabel = stringResource(R.string.gnss_diag_status_waiting),
                            labelColor = mutedColor,
                            isDark = isDark
                        )
                        HorizontalDivider(color = insetBorder, thickness = 0.8.dp)
                        GnssDiagStatusRow(
                            label = stringResource(R.string.gnss_diag_raw_api_label),
                            active = gpsTelemetry.rawMeasurementsSupported,
                            activeLabel = stringResource(R.string.gnss_diag_status_supported),
                            inactiveLabel = stringResource(R.string.gnss_diag_status_waiting),
                            labelColor = mutedColor,
                            isDark = isDark
                        )
                        HorizontalDivider(color = insetBorder, thickness = 0.8.dp)
                        GnssDiagRow(
                            label = stringResource(R.string.gnss_diag_multipath_label),
                            value = stringResource(
                                R.string.gnss_diag_spikes_format,
                                gpsTelemetry.rejectedMultipathSpikes
                            ),
                            labelColor = mutedColor,
                            valueColor = if (gpsTelemetry.rejectedMultipathSpikes > 0) {
                                if (isDark) ReferenceAmber else Color(0xFFB45309)
                            } else {
                                titleColor
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Surface(
                    color = if (isDark) ReferenceDangerBgDark.copy(alpha = 0.55f) else colors.surfaceSubtle,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(
                        1.dp,
                        if (isDark) ReferenceBadgeBorderDark else colors.hairline
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.gnss_diag_honest_note),
                        style = TextStyle(
                            fontFamily = SoraFontFamily,
                            fontWeight = FontWeight.Normal,
                            fontSize = 11.sp,
                            lineHeight = 16.sp,
                            color = mutedColor
                        ),
                        modifier = Modifier.padding(12.dp)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isDark) ReferenceCreamFill else colors.accent,
                        contentColor = if (isDark) ReferenceCreamInk else Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("gnss_diag_close_button")
                ) {
                    Text(
                        text = stringResource(R.string.gnss_diag_close),
                        style = TextStyle(
                            fontFamily = RobotoCondensedFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            letterSpacing = 1.0.sp
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun GnssMetricTile(
    label: String,
    value: String,
    valueColor: Color,
    bg: Color,
    border: Color,
    labelColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = bg,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, border),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = TextStyle(
                    fontFamily = RobotoCondensedFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.5.sp,
                    letterSpacing = 0.6.sp,
                    color = labelColor
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                style = TextStyle(
                    fontFamily = SoraFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp,
                    fontFeatureSettings = "tnum",
                    color = valueColor
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun GnssDiagRow(
    label: String,
    value: String,
    labelColor: Color,
    valueColor: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = TextStyle(
                fontFamily = RobotoCondensedFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 11.5.sp,
                letterSpacing = 0.6.sp,
                color = labelColor
            )
        )
        Text(
            text = value,
            style = TextStyle(
                fontFamily = SoraFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp,
                fontFeatureSettings = "tnum",
                color = valueColor
            )
        )
    }
}

@Composable
private fun GnssDiagStatusRow(
    label: String,
    active: Boolean,
    activeLabel: String,
    inactiveLabel: String,
    labelColor: Color,
    isDark: Boolean
) {
    val badgeBg = when {
        active && isDark -> ReferenceEmeraldBgDark
        active -> Color(0xFFDCFCE7)
        isDark -> ReferenceAmberBgDark
        else -> Color(0xFFFEF3C7)
    }
    val badgeText = when {
        active && isDark -> ReferenceEmeraldBright
        active -> Color(0xFF15803D)
        isDark -> ReferenceAmber
        else -> Color(0xFF92400E)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = TextStyle(
                fontFamily = RobotoCondensedFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 11.5.sp,
                letterSpacing = 0.6.sp,
                color = labelColor
            )
        )
        Surface(
            color = badgeBg,
            shape = CircleShape
        ) {
            Text(
                text = if (active) activeLabel else inactiveLabel,
                style = TextStyle(
                    fontFamily = RobotoCondensedFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    letterSpacing = 0.6.sp,
                    color = badgeText
                ),
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
            )
        }
    }
}
