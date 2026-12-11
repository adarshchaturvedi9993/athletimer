package com.luckydev.athletimer.ui.screens.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.luckydev.athletimer.R
import com.luckydev.athletimer.domain.model.StopwatchSession
import com.luckydev.athletimer.ui.theme.CreamAccent
import com.luckydev.athletimer.ui.theme.CreamDivider
import com.luckydev.athletimer.ui.theme.CreamPrimaryText
import com.luckydev.athletimer.ui.theme.MaroonPrimaryText
import com.luckydev.athletimer.ui.theme.WidgetBurgundyCellBg
import com.luckydev.athletimer.ui.theme.WidgetBurgundyCellBorder
import com.luckydev.athletimer.ui.theme.WidgetBurgundyPillBg
import com.luckydev.athletimer.ui.theme.WidgetChampagneText
import com.luckydev.athletimer.ui.theme.WidgetCreamHeroGradBottom
import com.luckydev.athletimer.ui.theme.WidgetCreamHeroGradTop
import com.luckydev.athletimer.ui.theme.WidgetCrimsonGradientBottom
import com.luckydev.athletimer.ui.theme.WidgetCrimsonGradientMid
import com.luckydev.athletimer.ui.theme.WidgetCrimsonGradientTop
import com.luckydev.athletimer.ui.theme.WidgetRoseAccentBar
import com.luckydev.athletimer.ui.theme.WidgetRoseLabel
import com.luckydev.athletimer.ui.theme.WidgetRoseSubtle
import com.luckydev.athletimer.util.TimeFormatter

@Composable
internal fun TrophyBoardWidgetMiniPreview(
    best100m: StopwatchSession? = null,
    best200m: StopwatchSession? = null,
    best400m: StopwatchSession? = null,
    longestRunSession: StopwatchSession? = null,
    totalSessionCount: Int = 0,
    showCentiseconds: Boolean = true
) {
    val sessionsSubtitle = if (totalSessionCount > 0) {
        stringResource(R.string.widget_preview_recorded_sessions_format, totalSessionCount)
    } else {
        stringResource(R.string.widget_preview_no_sessions_yet)
    }
    val emptyPace = stringResource(R.string.empty_pace_placeholder)
    val pb100Text = best100m?.let { TimeFormatter.formatStopwatch(it.elapsedTimeMs, showCentiseconds) } ?: emptyPace
    val pb200Text = best200m?.let { TimeFormatter.formatStopwatch(it.elapsedTimeMs, showCentiseconds) } ?: emptyPace
    val pb400Text = best400m?.let { TimeFormatter.formatStopwatch(it.elapsedTimeMs, showCentiseconds) } ?: emptyPace
    val longestMeters = longestRunSession?.let {
        it.distanceMeters.coerceAtLeast((it.effectiveDistanceCm / 100L).toInt())
    } ?: 0
    val longestText = TimeFormatter.formatExactMeters(longestMeters)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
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
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(WidgetBurgundyPillBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.EmojiEvents,
                            contentDescription = null,
                            tint = CreamAccent,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Column {
                        Text(
                            text = stringResource(R.string.widget_preview_trophy_board_header),
                            color = WidgetChampagneText,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.2.sp
                        )
                        Text(
                            text = sessionsSubtitle,
                            color = WidgetRoseSubtle,
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.6.sp
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .height(28.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Brush.verticalGradient(listOf(WidgetCreamHeroGradTop, WidgetCreamHeroGradBottom)))
                        .padding(horizontal = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.widget_preview_action_start_run),
                        color = MaroonPrimaryText,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                MiniPbCell(label = stringResource(R.string.widget_preview_100m_pb), value = pb100Text, modifier = Modifier.weight(1f))
                MiniPbCell(label = stringResource(R.string.widget_preview_200m_pb), value = pb200Text, modifier = Modifier.weight(1f))
                MiniPbCell(label = stringResource(R.string.widget_preview_400m_pb), value = pb400Text, modifier = Modifier.weight(1f))
                MiniPbCell(
                    label = stringResource(R.string.widget_preview_longest),
                    value = longestText,
                    labelColor = WidgetChampagneText,
                    valueColor = WidgetChampagneText,
                    modifier = Modifier.weight(1.15f)
                )
            }
        }
    }
}

@Composable
private fun MiniPbCell(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    labelColor: Color = WidgetRoseLabel,
    valueColor: Color = CreamPrimaryText
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = WidgetBurgundyCellBg,
        border = BorderStroke(1.dp, WidgetBurgundyCellBorder)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)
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
                color = labelColor,
                fontSize = 7.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.5.sp,
                maxLines = 1
            )
            Text(
                text = value,
                color = valueColor,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}
