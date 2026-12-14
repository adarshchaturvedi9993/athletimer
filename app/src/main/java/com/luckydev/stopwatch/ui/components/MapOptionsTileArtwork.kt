package com.luckydev.stopwatch.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.luckydev.stopwatch.ui.theme.AthletimerTrackAccent
import com.luckydev.stopwatch.ui.theme.EmeraldSuccess
import com.luckydev.stopwatch.ui.theme.MapTileHeatAmber
import com.luckydev.stopwatch.ui.theme.MapTileHeatBlue
import com.luckydev.stopwatch.ui.theme.MapTileHeatCyan
import com.luckydev.stopwatch.ui.theme.MapTileHeatPurple
import com.luckydev.stopwatch.ui.theme.MapTileSatGreenDark
import com.luckydev.stopwatch.ui.theme.MapTileSatGreenLight
import com.luckydev.stopwatch.ui.theme.MapTileSatGreenMid
import com.luckydev.stopwatch.ui.theme.MapTileTealBg
import com.luckydev.stopwatch.ui.theme.MapTileTealRoad
import com.luckydev.stopwatch.ui.theme.MapTileTerrainCrimson
import com.luckydev.stopwatch.ui.theme.MapTileTerrainLime
import com.luckydev.stopwatch.ui.theme.MapTileTerrainOrange
import com.luckydev.stopwatch.ui.theme.MapTileWinterShadow
import com.luckydev.stopwatch.ui.theme.MapTileWinterSky
import com.luckydev.stopwatch.ui.theme.MapTileWinterSnow

private fun DrawScope.sCurvePath(w: Float, h: Float): Path = Path().apply {
    moveTo(w * 0.42f, 0f)
    cubicTo(w * 0.34f, h * 0.32f, w * 0.72f, h * 0.48f, w * 0.56f, h * 0.70f)
    cubicTo(w * 0.44f, h * 0.85f, w * 0.46f, h * 0.94f, w * 0.48f, h)
}

internal fun DrawScope.drawStandardTile() {
    val w = size.width
    val h = size.height
    drawRect(MapTileTealBg)
    val minorRoad = Path().apply {
        moveTo(0f, h * 0.36f)
        lineTo(w * 0.44f, h * 0.52f)
        lineTo(w, h * 0.74f)
    }
    drawPath(
        minorRoad,
        color = MapTileTealRoad.copy(alpha = 0.6f),
        style = Stroke(
            width = w * 0.03f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(w * 0.06f, w * 0.04f))
        )
    )
    drawLine(
        color = MapTileTealRoad,
        start = Offset(w * 0.72f, 0f),
        end = Offset(w * 0.86f, h * 0.65f),
        strokeWidth = w * 0.025f
    )
    val road = sCurvePath(w, h)
    drawPath(
        road,
        color = MapTileTealRoad,
        style = Stroke(width = w * 0.10f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    drawPath(
        road,
        color = EmeraldSuccess,
        style = Stroke(width = w * 0.038f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
}

internal fun DrawScope.drawSatelliteTile() {
    val w = size.width
    val h = size.height
    drawRect(
        brush = Brush.linearGradient(
            colors = listOf(MapTileSatGreenDark, MapTileSatGreenMid, MapTileSatGreenLight),
            start = Offset.Zero,
            end = Offset(w, h)
        )
    )
    drawCircle(MapTileSatGreenLight.copy(alpha = 0.55f), radius = w * 0.24f, center = Offset(w * 0.22f, h * 0.28f))
    drawCircle(MapTileSatGreenDark.copy(alpha = 0.72f), radius = w * 0.28f, center = Offset(w * 0.76f, h * 0.36f))
    drawCircle(MapTileSatGreenLight.copy(alpha = 0.45f), radius = w * 0.22f, center = Offset(w * 0.72f, h * 0.78f))
    val trail = sCurvePath(w, h)
    drawPath(trail, color = MapTileSatGreenDark, style = Stroke(width = w * 0.09f, cap = StrokeCap.Round))
}

internal fun DrawScope.drawHybridTile() {
    drawSatelliteTile()
    val w = size.width
    val h = size.height
    val whiteRoad = Path().apply {
        moveTo(w * 0.08f, h * 0.28f)
        lineTo(w * 0.48f, h * 0.42f)
        lineTo(w * 0.92f, h * 0.22f)
    }
    drawPath(whiteRoad, color = Color.White.copy(alpha = 0.85f), style = Stroke(width = w * 0.028f, cap = StrokeCap.Round))
    val route = sCurvePath(w, h)
    drawPath(route, color = Color.White.copy(alpha = 0.75f), style = Stroke(width = w * 0.09f, cap = StrokeCap.Round))
    drawPath(route, color = EmeraldSuccess, style = Stroke(width = w * 0.055f, cap = StrokeCap.Round))
}

internal fun DrawScope.drawWinterTile() {
    val w = size.width
    val h = size.height
    drawRect(
        brush = Brush.verticalGradient(listOf(MapTileWinterSky, MapTileWinterSnow))
    )
    val ridge = Path().apply {
        moveTo(0f, h * 0.48f)
        lineTo(w * 0.34f, h * 0.24f)
        lineTo(w * 0.68f, h * 0.38f)
        lineTo(w, h * 0.28f)
        lineTo(w, h)
        lineTo(0f, h)
        close()
    }
    drawPath(ridge, color = MapTileWinterSnow)
    val shadowSlope = Path().apply {
        moveTo(w * 0.34f, h * 0.24f)
        lineTo(w * 0.54f, h * 0.62f)
        lineTo(w * 0.20f, h * 0.68f)
        close()
    }
    drawPath(shadowSlope, color = MapTileWinterShadow.copy(alpha = 0.55f))
    val skiLine = Path().apply {
        moveTo(0f, h * 0.44f)
        lineTo(w * 0.92f, h)
    }
    drawPath(skiLine, color = Color(0xFF1E293B), style = Stroke(width = w * 0.045f, cap = StrokeCap.Round))
}

internal fun DrawScope.drawHeatmapGlobalTile() {
    val w = size.width
    val h = size.height
    drawRect(MapTileTealBg)
    val p1 = sCurvePath(w, h)
    val p2 = Path().apply {
        moveTo(0f, h * 0.62f)
        cubicTo(w * 0.38f, h * 0.55f, w * 0.64f, h * 0.32f, w, h * 0.35f)
    }
    listOf(p1, p2).forEach { p ->
        drawPath(p, color = MapTileHeatBlue.copy(alpha = 0.6f), style = Stroke(width = w * 0.16f, cap = StrokeCap.Round))
        drawPath(p, color = MapTileHeatCyan, style = Stroke(width = w * 0.08f, cap = StrokeCap.Round))
        drawPath(p, color = Color.White, style = Stroke(width = w * 0.03f, cap = StrokeCap.Round))
    }
}

internal fun DrawScope.drawHeatmapWeeklyTile() {
    val w = size.width
    val h = size.height
    drawRect(MapTileTealBg)
    val p = sCurvePath(w, h)
    drawPath(
        p,
        brush = Brush.horizontalGradient(listOf(MapTileHeatCyan, EmeraldSuccess, MapTileHeatAmber, MapTileTerrainCrimson)),
        style = Stroke(width = w * 0.24f, cap = StrokeCap.Round)
    )
    drawPath(p, color = MapTileHeatBlue.copy(alpha = 0.7f), style = Stroke(width = w * 0.12f, cap = StrokeCap.Round))
    drawPath(p, color = MapTileHeatCyan, style = Stroke(width = w * 0.045f, cap = StrokeCap.Round))
}

internal fun DrawScope.drawHeatmapNightTile() {
    val w = size.width
    val h = size.height
    drawRect(MapTileTealBg)
    val p = sCurvePath(w, h)
    drawPath(p, color = MapTileHeatAmber.copy(alpha = 0.4f), style = Stroke(width = w * 0.16f, cap = StrokeCap.Round))
    drawPath(p, color = MapTileHeatAmber, style = Stroke(width = w * 0.055f, cap = StrokeCap.Round))
}

internal fun DrawScope.drawHeatmapPersonalTile() {
    val w = size.width
    val h = size.height
    drawRect(MapTileTealBg)
    val p1 = sCurvePath(w, h)
    val p2 = Path().apply {
        moveTo(0f, h * 0.56f)
        lineTo(w * 0.52f, h * 0.45f)
        lineTo(w, h * 0.60f)
    }
    listOf(p1, p2).forEach { p ->
        drawPath(p, color = MapTileHeatPurple.copy(alpha = 0.48f), style = Stroke(width = w * 0.15f, cap = StrokeCap.Round))
        drawPath(p, color = MapTileHeatPurple, style = Stroke(width = w * 0.06f, cap = StrokeCap.Round))
        drawPath(p, color = Color.White, style = Stroke(width = w * 0.025f, cap = StrokeCap.Round))
    }
}

internal fun DrawScope.drawPoiLayerTile() {
    val w = size.width
    val h = size.height
    drawRect(Color(0xFF282D30))
    drawLine(Color(0xFF474E54), Offset(w * 0.1f, h * 0.85f), Offset(w * 0.85f, h * 0.15f), strokeWidth = w * 0.09f)
    // Teal Parking Pin
    drawCircle(Color.White, radius = w * 0.19f, center = Offset(w * 0.34f, h * 0.58f))
    drawCircle(Color(0xFF4F7C82), radius = w * 0.16f, center = Offset(w * 0.34f, h * 0.58f))
    drawLine(Color.White, Offset(w * 0.30f, h * 0.51f), Offset(w * 0.30f, h * 0.65f), strokeWidth = w * 0.045f, cap = StrokeCap.Round)
    drawArc(
        color = Color.White,
        startAngle = -90f,
        sweepAngle = 180f,
        useCenter = false,
        topLeft = Offset(w * 0.30f, h * 0.51f),
        size = Size(w * 0.09f, h * 0.08f),
        style = Stroke(width = w * 0.038f)
    )
    // Coral Cafe/POI Pin
    drawCircle(Color.White, radius = w * 0.21f, center = Offset(w * 0.68f, h * 0.38f))
    drawCircle(AthletimerTrackAccent, radius = w * 0.18f, center = Offset(w * 0.68f, h * 0.38f))
    drawLine(Color.White, Offset(w * 0.64f, h * 0.30f), Offset(w * 0.64f, h * 0.45f), strokeWidth = w * 0.032f, cap = StrokeCap.Round)
    drawLine(Color.White, Offset(w * 0.72f, h * 0.30f), Offset(w * 0.72f, h * 0.45f), strokeWidth = w * 0.032f, cap = StrokeCap.Round)
}

internal fun DrawScope.drawBikeLanesTile() {
    val w = size.width
    val h = size.height
    drawRect(MapTileTealBg)
    drawLine(
        color = MapTileTealRoad,
        start = Offset(w * 0.48f, 0f),
        end = Offset(w * 0.68f, h),
        strokeWidth = w * 0.08f
    )
    drawLine(
        color = EmeraldSuccess,
        start = Offset(0f, h * 0.68f),
        end = Offset(w * 0.76f, h * 0.22f),
        strokeWidth = w * 0.06f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = EmeraldSuccess,
        start = Offset(w * 0.68f, 0f),
        end = Offset(w * 0.24f, h),
        strokeWidth = w * 0.045f,
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(w * 0.08f, w * 0.05f))
    )
}

internal fun DrawScope.drawAspectTerrainTile() {
    val w = size.width
    val h = size.height
    drawRect(MapTileWinterSky)
    val warmPeak = Path().apply {
        moveTo(w * 0.35f, h * 0.85f)
        lineTo(w * 0.68f, h * 0.28f)
        lineTo(w, h * 0.56f)
        lineTo(w, h)
        lineTo(w * 0.25f, h)
        close()
    }
    drawPath(warmPeak, color = MapTileTerrainOrange)
    val snowPeak = Path().apply {
        moveTo(0f, h * 0.56f)
        lineTo(w * 0.28f, h * 0.22f)
        lineTo(w * 0.56f, h * 0.86f)
        lineTo(0f, h)
        close()
    }
    drawPath(snowPeak, color = MapTileWinterSnow)
    val blueShade = Path().apply {
        moveTo(w * 0.28f, h * 0.22f)
        lineTo(w * 0.56f, h * 0.86f)
        lineTo(w * 0.30f, h * 0.90f)
        close()
    }
    drawPath(blueShade, color = Color(0xFF93C5FD))
}

internal fun DrawScope.drawAvalancheTerrainTile() {
    val w = size.width
    val h = size.height
    drawRect(MapTileWinterSky)
    val base = Path().apply {
        moveTo(0f, h * 0.38f)
        lineTo(w * 0.42f, h * 0.24f)
        lineTo(w, h * 0.36f)
        lineTo(w, h)
        lineTo(0f, h)
        close()
    }
    drawPath(
        base,
        brush = Brush.verticalGradient(listOf(MapTileTerrainCrimson, MapTileHeatAmber, Color(0xFF1F2937)))
    )
    drawCircle(MapTileHeatAmber.copy(alpha = 0.72f), radius = w * 0.18f, center = Offset(w * 0.30f, h * 0.46f))
    drawCircle(MapTileTerrainCrimson.copy(alpha = 0.85f), radius = w * 0.15f, center = Offset(w * 0.70f, h * 0.52f))
}

internal fun DrawScope.drawGradientTerrainTile() {
    val w = size.width
    val h = size.height
    drawRect(MapTileWinterSky)
    val slope = Path().apply {
        moveTo(0f, h * 0.34f)
        lineTo(w * 0.50f, h * 0.20f)
        lineTo(w, h * 0.34f)
        lineTo(w, h)
        lineTo(0f, h)
        close()
    }
    drawPath(
        slope,
        brush = Brush.linearGradient(
            listOf(MapTileTerrainLime, MapTileHeatAmber, MapTileTerrainOrange, MapTileTerrainCrimson),
            start = Offset(0f, h * 0.3f),
            end = Offset(w, h)
        )
    )
    val valley = Path().apply {
        moveTo(w * 0.44f, h * 0.32f)
        lineTo(w * 0.64f, h)
        lineTo(w * 0.32f, h)
        close()
    }
    drawPath(valley, color = MapTileTerrainLime.copy(alpha = 0.75f))
}
