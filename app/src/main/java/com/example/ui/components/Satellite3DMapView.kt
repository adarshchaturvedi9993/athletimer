package com.example.ui.components

import android.graphics.Camera
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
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
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Terrain
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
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
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

private const val DEFAULT_DRONE_ZOOM = 20.2f
private const val MIN_MAP_ZOOM = 12.0f
private const val MAX_MAP_ZOOM = 22.8f
private const val DEFAULT_DRONE_PITCH = 42f

private fun shortestAngleDeltaDeg(fromDeg: Float, toDeg: Float): Float {
    var diff = ((toDeg - fromDeg) % 360f + 540f) % 360f - 180f
    if (diff < -180f) diff += 360f
    return diff
}

/**
 * Overhead Drone-View B&W 3D Terrain Map:
 * - Follows closely right above the runner's head with forward look-ahead pivot
 * - Splits static terrain/route Canvas from live drone reticle overlay so tiles never flicker
 * - Smooth Double-precision GPS + shortest-angle chase bearing damping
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
    initialPitchDeg: Float = DEFAULT_DRONE_PITCH,
    pitchOverrideDeg: Float? = null,
    modifier: Modifier = Modifier
) {
    var is3DMode by remember { mutableStateOf(true) }
    var followRunner by remember { mutableStateOf(true) }
    var manualZoom by remember { mutableFloatStateOf(DEFAULT_DRONE_ZOOM) }
    var manualPanLat by remember { mutableStateOf<Double?>(null) }
    var manualPanLon by remember { mutableStateOf<Double?>(null) }
    var manualBearingDeg by remember { mutableFloatStateOf(0f) }

    // Lock directly onto live head coordinate first, then latest route point
    val targetCenterLat = when {
        !followRunner && manualPanLat != null -> manualPanLat!!
        currentLat != null -> currentLat
        points.isNotEmpty() -> points.last().latitude
        mapState.centerLatitude != null -> mapState.centerLatitude
        else -> 28.6139
    }
    val targetCenterLon = when {
        !followRunner && manualPanLon != null -> manualPanLon!!
        currentLon != null -> currentLon
        points.isNotEmpty() -> points.last().longitude
        mapState.centerLongitude != null -> mapState.centerLongitude
        else -> 77.2090
    }
    val hasRealGeoFix = points.isNotEmpty() ||
        (currentLat != null && currentLon != null) ||
        (mapState.centerLatitude != null && mapState.centerLongitude != null)

    val targetBearingDeg = if (followRunner) {
        currentBearingDeg
    } else {
        manualBearingDeg
    }

    // Double-precision damped camera state so GPS ticks glide smoothly without Float quantization jitter
    var cameraLat by remember { mutableDoubleStateOf(targetCenterLat) }
    var cameraLon by remember { mutableDoubleStateOf(targetCenterLon) }
    var cameraBearingDeg by remember { mutableFloatStateOf(targetBearingDeg) }

    LaunchedEffect(targetCenterLat, targetCenterLon, targetBearingDeg, followRunner) {
        if (!followRunner) {
            cameraLat = targetCenterLat
            cameraLon = targetCenterLon
            cameraBearingDeg = targetBearingDeg
            return@LaunchedEffect
        }

        val largeJump = abs(targetCenterLat - cameraLat) > 0.004 || abs(targetCenterLon - cameraLon) > 0.004
        if (largeJump || !animationsEnabled) {
            cameraLat = targetCenterLat
            cameraLon = targetCenterLon
            cameraBearingDeg = targetBearingDeg
            return@LaunchedEffect
        }

        var lastNanos = 0L
        while (true) {
            val done = withFrameNanos { frameNanos ->
                val dtSec = if (lastNanos == 0L) 0.016f else ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0.004f, 0.05f)
                lastNanos = frameNanos
                val alphaPos = (1f - kotlin.math.exp((-8.5f * dtSec).toDouble()).toFloat()).coerceIn(0.08f, 0.45f)
                val alphaRot = (1f - kotlin.math.exp((-7.0f * dtSec).toDouble()).toFloat()).coerceIn(0.06f, 0.38f)

                val dLat = targetCenterLat - cameraLat
                val dLon = targetCenterLon - cameraLon
                val dBear = shortestAngleDeltaDeg(cameraBearingDeg, targetBearingDeg)

                val posSettled = abs(dLat) < 1.2e-7 && abs(dLon) < 1.2e-7
                val rotSettled = abs(dBear) < 0.08f

                if (posSettled && rotSettled) {
                    cameraLat = targetCenterLat
                    cameraLon = targetCenterLon
                    cameraBearingDeg = targetBearingDeg
                    true
                } else {
                    cameraLat = if (posSettled) targetCenterLat else cameraLat + dLat * alphaPos
                    cameraLon = if (posSettled) targetCenterLon else cameraLon + dLon * alphaPos
                    cameraBearingDeg = if (rotSettled) targetBearingDeg else (cameraBearingDeg + dBear * alphaRot + 360f) % 360f
                    false
                }
            }
            if (done) break
        }
    }

    val effectivePitchTarget = when {
        !is3DMode -> 0f
        pitchOverrideDeg != null -> pitchOverrideDeg.coerceIn(0f, 62f)
        else -> initialPitchDeg.coerceIn(0f, 62f)
    }
    val animatedPitch by animateFloatAsState(
        targetValue = effectivePitchTarget,
        animationSpec = tween(280, easing = FastOutSlowInEasing),
        label = "map_pitch_3d"
    )

    // Pre-allocated paints & geometry objects — zero per-frame allocations inside Canvas
    val bitmapPaint = remember {
        val desat = ColorMatrix().apply { setSaturation(0f) }
        val contrast = 1.28f
        val brightnessOffset = 8f
        val contrastMatrix = ColorMatrix(
            floatArrayOf(
                contrast, 0f, 0f, 0f, brightnessOffset,
                0f, contrast, 0f, 0f, brightnessOffset,
                0f, 0f, contrast, 0f, brightnessOffset,
                0f, 0f, 0f, 1f, 0f
            )
        )
        desat.postConcat(contrastMatrix)
        Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(desat)
        }
    }
    val terrainBasePaint = remember {
        Paint().apply {
            color = android.graphics.Color.rgb(20, 20, 22)
            style = Paint.Style.FILL
        }
    }
    val contourPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color(0xFF343438).toArgb()
            strokeWidth = 1.25f
            style = Paint.Style.STROKE
        }
    }
    val majorGridPaint = remember {
        Paint().apply {
            color = Color(0xFF27272B).toArgb()
            strokeWidth = 1.0f
            style = Paint.Style.STROKE
        }
    }
    val fineMeterGridPaint = remember {
        Paint().apply {
            color = Color(0x18FFFFFF).toArgb()
            strokeWidth = 1.0f
            style = Paint.Style.STROKE
        }
    }
    val majorMeterGridPaint = remember {
        Paint().apply {
            color = Color(0x30FFFFFF).toArgb()
            strokeWidth = 1.4f
            style = Paint.Style.STROKE
        }
    }
    val scaleTextPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color(0xE6FFFFFF).toArgb()
            textSize = 26f
            isFakeBoldText = true
        }
    }
    val tileSrcRect = remember { android.graphics.Rect() }
    val tileDstRect = remember { RectF() }
    val camera3D = remember { Camera() }
    val matrix3D = remember { Matrix() }
    val ptArray = remember { FloatArray(2) }
    val routePath = remember { Path() }
    val shadowPath = remember { Path() }

    // Overlay-only Camera/Matrix so the pulse layer never forces tile redraw
    val overlayCamera3D = remember { Camera() }
    val overlayMatrix3D = remember { Matrix() }
    val overlayPtArray = remember { FloatArray(2) }
    val conePath = remember { Path() }
    val chevronPath = remember { Path() }

    val tileRevision = mapState.tileRevision

    Box(
        modifier = modifier
            .background(Color(0xFF0E0E10))
            .then(
                if (interactiveGestures) {
                    Modifier.pointerInput(cameraLat, cameraLon, manualZoom, manualBearingDeg) {
                        detectTransformGestures { _, pan, zoomChange, rotationChange ->
                            if (zoomChange != 1f) {
                                manualZoom = (manualZoom + ln(zoomChange.toDouble()).toFloat() * 1.45f)
                                    .coerceIn(MIN_MAP_ZOOM, MAX_MAP_ZOOM)
                            }
                            if (abs(rotationChange) > 0.35f) {
                                followRunner = false
                                manualBearingDeg = ((manualBearingDeg + rotationChange) % 360f + 360f) % 360f
                            }
                            if (pan.x != 0f || pan.y != 0f) {
                                followRunner = false
                                val curLat = manualPanLat ?: cameraLat
                                val curLon = manualPanLon ?: cameraLon
                                val (px, py) = SatelliteTileMath.latLonToWorldPixel(
                                    curLat,
                                    curLon,
                                    manualZoom.toDouble()
                                )
                                val rad = Math.toRadians(manualBearingDeg.toDouble())
                                val dx = pan.x * cos(rad) + pan.y * sin(rad)
                                val dy = -pan.x * sin(rad) + pan.y * cos(rad)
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
        // Layer 1: Static / Event-Driven B&W 3D Drone Terrain + Route Canvas (ZERO continuous 60fps pulse invalidation!)
        Canvas(modifier = Modifier.fillMaxSize()) {
            @Suppress("UNUSED_EXPRESSION")
            tileRevision

            val w = size.width
            val h = size.height
            if (w <= 0f || h <= 0f) return@Canvas

            val virtualZoomInt = manualZoom.roundToInt().coerceIn(11, 22)
            // Data-friendly cap: cellular <= z15 (~90% data savings), Wi-Fi <= z17
            val maxZoomForNet = if (mapState.isDataSaverActive) 15 else 17
            val fetchZoom = virtualZoomInt.coerceAtMost(maxZoomForNet)
            val zoomDelta = virtualZoomInt - fetchZoom
            val subFactor = 1 shl zoomDelta
            val zoomScale = 2.0.pow(manualZoom.toDouble() - virtualZoomInt).toFloat()
            val pivotX = w * 0.5f
            val pivotY = if (animatedPitch > 4f) h * 0.67f else h * 0.5f
            val camZUnits = -(h.coerceAtLeast(450f) * 2.25f) / 72f

            val (centerWorldPx, centerWorldPy) = SatelliteTileMath.latLonToWorldPixel(
                cameraLat,
                cameraLon,
                virtualZoomInt.toDouble()
            )

            matrix3D.reset()
            camera3D.save()
            camera3D.setLocation(0f, 0f, camZUnits)
            camera3D.rotateX(animatedPitch)
            camera3D.rotateZ(-cameraBearingDeg)
            camera3D.getMatrix(matrix3D)
            camera3D.restore()
            matrix3D.preTranslate(-pivotX, -pivotY)
            matrix3D.postTranslate(pivotX, pivotY)

            val cosLat = cos(Math.toRadians(cameraLat)).coerceAtLeast(0.2)
            val metersPerPx = (40_075_016.686 * cosLat) / (SatelliteTileMath.TILE_SIZE * 2.0.pow(manualZoom.toDouble()))

            drawIntoCanvas { canvas ->
                val nativeCanvas = canvas.nativeCanvas
                nativeCanvas.save()
                nativeCanvas.concat(matrix3D)

                val tilePxSize = SatelliteTileMath.TILE_SIZE * zoomScale
                val coverHalfW = w * 1.40f
                val coverHalfH = h * 1.32f

                val minWorldPx = centerWorldPx - coverHalfW / zoomScale
                val maxWorldPx = centerWorldPx + coverHalfW / zoomScale
                val minWorldPy = centerWorldPy - coverHalfH / zoomScale
                val maxWorldPy = centerWorldPy + coverHalfH / zoomScale

                val minTileX = floor(minWorldPx / SatelliteTileMath.TILE_SIZE).toInt()
                val maxTileX = ceil(maxWorldPx / SatelliteTileMath.TILE_SIZE).toInt()
                val nVirtualTiles = 1 shl virtualZoomInt
                val nFetchTiles = 1 shl fetchZoom
                val minTileY = floor(minWorldPy / SatelliteTileMath.TILE_SIZE).toInt().coerceIn(0, nVirtualTiles - 1)
                val maxTileY = ceil(maxWorldPy / SatelliteTileMath.TILE_SIZE).toInt().coerceIn(0, nVirtualTiles - 1)

                for (tx in minTileX..maxTileX) {
                    val wrappedVirtX = SatelliteTileMath.wrapX(tx, virtualZoomInt)
                    val fetchX = SatelliteTileMath.wrapX(wrappedVirtX shr zoomDelta, fetchZoom)
                    val subX = wrappedVirtX and (subFactor - 1)
                    for (ty in minTileY..maxTileY) {
                        val left = pivotX + ((tx * SatelliteTileMath.TILE_SIZE - centerWorldPx) * zoomScale).toFloat()
                        val top = pivotY + ((ty * SatelliteTileMath.TILE_SIZE - centerWorldPy) * zoomScale).toFloat()
                        tileDstRect.set(left - 1.25f, top - 1.25f, left + tilePxSize + 1.25f, top + tilePxSize + 1.25f)

                        val fetchY = (ty shr zoomDelta).coerceIn(0, nFetchTiles - 1)
                        val tileResult = if (hasRealGeoFix) tileLookup(fetchZoom, fetchX, fetchY) else null
                        if (tileResult != null) {
                            if (zoomDelta == 0) {
                                nativeCanvas.drawBitmap(tileResult.bitmap, tileResult.srcRect, tileDstRect, bitmapPaint)
                            } else {
                                val subY = ty and (subFactor - 1)
                                val srcW = tileResult.srcRect.width().toFloat()
                                val srcH = tileResult.srcRect.height().toFloat()
                                val cLeft = tileResult.srcRect.left + floor((subX * srcW / subFactor).toDouble()).toInt()
                                val cTop = tileResult.srcRect.top + floor((subY * srcH / subFactor).toDouble()).toInt()
                                val cRight = (tileResult.srcRect.left + ceil(((subX + 1) * srcW / subFactor).toDouble()).toInt())
                                    .coerceAtLeast(cLeft + 1)
                                val cBottom = (tileResult.srcRect.top + ceil(((subY + 1) * srcH / subFactor).toDouble()).toInt())
                                    .coerceAtLeast(cTop + 1)
                                tileSrcRect.set(
                                    cLeft.coerceIn(0, tileResult.bitmap.width - 1),
                                    cTop.coerceIn(0, tileResult.bitmap.height - 1),
                                    cRight.coerceIn(1, tileResult.bitmap.width),
                                    cBottom.coerceIn(1, tileResult.bitmap.height)
                                )
                                nativeCanvas.drawBitmap(tileResult.bitmap, tileSrcRect, tileDstRect, bitmapPaint)
                            }
                        } else {
                            // Zero-Data Tactical Vector Topographic Cartography
                            nativeCanvas.drawRect(tileDstRect, terrainBasePaint)
                            nativeCanvas.drawRect(tileDstRect, majorGridPaint)
                            val cx = (tileDstRect.left + tileDstRect.right) * 0.5f
                            val cy = (tileDstRect.top + tileDstRect.bottom) * 0.5f
                            val rBase = tilePxSize * 0.16f
                            val shiftX = ((wrappedVirtX and 3) - 1.5f) * tilePxSize * 0.08f
                            val shiftY = ((ty and 3) - 1.5f) * tilePxSize * 0.08f
                            nativeCanvas.drawCircle(cx + shiftX, cy + shiftY, rBase, contourPaint)
                            nativeCanvas.drawCircle(cx + shiftX, cy + shiftY, rBase * 1.72f, contourPaint)
                            nativeCanvas.drawCircle(cx + shiftX, cy + shiftY, rBase * 2.45f, contourPaint)
                        }
                    }
                }

                // World-anchored 2.5m / 10m ground grid when drone is hovering low so footsteps glide smoothly across ground
                if (manualZoom >= 19.0f) {
                    val gridStepMeters = if (manualZoom >= 20.2f) 2.5 else 10.0
                    val stepWorldPx = (gridStepMeters / metersPerPx) / zoomScale
                    if (stepWorldPx in 18.0..320.0) {
                        val startGx = floor(minWorldPx / stepWorldPx).toLong()
                        val endGx = ceil(maxWorldPx / stepWorldPx).toLong()
                        val startGy = floor(minWorldPy / stepWorldPx).toLong()
                        val endGy = ceil(maxWorldPy / stepWorldPx).toLong()
                        val drawMinY = pivotY - coverHalfH
                        val drawMaxY = pivotY + coverHalfH
                        val drawMinX = pivotX - coverHalfW
                        val drawMaxX = pivotX + coverHalfW

                        if (endGx - startGx <= 120) {
                            for (gx in startGx..endGx) {
                                val sx = pivotX + ((gx * stepWorldPx - centerWorldPx) * zoomScale).toFloat()
                                val paint = if (gx % 4L == 0L) majorMeterGridPaint else fineMeterGridPaint
                                nativeCanvas.drawLine(sx, drawMinY, sx, drawMaxY, paint)
                            }
                        }
                        if (endGy - startGy <= 120) {
                            for (gy in startGy..endGy) {
                                val sy = pivotY + ((gy * stepWorldPx - centerWorldPy) * zoomScale).toFloat()
                                val paint = if (gy % 4L == 0L) majorMeterGridPaint else fineMeterGridPaint
                                nativeCanvas.drawLine(drawMinX, sy, drawMaxX, sy, paint)
                            }
                        }
                    }
                }
                nativeCanvas.restore()
            }

            // Atmospheric Drone Horizon Sky & Depth Mist for true 3D aerial drone feel
            if (animatedPitch > 6f) {
                val horizonFraction = ((animatedPitch / 62f) * 0.27f).coerceAtLeast(0.10f)
                val horizonBottomY = h * horizonFraction
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xEB07080C),
                            Color(0x8A14151C),
                            Color(0x2820222B),
                            Color.Transparent
                        ),
                        startY = 0f,
                        endY = horizonBottomY
                    )
                )
                drawLine(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color(0x38FB7185),
                            Color(0x45FFFFFF),
                            Color(0x38FB7185),
                            Color.Transparent
                        )
                    ),
                    start = Offset(0f, horizonBottomY * 0.34f),
                    end = Offset(w, horizonBottomY * 0.34f),
                    strokeWidth = 1.dp.toPx()
                )
            }

            fun projectLatLon(lat: Double, lon: Double): Offset {
                val (wx, wy) = SatelliteTileMath.latLonToWorldPixel(lat, lon, virtualZoomInt.toDouble())
                ptArray[0] = pivotX + ((wx - centerWorldPx) * zoomScale).toFloat()
                ptArray[1] = pivotY + ((wy - centerWorldPy) * zoomScale).toFloat()
                matrix3D.mapPoints(ptArray)
                return Offset(ptArray[0], ptArray[1])
            }

            // Crisp Silver-White High-Contrast Route Ribbon (glued seamlessly to live head tip)
            val lastRoutePt = points.lastOrNull()
            val appendLiveTip = lastRoutePt != null && currentLat != null && currentLon != null && run {
                val dLatM = (currentLat - lastRoutePt.latitude) * 111_320.0
                val dLonM = (currentLon - lastRoutePt.longitude) * 111_320.0 * cosLat
                val distSq = dLatM * dLatM + dLonM * dLonM
                distSq in 0.09..22_500.0
            }
            if (points.size >= 2 || (points.size == 1 && appendLiveTip)) {
                routePath.reset()
                shadowPath.reset()
                var startPt = Offset.Zero
                val shadowDrop = 3.5.dp.toPx()
                points.forEachIndexed { index, pt ->
                    val proj = projectLatLon(pt.latitude, pt.longitude)
                    if (index == 0) {
                        startPt = proj
                        routePath.moveTo(proj.x, proj.y)
                        shadowPath.moveTo(proj.x, proj.y + shadowDrop)
                    } else {
                        routePath.lineTo(proj.x, proj.y)
                        shadowPath.lineTo(proj.x, proj.y + shadowDrop)
                    }
                }
                if (appendLiveTip && currentLat != null && currentLon != null) {
                    val liveProj = projectLatLon(currentLat, currentLon)
                    routePath.lineTo(liveProj.x, liveProj.y)
                    shadowPath.lineTo(liveProj.x, liveProj.y + shadowDrop)
                }

                drawPath(
                    path = shadowPath,
                    color = Color.Black.copy(alpha = 0.72f),
                    style = Stroke(width = 8.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                drawPath(
                    path = routePath,
                    color = Color.White.copy(alpha = 0.36f),
                    style = Stroke(width = 9.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                drawPath(
                    path = routePath,
                    brush = Brush.linearGradient(
                        colors = listOf(Color(0xFFD4D4D8), Color.White, Color(0xFFF4F4F5))
                    ),
                    style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )

                drawCircle(color = Color.Black, radius = 6.dp.toPx(), center = startPt)
                drawCircle(color = Color.White, radius = 3.5.dp.toPx(), center = startPt)
            }

            // Precision Ground Scale Bar Bottom-Left (supports 2m..1000m at 3m drone altitude)
            val (scaleTargetMeters, scaleLabel) = when {
                metersPerPx * 80 > 700 -> 1000 to "1km"
                metersPerPx * 80 > 320 -> 500 to "500m"
                metersPerPx * 80 > 140 -> 200 to "200m"
                metersPerPx * 80 > 65 -> 100 to "100m"
                metersPerPx * 80 > 30 -> 50 to "50m"
                metersPerPx * 80 > 14 -> 20 to "20m"
                metersPerPx * 80 > 7 -> 10 to "10m"
                metersPerPx * 80 > 3.5 -> 5 to "5m"
                else -> 2 to "2m"
            }
            val barWidthPx = (scaleTargetMeters / metersPerPx).toFloat().coerceIn(28f, w * 0.3f)
            val barX = 12.dp.toPx()
            val barY = h - 10.dp.toPx()
            drawLine(Color.White.copy(alpha = 0.88f), Offset(barX, barY), Offset(barX + barWidthPx, barY), 2.dp.toPx())
            drawLine(Color.White.copy(alpha = 0.88f), Offset(barX, barY - 4.dp.toPx()), Offset(barX, barY), 2.dp.toPx())
            drawLine(Color.White.copy(alpha = 0.88f), Offset(barX + barWidthPx, barY - 4.dp.toPx()), Offset(barX + barWidthPx, barY), 2.dp.toPx())
            drawIntoCanvas { c ->
                scaleTextPaint.textSize = 10.sp.toPx()
                c.nativeCanvas.drawText(scaleLabel, barX, barY - 6.dp.toPx(), scaleTextPaint)
            }
        }

        // Layer 2: Slightly tilted overhead Drone Reticle + Animated Runner Figure
        val runnerLat = currentLat ?: points.lastOrNull()?.latitude
        val runnerLon = currentLon ?: points.lastOrNull()?.longitude
        if (runnerLat != null && runnerLon != null) {
            val (pulse, strideOsc) = if (isActive && animationsEnabled) {
                val pulseTransition = rememberInfiniteTransition(label = "drone_beacon_pulse")
                val anim by pulseTransition.animateFloat(
                    initialValue = 0.2f,
                    targetValue = 1f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(1050, easing = FastOutSlowInEasing),
                        repeatMode = RepeatMode.Reverse
                    ),
                    label = "drone_pulse_val"
                )
                val strideCycle by pulseTransition.animateFloat(
                    initialValue = 0f,
                    targetValue = 1f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(640, easing = LinearEasing),
                        repeatMode = RepeatMode.Restart
                    ),
                    label = "runner_stride_cycle"
                )
                anim to sin(strideCycle * 2.0 * PI).toFloat()
            } else {
                0.45f to 0f
            }

            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                if (w <= 0f || h <= 0f) return@Canvas

                val virtualZoomInt = manualZoom.roundToInt().coerceIn(11, 22)
                val zoomScale = 2.0.pow(manualZoom.toDouble() - virtualZoomInt).toFloat()
                val pivotX = w * 0.5f
                val pivotY = if (animatedPitch > 4f) h * 0.67f else h * 0.5f
                val camZUnits = -(h.coerceAtLeast(450f) * 2.25f) / 72f

                val (centerWorldPx, centerWorldPy) = SatelliteTileMath.latLonToWorldPixel(
                    cameraLat,
                    cameraLon,
                    virtualZoomInt.toDouble()
                )
                overlayMatrix3D.reset()
                overlayCamera3D.save()
                overlayCamera3D.setLocation(0f, 0f, camZUnits)
                overlayCamera3D.rotateX(animatedPitch)
                overlayCamera3D.rotateZ(-cameraBearingDeg)
                overlayCamera3D.getMatrix(overlayMatrix3D)
                overlayCamera3D.restore()
                overlayMatrix3D.preTranslate(-pivotX, -pivotY)
                overlayMatrix3D.postTranslate(pivotX, pivotY)

                val (wx, wy) = SatelliteTileMath.latLonToWorldPixel(runnerLat, runnerLon, virtualZoomInt.toDouble())
                overlayPtArray[0] = pivotX + ((wx - centerWorldPx) * zoomScale).toFloat()
                overlayPtArray[1] = pivotY + ((wy - centerWorldPy) * zoomScale).toFloat()
                overlayMatrix3D.mapPoints(overlayPtArray)
                val runnerScreen = Offset(overlayPtArray[0], overlayPtArray[1])

                val relBearingRad = Math.toRadians((currentBearingDeg - cameraBearingDeg).toDouble() - 90.0)
                val fwdX = cos(relBearingRad).toFloat()
                val fwdY = sin(relBearingRad).toFloat()
                val rightX = -fwdY
                val rightY = fwdX

                fun bodyPt(forwardDp: Float, rightDp: Float): Offset {
                    val fPx = forwardDp.dp.toPx()
                    val rPx = rightDp.dp.toPx()
                    return Offset(
                        runnerScreen.x + fwdX * fPx + rightX * rPx,
                        runnerScreen.y + fwdY * fPx + rightY * rPx
                    )
                }

                // Forward Drone Camera FOV Spotlight Cone
                val coneLen = 56.dp.toPx()
                val leftAngle = relBearingRad - 0.36
                val rightAngle = relBearingRad + 0.36
                conePath.reset()
                conePath.moveTo(runnerScreen.x, runnerScreen.y)
                conePath.lineTo(
                    runnerScreen.x + (coneLen * cos(leftAngle)).toFloat(),
                    runnerScreen.y + (coneLen * sin(leftAngle)).toFloat()
                )
                conePath.lineTo(
                    runnerScreen.x + (coneLen * cos(rightAngle)).toFloat(),
                    runnerScreen.y + (coneLen * sin(rightAngle)).toFloat()
                )
                conePath.close()
                drawPath(
                    path = conePath,
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0x38FB7185), Color.Transparent),
                        center = runnerScreen,
                        radius = coneLen
                    )
                )

                // Soft angled directional sunlight shadow below the runner
                drawCircle(
                    color = Color.Black.copy(alpha = 0.56f),
                    radius = 12.5.dp.toPx(),
                    center = Offset(runnerScreen.x + 3.5.dp.toPx(), runnerScreen.y + 7.dp.toPx())
                )

                // Pulsing drone tracking lock halo
                val pulseRadius = (if (isActive && animationsEnabled) 18.dp + (pulse * 12f).dp else 16.dp).toPx()
                drawCircle(
                    color = Color(0xFFFB7185).copy(alpha = if (isActive && animationsEnabled) 0.28f * (1.22f - pulse) else 0.14f),
                    radius = pulseRadius,
                    center = runnerScreen
                )

                // Minimal overhead drone gimbal corner ticks
                val bracketR = 18.dp.toPx()
                val arm = 4.5.dp.toPx()
                val bracketColor = Color.White.copy(alpha = 0.65f)
                val bracketStroke = 1.4.dp.toPx()
                listOf(-1f to -1f, 1f to -1f, -1f to 1f, 1f to 1f).forEach { (sx, sy) ->
                    val bx = runnerScreen.x + sx * bracketR
                    val by = runnerScreen.y + sy * bracketR
                    drawLine(bracketColor, Offset(bx, by), Offset(bx - sx * arm, by), bracketStroke)
                    drawLine(bracketColor, Offset(bx, by), Offset(bx, by - sy * arm), bracketStroke)
                }

                // Realistic Overhead Anatomical Runner: Shorts, Sculpted Singlet, Skin-toned Arms & Sneakers
                val legSwing = if (isActive) strideOsc * 7.2f else 0f
                val leftFoot = bodyPt(forwardDp = legSwing, rightDp = -2.8f)
                val rightFoot = bodyPt(forwardDp = -legSwing, rightDp = 2.8f)
                val leftHip = bodyPt(forwardDp = 0f, rightDp = -2.4f)
                val rightHip = bodyPt(forwardDp = 0f, rightDp = 2.4f)
                // Warm skin thighs & crisp running sneakers
                drawLine(Color(0xFF1A1417), leftHip, leftFoot, strokeWidth = 5.2.dp.toPx(), cap = StrokeCap.Round)
                drawLine(Color(0xFFD69570), leftHip, leftFoot, strokeWidth = 3.2.dp.toPx(), cap = StrokeCap.Round)
                drawCircle(color = Color(0xFFFCF8F2), radius = 2.2.dp.toPx(), center = leftFoot)
                drawLine(Color(0xFF1A1417), rightHip, rightFoot, strokeWidth = 5.2.dp.toPx(), cap = StrokeCap.Round)
                drawLine(Color(0xFFD69570), rightHip, rightFoot, strokeWidth = 3.2.dp.toPx(), cap = StrokeCap.Round)
                drawCircle(color = Color(0xFFFCF8F2), radius = 2.2.dp.toPx(), center = rightFoot)

                // Sculpted athletic crimson/burgundy singlet & arms swinging opposite to legs
                val leftShoulder = bodyPt(forwardDp = 1.2f, rightDp = -6.4f)
                val rightShoulder = bodyPt(forwardDp = 1.2f, rightDp = 6.4f)
                val leftHand = bodyPt(forwardDp = 1.8f - legSwing * 0.72f, rightDp = -7.4f)
                val rightHand = bodyPt(forwardDp = 1.8f + legSwing * 0.72f, rightDp = 7.4f)
                drawLine(Color(0xFF1A1417), leftShoulder, leftHand, strokeWidth = 4.6.dp.toPx(), cap = StrokeCap.Round)
                drawLine(Color(0xFFF0C1A0), leftShoulder, leftHand, strokeWidth = 2.8.dp.toPx(), cap = StrokeCap.Round)
                drawLine(Color(0xFF1A1417), rightShoulder, rightHand, strokeWidth = 4.6.dp.toPx(), cap = StrokeCap.Round)
                drawLine(Color(0xFFF0C1A0), rightShoulder, rightHand, strokeWidth = 2.8.dp.toPx(), cap = StrokeCap.Round)

                drawLine(Color(0xFF410712), leftShoulder, rightShoulder, strokeWidth = 8.dp.toPx(), cap = StrokeCap.Round)
                drawLine(Color(0xFFAF253E), leftShoulder, rightShoulder, strokeWidth = 5.5.dp.toPx(), cap = StrokeCap.Round)

                // Realistic head crown (dark athletic hair + sunlit skin rim + crisp directional nose chevron)
                val headCenter = bodyPt(forwardDp = 2.6f, rightDp = 0f)
                drawCircle(color = Color(0xFFF0C1A0), radius = 4.6.dp.toPx(), center = headCenter)
                drawCircle(color = Color(0xFF1E1515), radius = 3.6.dp.toPx(), center = headCenter)
                drawCircle(color = Color(0xFF4A3936), radius = 1.5.dp.toPx(), center = Offset(headCenter.x - 1.dp.toPx(), headCenter.y - 1.dp.toPx()))

                val tipPt = bodyPt(forwardDp = 14.5f, rightDp = 0f)
                val leftArrowPt = bodyPt(forwardDp = 9.0f, rightDp = -3.4f)
                val rightArrowPt = bodyPt(forwardDp = 9.0f, rightDp = 3.4f)
                chevronPath.reset()
                chevronPath.moveTo(tipPt.x, tipPt.y)
                chevronPath.lineTo(leftArrowPt.x, leftArrowPt.y)
                chevronPath.lineTo(rightArrowPt.x, rightArrowPt.y)
                chevronPath.close()
                drawPath(path = chevronPath, color = Color(0xFFFB7185))
            }
        }

        // Top-Left Minimal Drone Altitude + Data-Friendly Telemetry Pill
        val droneAltitudeM = (24.0 * 2.0.pow((20.5 - manualZoom).coerceIn(-1.5, 6.0))).roundToInt().coerceIn(8, 2500)
        Surface(
            color = Color(0xB809090B),
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(8.dp)
        ) {
            Text(
                text = "ALT ${droneAltitudeM}m · ${if (mapState.isDataSaverActive) "SAVER" else "LITE"} ${mapState.sessionDataText}",
                style = MaterialTheme.typography.labelSmall.copy(
                    color = Color(0xFFE4E4E7),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold
                ),
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
            )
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
                            manualZoom = DEFAULT_DRONE_ZOOM
                            is3DMode = true
                        }
                        .testTag("map_recenter_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.MyLocation,
                        contentDescription = "Recenter drone view",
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

        // Subtle Bottom-Right 3m Drone Mode Badge
        Surface(
            color = Color(0xB809090B),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(8.dp)
        ) {
            Text(
                text = if (is3DMode) "DRONE FOLLOW · ${animatedPitch.roundToInt()}°" else "DRONE · 2D",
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
    onShareClick: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val colors = LocalAthletimerColors.current
    var pitchSlider by remember { mutableFloatStateOf(DEFAULT_DRONE_PITCH) }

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
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Terrain,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(22.dp)
                        )
                        Column {
                            Text(
                                text = "DRONE CAM MAP",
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

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (onShareClick != null) {
                            Surface(
                                color = colors.accent,
                                shape = CircleShape,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(CircleShape)
                                    .clickable(onClick = onShareClick)
                                    .testTag("fullscreen_map_share_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Share,
                                    contentDescription = "Share map highlight",
                                    tint = if (colors.isDark) colors.background else Color.White,
                                    modifier = Modifier.padding(10.dp)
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
                            text = "Drone Tilt ${pitchSlider.roundToInt()}°",
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = colors.primaryText,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Slider(
                            value = pitchSlider,
                            onValueChange = { pitchSlider = it },
                            valueRange = 0f..62f,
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
