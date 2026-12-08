package com.example.ui.components

import android.graphics.Camera
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Terrain
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.domain.model.RoutePoint
import com.example.map.OfflineMapUiState
import com.example.map.SatelliteTileMath
import com.example.map.TileLookupResult
import com.example.ui.theme.BebasNeueFontFamily
import com.example.ui.theme.LocalAthletimerColors
import com.example.util.TimeFormatter
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ceil
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Monochrome Black & White 3D Terrain Map with smooth 3D camera pitch, route trace,
 * live runner heading beacon, and minimalist pro controls (zero noisy download banners).
 */
@Composable
fun Satellite3DMapView(
    points: List<RoutePoint>,
    currentLat: Double?,
    currentLon: Double?,
    currentBearingDeg: Float,
    isActive: Boolean,
    animationsEnabled: Boolean,
    mapState: OfflineMapUiState,
    tileLookup: (z: Int, x: Int, y: Int) -> TileLookupResult?,
    @Suppress("UNUSED_PARAMETER") onDownload10Km: () -> Unit = {},
    @Suppress("UNUSED_PARAMETER") onCancelDownload: (() -> Unit)? = null,
    interactiveGestures: Boolean = true,
    onExpandClick: (() -> Unit)? = null,
    compactHud: Boolean = false,
    initialPitchDeg: Float = 48f,
    pitchOverrideDeg: Float? = null,
    modifier: Modifier = Modifier
) {
    var is3DMode by remember { mutableStateOf(true) }
    var followRunner by remember { mutableStateOf(true) }
    var manualZoom by remember { mutableFloatStateOf(15.6f) }
    var manualPanLat by remember { mutableStateOf<Double?>(null) }
    var manualPanLon by remember { mutableStateOf<Double?>(null) }
    var manualBearingDeg by remember { mutableFloatStateOf(0f) }

    val targetCenterLat = when {
        !followRunner && manualPanLat != null -> manualPanLat!!
        points.isNotEmpty() -> points.last().latitude
        currentLat != null -> currentLat
        mapState.centerLatitude != null -> mapState.centerLatitude
        else -> 28.6139
    }
    val targetCenterLon = when {
        !followRunner && manualPanLon != null -> manualPanLon!!
        points.isNotEmpty() -> points.last().longitude
        currentLon != null -> currentLon
        mapState.centerLongitude != null -> mapState.centerLongitude
        else -> 77.2090
    }
    val hasRealGeoFix = points.isNotEmpty() ||
        (currentLat != null && currentLon != null) ||
        (mapState.centerLatitude != null && mapState.centerLongitude != null)

    val effectivePitchTarget = when {
        !is3DMode -> 0f
        pitchOverrideDeg != null -> pitchOverrideDeg.coerceIn(0f, 65f)
        else -> initialPitchDeg.coerceIn(0f, 65f)
    }
    val animatedPitch by animateFloatAsState(
        targetValue = effectivePitchTarget,
        animationSpec = tween(320, easing = FastOutSlowInEasing),
        label = "map_pitch_3d"
    )

    val effectiveBearing = if (followRunner && isActive && currentBearingDeg != 0f) {
        currentBearingDeg
    } else {
        manualBearingDeg
    }

    val pulseTransition = rememberInfiniteTransition(label = "runner_3d_pulse")
    val pulse by pulseTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1050, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_value"
    )

    // Pure Black & White crisp terrain contrast filter
    val bitmapPaint = remember {
        val desat = ColorMatrix().apply { setSaturation(0f) }
        val contrast = 1.26f
        val brightnessOffset = -18f
        val contrastMatrix = ColorMatrix(
            floatArrayOf(
                contrast, 0f, 0f, 0f, brightnessOffset,
                0f, contrast, 0f, 0f, brightnessOffset,
                0f, 0f, contrast, 0f, brightnessOffset,
                0f, 0f, 0f, 1f, 0f
            )
        )
        desat.postConcat(contrastMatrix)
        Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(desat)
        }
    }
    val camera3D = remember { Camera() }
    val matrix3D = remember { Matrix() }

    val tileRevision = mapState.tileRevision

    Box(
        modifier = modifier
            .background(Color(0xFF0E0E10))
            .then(
                if (interactiveGestures) {
                    Modifier.pointerInput(targetCenterLat, targetCenterLon, manualZoom) {
                        detectTransformGestures { _, pan, zoomChange, rotationChange ->
                            if (zoomChange != 1f) {
                                manualZoom = (manualZoom + kotlin.math.ln(zoomChange.toDouble()).toFloat() * 1.45f)
                                    .coerceIn(11.2f, 17.6f)
                            }
                            if (kotlin.math.abs(rotationChange) > 0.2f) {
                                manualBearingDeg = (manualBearingDeg + rotationChange) % 360f
                            }
                            if (pan.x != 0f || pan.y != 0f) {
                                followRunner = false
                                val curLat = manualPanLat ?: targetCenterLat
                                val curLon = manualPanLon ?: targetCenterLon
                                val (px, py) = SatelliteTileMath.latLonToWorldPixel(
                                    curLat,
                                    curLon,
                                    manualZoom.toDouble()
                                )
                                val rad = Math.toRadians(manualBearingDeg.toDouble())
                                val dx = pan.x * cos(rad) + pan.y * kotlin.math.sin(rad)
                                val dy = -pan.x * kotlin.math.sin(rad) + pan.y * cos(rad)
                                val pitchGain = if (is3DMode) 1.35 else 1.0
                                val (nextLat, nextLon) = SatelliteTileMath.worldPixelToLatLon(
                                    px - dx,
                                    py - dy * pitchGain,
                                    manualZoom.toDouble()
                                )
                                manualPanLat = nextLat
                                manualPanLon = nextLon
                            }
                        }
                    }
                } else {
                    Modifier
                }
            )
            .testTag("satellite_3d_map_view")
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            @Suppress("UNUSED_EXPRESSION")
            tileRevision

            val w = size.width
            val h = size.height
            if (w <= 0f || h <= 0f) return@Canvas

            val zoomInt = manualZoom.roundToInt().coerceIn(11, 17)
            val zoomScale = 2.0.pow(manualZoom.toDouble() - zoomInt).toFloat()
            val pivotX = w * 0.5f
            val pivotY = if (animatedPitch > 4f) h * 0.62f else h * 0.5f

            val (centerWorldPx, centerWorldPy) = SatelliteTileMath.latLonToWorldPixel(
                targetCenterLat,
                targetCenterLon,
                zoomInt.toDouble()
            )

            matrix3D.reset()
            camera3D.save()
            camera3D.setLocation(0f, 0f, -18f)
            camera3D.rotateX(animatedPitch)
            camera3D.rotateZ(-effectiveBearing)
            camera3D.getMatrix(matrix3D)
            camera3D.restore()
            matrix3D.preTranslate(-pivotX, -pivotY)
            matrix3D.postTranslate(pivotX, pivotY)

            // Draw tilted monochrome B&W terrain tiles & topographic contour fallback
            drawIntoCanvas { canvas ->
                val nativeCanvas = canvas.nativeCanvas
                nativeCanvas.save()
                nativeCanvas.concat(matrix3D)

                val tilePxSize = SatelliteTileMath.TILE_SIZE * zoomScale
                val coverHalfW = w * 1.45f
                val coverHalfH = h * 1.85f

                val minWorldPx = centerWorldPx - coverHalfW / zoomScale
                val maxWorldPx = centerWorldPx + coverHalfW / zoomScale
                val minWorldPy = centerWorldPy - coverHalfH / zoomScale
                val maxWorldPy = centerWorldPy + coverHalfH / zoomScale

                val minTileX = floor(minWorldPx / SatelliteTileMath.TILE_SIZE).toInt()
                val maxTileX = ceil(maxWorldPx / SatelliteTileMath.TILE_SIZE).toInt()
                val nTiles = 1 shl zoomInt
                val minTileY = floor(minWorldPy / SatelliteTileMath.TILE_SIZE).toInt().coerceIn(0, nTiles - 1)
                val maxTileY = ceil(maxWorldPy / SatelliteTileMath.TILE_SIZE).toInt().coerceIn(0, nTiles - 1)

                val terrainBasePaint = Paint().apply {
                    color = android.graphics.Color.rgb(20, 20, 22)
                    style = Paint.Style.FILL
                }
                val contourPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color(0xFF343438).toArgb()
                    strokeWidth = 1.25f
                    style = Paint.Style.STROKE
                }
                val majorGridPaint = Paint().apply {
                    color = Color(0xFF27272B).toArgb()
                    strokeWidth = 1.0f
                    style = Paint.Style.STROKE
                }

                for (tx in minTileX..maxTileX) {
                    val wrappedX = SatelliteTileMath.wrapX(tx, zoomInt)
                    for (ty in minTileY..maxTileY) {
                        val left = pivotX + ((tx * SatelliteTileMath.TILE_SIZE - centerWorldPx) * zoomScale).toFloat()
                        val top = pivotY + ((ty * SatelliteTileMath.TILE_SIZE - centerWorldPy) * zoomScale).toFloat()
                        val dst = RectF(left - 0.5f, top - 0.5f, left + tilePxSize + 0.5f, top + tilePxSize + 0.5f)

                        val tileResult = if (hasRealGeoFix) tileLookup(zoomInt, wrappedX, ty) else null
                        if (tileResult != null) {
                            nativeCanvas.drawBitmap(tileResult.bitmap, tileResult.srcRect, dst, bitmapPaint)
                        } else {
                            // Monochrome B&W topographic contour vector pattern
                            nativeCanvas.drawRect(dst, terrainBasePaint)
                            nativeCanvas.drawRect(dst, majorGridPaint)
                            val cx = (dst.left + dst.right) * 0.5f
                            val cy = (dst.top + dst.bottom) * 0.5f
                            val rBase = tilePxSize * 0.17f
                            val shiftX = ((wrappedX and 3) - 1.5f) * tilePxSize * 0.08f
                            val shiftY = ((ty and 3) - 1.5f) * tilePxSize * 0.08f
                            nativeCanvas.drawCircle(cx + shiftX, cy + shiftY, rBase, contourPaint)
                            nativeCanvas.drawCircle(cx + shiftX, cy + shiftY, rBase * 1.75f, contourPaint)
                            nativeCanvas.drawCircle(cx + shiftX, cy + shiftY, rBase * 2.55f, majorGridPaint)
                        }
                    }
                }
                nativeCanvas.restore()
            }

            // Atmospheric charcoal horizon gradient for 3D perspective depth
            if (animatedPitch > 8f) {
                val horizonFraction = (animatedPitch / 65f) * 0.30f
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xD909090B),
                            Color(0x55121214),
                            Color.Transparent
                        ),
                        startY = 0f,
                        endY = h * horizonFraction.coerceAtLeast(0.10f)
                    )
                )
            }

            val ptArray = FloatArray(2)
            fun projectLatLon(lat: Double, lon: Double): Offset {
                val (wx, wy) = SatelliteTileMath.latLonToWorldPixel(lat, lon, zoomInt.toDouble())
                ptArray[0] = pivotX + ((wx - centerWorldPx) * zoomScale).toFloat()
                ptArray[1] = pivotY + ((wy - centerWorldPy) * zoomScale).toFloat()
                matrix3D.mapPoints(ptArray)
                return Offset(ptArray[0], ptArray[1])
            }

            // Crisp Monochrome White/Silver High-Contrast Route Ribbon
            if (points.size >= 2) {
                val screenPoints = points.map { pt -> projectLatLon(pt.latitude, pt.longitude) }
                val routePath = Path()
                val shadowPath = Path()
                screenPoints.forEachIndexed { index, pt ->
                    val shPt = Offset(pt.x, pt.y + 3.dp.toPx())
                    if (index == 0) {
                        routePath.moveTo(pt.x, pt.y)
                        shadowPath.moveTo(shPt.x, shPt.y)
                    } else {
                        routePath.lineTo(pt.x, pt.y)
                        shadowPath.lineTo(shPt.x, shPt.y)
                    }
                }

                drawPath(
                    path = shadowPath,
                    color = Color.Black.copy(alpha = 0.72f),
                    style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                drawPath(
                    path = routePath,
                    color = Color.White.copy(alpha = 0.35f),
                    style = Stroke(width = 7.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                drawPath(
                    path = routePath,
                    brush = Brush.linearGradient(
                        colors = listOf(Color(0xFFD4D4D8), Color.White, Color(0xFFF4F4F5))
                    ),
                    style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )

                val startPt = screenPoints.first()
                drawCircle(color = Color.Black, radius = 6.dp.toPx(), center = startPt)
                drawCircle(color = Color.White, radius = 3.5.dp.toPx(), center = startPt)
            }

            // High-Contrast Runner Beacon on Monochrome Terrain
            val runnerLat = points.lastOrNull()?.latitude ?: currentLat
            val runnerLon = points.lastOrNull()?.longitude ?: currentLon
            if (runnerLat != null && runnerLon != null) {
                val runnerScreen = projectLatLon(runnerLat, runnerLon)
                val pulseRadius = (if (isActive && animationsEnabled) 14.dp + (pulse * 12f).dp else 13.dp).toPx()

                val relBearingRad = Math.toRadians((currentBearingDeg - effectiveBearing).toDouble() - 90.0)
                val coneLen = 24.dp.toPx()
                val leftAngle = relBearingRad - 0.42
                val rightAngle = relBearingRad + 0.42
                val conePath = Path().apply {
                    moveTo(runnerScreen.x, runnerScreen.y)
                    lineTo(
                        runnerScreen.x + (coneLen * cos(leftAngle)).toFloat(),
                        runnerScreen.y + (coneLen * kotlin.math.sin(leftAngle)).toFloat()
                    )
                    lineTo(
                        runnerScreen.x + (coneLen * cos(rightAngle)).toFloat(),
                        runnerScreen.y + (coneLen * kotlin.math.sin(rightAngle)).toFloat()
                    )
                    close()
                }
                drawPath(
                    path = conePath,
                    color = Color.White.copy(alpha = 0.28f)
                )

                drawCircle(
                    color = Color.White.copy(alpha = if (isActive && animationsEnabled) 0.36f * (1.2f - pulse) else 0.22f),
                    radius = pulseRadius,
                    center = runnerScreen
                )
                drawCircle(color = Color(0xFF09090B), radius = 7.5.dp.toPx(), center = runnerScreen)
                drawCircle(color = Color.White, radius = 4.8.dp.toPx(), center = runnerScreen)
            }

            // Minimal Scale Bar Bottom-Left
            val cosLat = cos(Math.toRadians(targetCenterLat)).coerceAtLeast(0.2)
            val metersPerPx = (40_075_016.686 * cosLat) / (SatelliteTileMath.TILE_SIZE * 2.0.pow(manualZoom.toDouble()))
            val scaleTargetMeters = when {
                metersPerPx * 80 > 800 -> 1000
                metersPerPx * 80 > 350 -> 500
                metersPerPx * 80 > 150 -> 200
                else -> 100
            }
            val barWidthPx = (scaleTargetMeters / metersPerPx).toFloat().coerceIn(28f, w * 0.3f)
            val barX = 12.dp.toPx()
            val barY = h - 12.dp.toPx()
            drawLine(Color.White.copy(alpha = 0.85f), Offset(barX, barY), Offset(barX + barWidthPx, barY), 2.dp.toPx())
            drawLine(Color.White.copy(alpha = 0.85f), Offset(barX, barY - 4.dp.toPx()), Offset(barX, barY), 2.dp.toPx())
            drawLine(Color.White.copy(alpha = 0.85f), Offset(barX + barWidthPx, barY - 4.dp.toPx()), Offset(barX + barWidthPx, barY), 2.dp.toPx())
        }

        // Top-Right Minimal Pro Controls Only: 3D/2D + Recenter + Expand
        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MapHudChip(
                label = if (is3DMode) "3D" else "2D",
                highlighted = is3DMode,
                onClick = { is3DMode = !is3DMode },
                testTag = "map_toggle_3d_button"
            )
            if (!followRunner || !compactHud) {
                Surface(
                    color = Color(0xCC111113),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, if (followRunner) Color.White else Color.White.copy(alpha = 0.25f)),
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            followRunner = true
                            manualPanLat = null
                            manualPanLon = null
                            manualBearingDeg = 0f
                        }
                        .testTag("map_recenter_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.MyLocation,
                        contentDescription = "Recenter map",
                        tint = Color.White,
                        modifier = Modifier
                            .padding(horizontal = 7.dp, vertical = 5.dp)
                            .size(14.dp)
                    )
                }
            }
            if (onExpandClick != null) {
                Surface(
                    color = Color(0xCC111113),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onExpandClick)
                        .testTag("map_expand_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Fullscreen,
                        contentDescription = "Expand terrain map",
                        tint = Color.White,
                        modifier = Modifier
                            .padding(horizontal = 7.dp, vertical = 5.dp)
                            .size(14.dp)
                    )
                }
            }
        }

        // Subtle Bottom-Right Terrain Mode Badge
        Surface(
            color = Color(0xB809090B),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(8.dp)
        ) {
            Text(
                text = if (is3DMode) "TERRAIN 3D" else "TERRAIN 2D",
                style = MaterialTheme.typography.labelSmall.copy(
                    color = Color(0xFFE4E4E7),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold
                ),
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
            )
        }
    }
}

@Composable
private fun MapHudChip(
    label: String,
    highlighted: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        color = if (highlighted) Color(0xEEFAFAFA) else Color(0xCC111113),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, if (highlighted) Color.White else Color.White.copy(alpha = 0.28f)),
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                color = if (highlighted) Color(0xFF09090B) else Color.White,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            ),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
        )
    }
}

@Composable
fun FullScreenSatelliteMapDialog(
    points: List<RoutePoint>,
    currentLat: Double?,
    currentLon: Double?,
    currentBearingDeg: Float,
    exactDistanceCm: Long,
    avgPaceSecPerKm: Int,
    isActive: Boolean,
    animationsEnabled: Boolean,
    mapState: OfflineMapUiState,
    tileLookup: (z: Int, x: Int, y: Int) -> TileLookupResult?,
    @Suppress("UNUSED_PARAMETER") onDownload10Km: () -> Unit = {},
    @Suppress("UNUSED_PARAMETER") onCancelDownload: () -> Unit = {},
    @Suppress("UNUSED_PARAMETER") onClearCache: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val colors = LocalAthletimerColors.current
    var pitchSlider by remember { mutableFloatStateOf(48f) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = colors.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Terrain,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(22.dp)
                        )
                        Column {
                            Text(
                                text = "TERRAIN ROUTE MAP",
                                style = TextStyle(
                                    fontFamily = BebasNeueFontFamily,
                                    fontSize = 22.sp,
                                    letterSpacing = 1.3.sp,
                                    color = colors.primaryText
                                )
                            )
                            Text(
                                text = "${TimeFormatter.formatCentimeterDistance(exactDistanceCm)} · ${
                                    TimeFormatter.formatPace(avgPaceSecPerKm)
                                } /km",
                                style = MaterialTheme.typography.labelSmall.copy(color = colors.secondaryText),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Surface(
                        color = colors.cardBackground,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, colors.divider),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .clickable(onClick = onDismiss)
                            .testTag("close_fullscreen_map_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Close map",
                            tint = colors.primaryText,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(RoundedCornerShape(18.dp))
                ) {
                    Satellite3DMapView(
                        points = points,
                        currentLat = currentLat,
                        currentLon = currentLon,
                        currentBearingDeg = currentBearingDeg,
                        isActive = isActive,
                        animationsEnabled = animationsEnabled,
                        mapState = mapState,
                        tileLookup = tileLookup,
                        interactiveGestures = true,
                        onExpandClick = null,
                        compactHud = false,
                        pitchOverrideDeg = pitchSlider,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = colors.cardBackground,
                    border = BorderStroke(1.dp, colors.divider)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Layers,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Terrain Tilt ${pitchSlider.roundToInt()}°",
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = colors.primaryText,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Slider(
                            value = pitchSlider,
                            onValueChange = { pitchSlider = it },
                            valueRange = 0f..65f,
                            colors = SliderDefaults.colors(
                                thumbColor = colors.accent,
                                activeTrackColor = colors.accent
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}
