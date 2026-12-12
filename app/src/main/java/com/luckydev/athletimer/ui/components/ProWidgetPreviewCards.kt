package com.luckydev.athletimer.ui.components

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.luckydev.athletimer.R
import com.luckydev.athletimer.ui.theme.BebasNeueFontFamily
import com.luckydev.athletimer.ui.theme.CreamDivider
import com.luckydev.athletimer.ui.theme.CreamPrimaryText
import com.luckydev.athletimer.ui.theme.MaroonAccent
import com.luckydev.athletimer.ui.theme.MaroonPrimary
import com.luckydev.athletimer.ui.theme.MaroonPrimaryText
import com.luckydev.athletimer.ui.theme.WidgetBurgundyActionStroke
import com.luckydev.athletimer.ui.theme.WidgetBurgundyBgBottom
import com.luckydev.athletimer.ui.theme.WidgetBurgundyBgMid
import com.luckydev.athletimer.ui.theme.WidgetBurgundyBgTop
import com.luckydev.athletimer.ui.theme.WidgetBurgundyBorder
import com.luckydev.athletimer.ui.theme.WidgetBurgundyCellBg
import com.luckydev.athletimer.ui.theme.WidgetBurgundyCellBorder
import com.luckydev.athletimer.ui.theme.WidgetBurgundyTrackBg
import com.luckydev.athletimer.ui.theme.WidgetChampagneText
import com.luckydev.athletimer.ui.theme.WidgetCreamCardBottom
import com.luckydev.athletimer.ui.theme.WidgetCreamCardMid
import com.luckydev.athletimer.ui.theme.WidgetCreamCardTop
import com.luckydev.athletimer.ui.theme.WidgetCreamDayIdleBg
import com.luckydev.athletimer.ui.theme.WidgetCreamHeroGradBottom
import com.luckydev.athletimer.ui.theme.WidgetCreamHeroGradTop
import com.luckydev.athletimer.ui.theme.WidgetCreamPillBg
import com.luckydev.athletimer.ui.theme.WidgetCreamPillBorder
import com.luckydev.athletimer.ui.theme.WidgetCreamSecondaryText
import com.luckydev.athletimer.ui.theme.WidgetCreamTrackBg
import com.luckydev.athletimer.ui.theme.WidgetCrimsonGradientBottom
import com.luckydev.athletimer.ui.theme.WidgetCrimsonGradientMid
import com.luckydev.athletimer.ui.theme.WidgetCrimsonGradientTop
import com.luckydev.athletimer.ui.theme.WidgetRoseAccentBar
import com.luckydev.athletimer.ui.theme.WidgetRoseLabel
import com.luckydev.athletimer.ui.theme.WidgetRoseMuted
import com.luckydev.athletimer.ui.theme.WidgetRoseSubtle

@Composable
internal fun CompactTelemetryMiniPreview(
    title: String,
    badge: String,
    eyebrow: String,
    value: String,
    subtitle: String,
    progress: Float,
    footer: String
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, WidgetBurgundyBorder),
        color = Color.Transparent
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(WidgetBurgundyBgTop, WidgetBurgundyBgMid, WidgetBurgundyBgBottom)
                    )
                )
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = title,
                    color = CreamPrimaryText,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaroonPrimary,
                    border = BorderStroke(1.dp, WidgetBurgundyActionStroke)
                ) {
                    Text(
                        text = badge,
                        color = WidgetChampagneText,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = WidgetBurgundyCellBg,
                border = BorderStroke(1.dp, WidgetBurgundyCellBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = eyebrow,
                            color = WidgetRoseLabel,
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.1.sp
                        )
                        Text(
                            text = subtitle,
                            color = WidgetRoseMuted,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    Text(
                        text = value,
                        style = TextStyle(
                            fontFamily = BebasNeueFontFamily,
                            fontSize = 26.sp,
                            letterSpacing = 1.2.sp,
                            color = WidgetChampagneText
                        )
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(50))
                    .background(WidgetBurgundyTrackBg)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress.coerceIn(0f, 1f))
                        .height(5.dp)
                        .clip(RoundedCornerShape(50))
                        .background(WidgetRoseAccentBar)
                )
            }

            Text(
                text = footer,
                color = WidgetRoseSubtle,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.6.sp
            )
        }
    }
}

@Composable
internal fun WideCreamWidgetMiniPreview(
    title: String,
    subtitle: String,
    heroValue: String,
    heroTarget: String,
    badge: String,
    progressFraction: Float,
    actionText: String,
    secondaryActionText: String? = null,
    showDays: Boolean = true,
    activeDays: BooleanArray = booleanArrayOf(),
    footerText: String? = null
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.5.dp, MaroonAccent),
        color = Color.Transparent
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(WidgetCreamCardTop, WidgetCreamCardMid, WidgetCreamCardBottom)
                    )
                )
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        color = MaroonAccent,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.1.sp
                    )
                    Text(
                        text = subtitle,
                        color = WidgetCreamSecondaryText,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (secondaryActionText != null) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = WidgetCreamPillBg,
                            border = BorderStroke(1.dp, WidgetCreamPillBorder)
                        ) {
                            Text(
                                text = secondaryActionText,
                                color = MaroonAccent,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaroonAccent
                    ) {
                        Text(
                            text = actionText,
                            color = CreamPrimaryText,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom
            ) {
                Text(
                    text = heroValue,
                    color = MaroonPrimaryText,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = heroTarget,
                    color = WidgetCreamSecondaryText,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaroonPrimary
                ) {
                    Text(
                        text = badge,
                        color = CreamPrimaryText,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(50))
                    .background(WidgetCreamTrackBg)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progressFraction.coerceIn(0f, 1f))
                        .height(5.dp)
                        .clip(RoundedCornerShape(50))
                        .background(MaroonPrimary)
                )
            }

            if (showDays) {
                val letters = listOf(
                    stringResource(R.string.widget_preview_day_label_0),
                    stringResource(R.string.widget_preview_day_label_1),
                    stringResource(R.string.widget_preview_day_label_2),
                    stringResource(R.string.widget_preview_day_label_3),
                    stringResource(R.string.widget_preview_day_label_4),
                    stringResource(R.string.widget_preview_day_label_5),
                    stringResource(R.string.widget_preview_day_label_6)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    letters.forEachIndexed { idx, letter ->
                        val active = activeDays.getOrNull(idx) == true
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(20.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (active) MaroonPrimary else WidgetCreamDayIdleBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = letter,
                                color = if (active) CreamPrimaryText else WidgetCreamSecondaryText,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            } else if (footerText != null) {
                Text(
                    text = footerText,
                    color = WidgetCreamSecondaryText,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
internal fun FourCellMaroonMiniPreview(
    title: String,
    subtitle: String,
    ctaText: String,
    cells: List<Triple<String, String, String>>
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, CreamDivider),
        color = Color.Transparent
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(WidgetCrimsonGradientTop, WidgetCrimsonGradientMid, WidgetCrimsonGradientBottom)
                    )
                )
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        color = WidgetChampagneText,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.1.sp
                    )
                    Text(
                        text = subtitle,
                        color = WidgetRoseSubtle,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp
                    )
                }
                Box(
                    modifier = Modifier
                        .height(26.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Brush.verticalGradient(listOf(WidgetCreamHeroGradTop, WidgetCreamHeroGradBottom)))
                        .padding(horizontal = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = ctaText,
                        color = MaroonPrimaryText,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                cells.forEachIndexed { idx, (label, value, sub) ->
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(11.dp),
                        color = WidgetBurgundyCellBg,
                        border = BorderStroke(1.dp, WidgetBurgundyCellBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 7.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(14.dp)
                                    .height(2.dp)
                                    .clip(RoundedCornerShape(1.dp))
                                    .background(WidgetRoseAccentBar)
                            )
                            Text(
                                text = label,
                                color = if (idx == cells.lastIndex) WidgetChampagneText else WidgetRoseLabel,
                                fontSize = 7.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                            Text(
                                text = value,
                                color = if (idx == cells.lastIndex) WidgetChampagneText else CreamPrimaryText,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                            Text(
                                text = sub,
                                color = WidgetRoseMuted,
                                fontSize = 7.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}
