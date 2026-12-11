package com.luckydev.athletimer.ui.components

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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.annotation.StringRes
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.luckydev.athletimer.R
import com.luckydev.athletimer.domain.model.RoutePoint
import com.luckydev.athletimer.map.OfflineMapUiState
import com.luckydev.athletimer.map.SatelliteTileMath
import com.luckydev.athletimer.map.TileLookupResult
import com.luckydev.athletimer.ui.theme.AthletimerAmberGold
import com.luckydev.athletimer.ui.theme.AthletimerTrackAccent
import com.luckydev.athletimer.ui.theme.AthletimerTrackGlow
import com.luckydev.athletimer.ui.theme.AthletimerTrackGlowSoft
import com.luckydev.athletimer.ui.theme.BebasNeueFontFamily
import com.luckydev.athletimer.ui.theme.EmeraldSuccess
import com.luckydev.athletimer.ui.theme.LocalAthletimerColors
import com.luckydev.athletimer.ui.theme.MapAerialCross
import com.luckydev.athletimer.ui.theme.MapAerialMajor
import com.luckydev.athletimer.ui.theme.MapAerialWave
import com.luckydev.athletimer.ui.theme.MapBgAerial
import com.luckydev.athletimer.ui.theme.MapBgNoir
import com.luckydev.athletimer.ui.theme.MapBgTopo
import com.luckydev.athletimer.ui.theme.MapHudBorder
import com.luckydev.athletimer.ui.theme.MapHudChipHighlight
import com.luckydev.athletimer.ui.theme.MapHudChipOnHighlight
import com.luckydev.athletimer.ui.theme.MapHudGlassBorderSoft
import com.luckydev.athletimer.ui.theme.MapHudGlassDarkStrong
import com.luckydev.athletimer.ui.theme.MapHudOverlayDark
import com.luckydev.athletimer.ui.theme.MapHudTextPrimary
import com.luckydev.athletimer.ui.theme.MapNoirMajor
import com.luckydev.athletimer.ui.theme.MapNoirWave
import com.luckydev.athletimer.ui.theme.MapSkyEdge
import com.luckydev.athletimer.ui.theme.MapSkyMidAerial
import com.luckydev.athletimer.ui.theme.MapSkyMidNoir
import com.luckydev.athletimer.ui.theme.MapSkyMidTopo
import com.luckydev.athletimer.ui.theme.MapSkyMistNoir
import com.luckydev.athletimer.ui.theme.MapSkyMistTop
import com.luckydev.athletimer.ui.theme.MapSkyMistTopo
import com.luckydev.athletimer.ui.theme.MapTerrainAerial
import com.luckydev.athletimer.ui.theme.MapTerrainNoir
import com.luckydev.athletimer.ui.theme.MapTerrainTopo
import com.luckydev.athletimer.ui.theme.MapTopoCross
import com.luckydev.athletimer.ui.theme.MapTopoFineGrid
import com.luckydev.athletimer.ui.theme.MapTopoMajor
import com.luckydev.athletimer.ui.theme.MapTopoMajorGrid
import com.luckydev.athletimer.ui.theme.MapTopoWave
import com.luckydev.athletimer.ui.theme.MapVignetteEdge
import com.luckydev.athletimer.ui.theme.MapVignetteTop
import com.luckydev.athletimer.ui.theme.MapWhiteGridFine
import com.luckydev.athletimer.ui.theme.MapWhiteGridMajor
import com.luckydev.athletimer.util.TimeFormatter
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

private const val DEFAULT_DRONE_ZOOM = 20.2f
private const val MIN_MAP_ZOOM = 12.0f
private const val MAX_MAP_ZOOM = 22.8f
private const val DEFAULT_DRONE_PITCH = 42f

private val RouteGlowAccent = AthletimerTrackGlowSoft
private val RouteCoreAccent = AthletimerTrackAccent
private val RouteCoreHighlight = AthletimerTrackGlow
private val RouteStartEmerald = EmeraldSuccess
private val HudGlassDark = MapHudGlassDarkStrong
private val HudGlassBorder = MapHudGlassBorderSoft

enum class MapVisualStyle(@StringRes val shortLabelRes: Int, @StringRes val fullLabelRes: Int) {
    AERIAL(R.string.map_style_sat_short, R.string.map_style_sat_full),
    NOIR(R.string.map_style_dark_short, R.string.map_style_dark_full),
    TOPO(R.string.map_style_topo_short, R.string.map_style_topo_full)
}

private fun shortestAngleDeltaDeg(fromDeg: Float, toDeg: Float): Float {
    var diff = ((toDeg - fromDeg) % 360f + 540f) % 360f - 180f
    if (diff < -180f) diff += 360f
    return diff
}

private fun tileParcelHash(x: Int, y: Int): Int {
    var h = x * 73856093 xor y * 19349663
    h = (h xor (h ushr 13)) * 1274126177
    return (h xor (h ushr 16)) and 0xFF
}

/**
 * Overhead Drone-View 3D Terrain Map:
 * - Vivid color aerial satellite grading + Slate Noir + Zero-Data Topo vector looks
 * - Continuous world-space topographic contours & metric street grid (zero repeating tile circles)
 * - Athletimer crimson-rose track ribbon with white casing, directional chevrons & start pin
 * - Frosted glass HUD with rotating North compass, data-saver telemetry & accessibility touch targets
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
    visualStyleOverride: MapVisualStyle? = null,
    onVisualStyleChange: ((MapVisualStyle) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var is3DMode by remember { mutableStateOf(true) }
    var followRunner by remember { mutableStateOf(true) }
    var localStyle by remember { mutableStateOf(MapVisualStyle.AERIAL) }
    val activeStyle = visualStyleOverride ?: localStyle

    var manualZoom by remember { mutableFloatStateOf(DEFAULT_DRONE_ZOOM) }
    var manualPanLat by remember { mutableStateOf<Double?>(null) }
    var manualPanLon by remember { mutableStateOf<Double?>(null) }
    var manualBearingDeg by remember { mutableFloatStateOf(0f) }

    // Lock directly onto live head coordinate first, then latest route point
    val panLat = manualPanLat
    val panLon = manualPanLon
    val targetCenterLat = when {
        !followRunner && panLat != null -> panLat
        currentLat != null -> currentLat
        points.isNotEmpty() -> points.last().latitude
        mapState.centerLatitude != null -> mapState.centerLatitude
        else -> 28.6139
    }
    val targetCenterLon = when {
        !followRunner && panLon != null -> panLon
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

    // Pre-allocated color-graded bitmap paints (0 extra bytes over network)
    val aerialBitmapPaint = remember {
        val sat = ColorMatrix().apply { setSaturation(1.18f) }
        val contrast = 1.12f
        val lift = -4f
        val tone = ColorMatrix(
            floatArrayOf(
                contrast, 0f, 0f, 0f, lift + 4f,
                0f, contrast, 0f, 0f, lift + 2f,
                0f, 0f, contrast, 0f, lift,
                0f, 0f, 0f, 1f, 0f
            )
        )
        sat.postConcat(tone)
        Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(sat)
        }
    }
    val noirBitmapPaint = remember {
        val desat = ColorMatrix().apply { setSaturation(0.10f) }
        val contrast = 1.30f
        val shift = -10f
        val tone = ColorMatrix(
            floatArrayOf(
                contrast * 0.96f, 0f, 0f, 0f, shift,
                0f, contrast * 0.99f, 0f, 0f, shift + 2f,
                0f, 0f, contrast * 1.07f, 0f, shift + 6f,
                0f, 0f, 0f, 1f, 0f
            )
        )
        desat.postConcat(tone)
        Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(desat)
        }
    }
    val topoBitmapPaint = remember {
        val muted = ColorMatrix().apply { setSaturation(0.32f) }
        val tone = ColorMatrix(
            floatArrayOf(
                0.76f, 0f, 0f, 0f, 4f,
                0f, 0.84f, 0f, 0f, 10f,
                0f, 0f, 0.94f, 0f, 18f,
                0f, 0f, 0f, 0.62f, 0f
            )
        )
        muted.postConcat(tone)
        Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(muted)
        }
    }

    val terrainBasePaint = remember { Paint().apply { style = Paint.Style.FILL } }
    val parcelShadePaint = remember { Paint().apply { style = Paint.Style.FILL } }
    val topoWavePaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.35f
        }
    }
    val topoMajorWavePaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.0f
        }
    }
    val fineMeterGridPaint = remember {
        Paint().apply {
            strokeWidth = 1.0f
            style = Paint.Style.STROKE
        }
    }
    val majorMeterGridPaint = remember {
        Paint().apply {
            strokeWidth = 1.45f
            style = Paint.Style.STROKE
        }
    }
    val crossTickPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            strokeWidth = 1.6f
            style = Paint.Style.STROKE
        }
    }
    val scaleTextPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = MapHudTextPrimary.toArgb()
            textSize = 26f
            isFakeBoldText = true
            setShadowLayer(4f, 0f, 1f, android.graphics.Color.argb(200, 0, 0, 0))
        }
    }

    val tileSrcRect = remember { android.graphics.Rect() }
    val tileDstRect = remember { RectF() }
    val camera3D = remember { Camera() }
    val matrix3D = remember { Matrix() }
    val ptArray = remember { FloatArray(2) }
    val routePath = remember { Path() }
    val shadowPath = remember { Path() }
    val chevronRoutePath = remember { Path() }
    val topoAndroidPath = remember { android.graphics.Path() }
    val projectedPtsBuffer = remember { ArrayList<Offset>(256) }

    // Overlay-only Camera/Matrix so the pulse layer never forces tile redraw
    val overlayCamera3D = remember { Camera() }
    val overlayMatrix3D = remember { Matrix() }
    val overlayPtArray = remember { FloatArray(2) }
    val conePath = remember { Path() }
    val chevronPath = remember { Path() }

    val tileRevision = mapState.tileRevision
    val bgColor = when (activeStyle) {
        MapVisualStyle.AERIAL -> MapBgAerial
        MapVisualStyle.NOIR -> MapBgNoir
        MapVisualStyle.TOPO -> MapBgTopo
    }
    val scaleLabel1km = stringResource(R.string.map_scale_1km)
    val scaleLabel500m = stringResource(R.string.map_scale_500m)
    val scaleLabel200m = stringResource(R.string.map_scale_200m)
    val scaleLabel100m = stringResource(R.string.map_scale_100m)
    val scaleLabel50m = stringResource(R.string.map_scale_50m)
    val scaleLabel20m = stringResource(R.string.map_scale_20m)
    val scaleLabel10m = stringResource(R.string.map_scale_10m)
    val scaleLabel5m = stringResource(R.string.map_scale_5m)
    val scaleLabel2m = stringResource(R.string.map_scale_2m)

    Box(
        modifier = modifier
            .background(bgColor)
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
        // Layer 1: 3D Drone Terrain + World-Space Contours + Athletimer Route Ribbon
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

            val activeBitmapPaint = when (activeStyle) {
                MapVisualStyle.AERIAL -> aerialBitmapPaint
                MapVisualStyle.NOIR -> noirBitmapPaint
                MapVisualStyle.TOPO -> topoBitmapPaint
            }

            when (activeStyle) {
                MapVisualStyle.AERIAL -> {
                    terrainBasePaint.color = MapTerrainAerial.toArgb()
                    topoWavePaint.color = MapAerialWave.toArgb()
                    topoMajorWavePaint.color = MapAerialMajor.toArgb()
                    fineMeterGridPaint.color = MapWhiteGridFine.toArgb()
                    majorMeterGridPaint.color = MapWhiteGridMajor.toArgb()
                    crossTickPaint.color = MapAerialCross.toArgb()
                }
                MapVisualStyle.NOIR -> {
                    terrainBasePaint.color = MapTerrainNoir.toArgb()
                    topoWavePaint.color = MapNoirWave.toArgb()
                    topoMajorWavePaint.color = MapNoirMajor.toArgb()
                    fineMeterGridPaint.color = MapWhiteGridFine.toArgb()
                    majorMeterGridPaint.color = MapWhiteGridMajor.toArgb()
                    crossTickPaint.color = AthletimerTrackGlowSoft.toArgb()
                }
                MapVisualStyle.TOPO -> {
                    terrainBasePaint.color = MapTerrainTopo.toArgb()
                    topoWavePaint.color = MapTopoWave.toArgb()
                    topoMajorWavePaint.color = MapTopoMajor.toArgb()
                    fineMeterGridPaint.color = MapTopoFineGrid.toArgb()
                    majorMeterGridPaint.color = MapTopoMajorGrid.toArgb()
                    crossTickPaint.color = MapTopoCross.toArgb()
                }
            }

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

                var anyFallbackTile = activeStyle == MapVisualStyle.TOPO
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
                            if (activeStyle == MapVisualStyle.TOPO) {
                                nativeCanvas.drawRect(tileDstRect, terrainBasePaint)
                            }
                            if (zoomDelta == 0) {
                                nativeCanvas.drawBitmap(tileResult.bitmap, tileResult.srcRect, tileDstRect, activeBitmapPaint)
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
                                nativeCanvas.drawBitmap(tileResult.bitmap, tileSrcRect, tileDstRect, activeBitmapPaint)
                            }
                        } else {
                            anyFallbackTile = true
                            // Seamless world-anchored parcel base (no repeating tile circles!)
                            nativeCanvas.drawRect(tileDstRect, terrainBasePaint)
                            val parcelTint = tileParcelHash(wrappedVirtX, ty)
                            if (parcelTint < 78) {
                                parcelShadePaint.color = when (activeStyle) {
                                    MapVisualStyle.TOPO -> android.graphics.Color.argb(38, 16, 86, 98)
                                    MapVisualStyle.NOIR -> android.graphics.Color.argb(28, 34, 38, 48)
                                    MapVisualStyle.AERIAL -> android.graphics.Color.argb(32, 22, 68, 52)
                                }
                                nativeCanvas.drawRect(tileDstRect, parcelShadePaint)
                            } else if (parcelTint > 205) {
                                parcelShadePaint.color = when (activeStyle) {
                                    MapVisualStyle.TOPO -> android.graphics.Color.argb(26, 30, 58, 90)
                                    MapVisualStyle.NOIR -> android.graphics.Color.argb(22, 48, 52, 64)
                                    MapVisualStyle.AERIAL -> android.graphics.Color.argb(24, 42, 56, 74)
                                }
                                nativeCanvas.drawRect(tileDstRect, parcelShadePaint)
                            }
                        }
                    }
                }

                // Continuous World-Space Topographic Contours (when Topo mode active or offline tiles missing)
                if (anyFallbackTile) {
                    val drawMinX = pivotX - coverHalfW
                    val drawMaxX = pivotX + coverHalfW
                    val drawMinY = pivotY - coverHalfH
                    val drawMaxY = pivotY + coverHalfH
                    val contourStepWorld = 64.0
                    val startBand = floor(minWorldPy / contourStepWorld).toLong() - 2L
                    val endBand = ceil(maxWorldPy / contourStepWorld).toLong() + 2L
                    val xSampleStepWorld = ((maxWorldPx - minWorldPx) / 28.0).coerceAtLeast(16.0)

                    if (endBand - startBand <= 44) {
                        for (band in startBand..endBand) {
                            val baseWorldY = band * contourStepWorld
                            topoAndroidPath.reset()
                            var firstPt = true
                            var wx = minWorldPx
                            while (wx <= maxWorldPx + xSampleStepWorld) {
                                val phaseA = wx * 0.0115 + band * 0.72
                                val phaseB = wx * 0.029 - band * 0.45
                                val waveWorldY = baseWorldY + sin(phaseA) * 26.0 + cos(phaseB) * 11.0
                                val sx = pivotX + ((wx - centerWorldPx) * zoomScale).toFloat()
                                val sy = pivotY + ((waveWorldY - centerWorldPy) * zoomScale).toFloat()
                                if (firstPt) {
                                    topoAndroidPath.moveTo(sx, sy)
                                    firstPt = false
                                } else {
                                    topoAndroidPath.lineTo(sx, sy)
                                }
                                wx += xSampleStepWorld
                            }
                            val bandPaint = if (band % 4L == 0L) topoMajorWavePaint else topoWavePaint
                            nativeCanvas.drawPath(topoAndroidPath, bandPaint)
                        }
                    }
                    // Subtle secondary cross-ridge curves for organic elevation relief
                    val ridgeStepWorld = 160.0
                    val startRidge = floor(minWorldPx / ridgeStepWorld).toLong() - 1L
                    val endRidge = ceil(maxWorldPx / ridgeStepWorld).toLong() + 1L
                    if (endRidge - startRidge <= 24) {
                        for (ridge in startRidge..endRidge) {
                            val baseWorldX = ridge * ridgeStepWorld
                            topoAndroidPath.reset()
                            var firstPt = true
                            var wy = minWorldPy
                            val yStep = ((maxWorldPy - minWorldPy) / 22.0).coerceAtLeast(18.0)
                            while (wy <= maxWorldPy + yStep) {
                                val waveWorldX = baseWorldX + sin(wy * 0.014 + ridge * 0.85) * 22.0
                                val sx = pivotX + ((waveWorldX - centerWorldPx) * zoomScale).toFloat()
                                val sy = pivotY + ((wy - centerWorldPy) * zoomScale).toFloat()
                                if (firstPt) {
                                    topoAndroidPath.moveTo(sx, sy)
                                    firstPt = false
                                } else {
                                    topoAndroidPath.lineTo(sx, sy)
                                }
                                wy += yStep
                            }
                            nativeCanvas.drawPath(topoAndroidPath, topoWavePaint)
                        }
                    }
                    // Keep cover bounds clean
                    @Suppress("UNUSED_VARIABLE")
                    val unusedBounds = drawMinX + drawMaxX + drawMinY + drawMaxY
                }

                // World-anchored metric ground grid + major intersection crosshairs
                val showDetailedGrid = manualZoom >= 19.0f || activeStyle == MapVisualStyle.TOPO || anyFallbackTile
                if (showDetailedGrid) {
                    val gridStepMeters = when {
                        manualZoom >= 20.2f -> 5.0
                        manualZoom >= 18.2f -> 20.0
                        manualZoom >= 16.0f -> 50.0
                        else -> 200.0
                    }
                    val stepWorldPx = (gridStepMeters / metersPerPx) / zoomScale
                    if (stepWorldPx in 16.0..360.0) {
                        val startGx = floor(minWorldPx / stepWorldPx).toLong()
                        val endGx = ceil(maxWorldPx / stepWorldPx).toLong()
                        val startGy = floor(minWorldPy / stepWorldPx).toLong()
                        val endGy = ceil(maxWorldPy / stepWorldPx).toLong()
                        val drawMinY = pivotY - coverHalfH
                        val drawMaxY = pivotY + coverHalfH
                        val drawMinX = pivotX - coverHalfW
                        val drawMaxX = pivotX + coverHalfW

                        if (endGx - startGx <= 96 && endGy - startGy <= 96) {
                            for (gx in startGx..endGx) {
                                val sx = pivotX + ((gx * stepWorldPx - centerWorldPx) * zoomScale).toFloat()
                                val paint = if (gx % 4L == 0L) majorMeterGridPaint else fineMeterGridPaint
                                nativeCanvas.drawLine(sx, drawMinY, sx, drawMaxY, paint)
                            }
                            for (gy in startGy..endGy) {
                                val sy = pivotY + ((gy * stepWorldPx - centerWorldPy) * zoomScale).toFloat()
                                val paint = if (gy % 4L == 0L) majorMeterGridPaint else fineMeterGridPaint
                                nativeCanvas.drawLine(drawMinX, sy, drawMaxX, sy, paint)
                            }
                            val crossArm = 5.5f
                            for (gx in startGx..endGx) {
                                if (gx % 4L != 0L) continue
                                val sx = pivotX + ((gx * stepWorldPx - centerWorldPx) * zoomScale).toFloat()
                                for (gy in startGy..endGy) {
                                    if (gy % 4L != 0L) continue
                                    val sy = pivotY + ((gy * stepWorldPx - centerWorldPy) * zoomScale).toFloat()
                                    nativeCanvas.drawLine(sx - crossArm, sy, sx + crossArm, sy, crossTickPaint)
                                    nativeCanvas.drawLine(sx, sy - crossArm, sx, sy + crossArm, crossTickPaint)
                                }
                            }
                        }
                    }
                }
                nativeCanvas.restore()
            }

            // Atmospheric Drone Horizon Sky & Depth Mist for true 3D aerial drone feel
            if (animatedPitch > 6f) {
                val horizonFraction = ((animatedPitch / 62f) * 0.28f).coerceAtLeast(0.11f)
                val horizonBottomY = h * horizonFraction
                val skyTop = when (activeStyle) {
                    MapVisualStyle.TOPO -> MapSkyMistTopo
                    MapVisualStyle.NOIR -> MapSkyMistNoir
                    MapVisualStyle.AERIAL -> MapSkyMistTop
                }
                val skyMid = when (activeStyle) {
                    MapVisualStyle.TOPO -> MapSkyMidTopo
                    MapVisualStyle.NOIR -> MapSkyMidNoir
                    MapVisualStyle.AERIAL -> MapSkyMidAerial
                }
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(skyTop, skyMid, MapSkyEdge, Color.Transparent),
                        startY = 0f,
                        endY = horizonBottomY
                    )
                )
                drawLine(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            RouteGlowAccent,
                            Color.White.copy(alpha = 0.33f),
                            RouteGlowAccent,
                            Color.Transparent
                        )
                    ),
                    start = Offset(0f, horizonBottomY * 0.34f),
                    end = Offset(w, horizonBottomY * 0.34f),
                    strokeWidth = 1.2.dp.toPx()
                )
            }

            // Subtle peripheral depth vignette so HUD controls pop over bright satellite imagery
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(MapVignetteTop, Color.Transparent, Color.Transparent, MapVignetteEdge)
                )
            )

            fun projectLatLon(lat: Double, lon: Double): Offset {
                val (wx, wy) = SatelliteTileMath.latLonToWorldPixel(lat, lon, virtualZoomInt.toDouble())
                ptArray[0] = pivotX + ((wx - centerWorldPx) * zoomScale).toFloat()
                ptArray[1] = pivotY + ((wy - centerWorldPy) * zoomScale).toFloat()
                matrix3D.mapPoints(ptArray)
                return Offset(ptArray[0], ptArray[1])
            }

            // Athletimer Track Ribbon + White Casing + Directional Chevrons + Emerald Start Pin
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
                projectedPtsBuffer.clear()
                var startPt = Offset.Zero
                val shadowDrop = 3.5.dp.toPx()

                points.forEachIndexed { index, pt ->
                    val proj = projectLatLon(pt.latitude, pt.longitude)
                    projectedPtsBuffer.add(proj)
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
                    projectedPtsBuffer.add(liveProj)
                    routePath.lineTo(liveProj.x, liveProj.y)
                    shadowPath.lineTo(liveProj.x, liveProj.y + shadowDrop)
                }

                // Ground drop shadow
                drawPath(
                    path = shadowPath,
                    color = Color.Black.copy(alpha = 0.65f),
                    style = Stroke(width = 9.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                // Warm crimson outer aura
                drawPath(
                    path = routePath,
                    color = RouteGlowAccent,
                    style = Stroke(width = 12.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                // Crisp high-contrast outer white halo so track pops over both green parks & dark slate
                drawPath(
                    path = routePath,
                    color = Color.White.copy(alpha = 0.88f),
                    style = Stroke(width = 6.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                // Signature crimson -> rose inner core
                drawPath(
                    path = routePath,
                    brush = Brush.linearGradient(
                        colors = listOf(RouteCoreAccent, RouteCoreHighlight, RouteCoreAccent)
                    ),
                    style = Stroke(width = 3.9.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )

                // Directional chevrons spaced smoothly along the route (~72dp intervals)
                val chevronSpacingPx = 72.dp.toPx()
                val chevLen = 3.4.dp.toPx()
                var distAccum = 28.dp.toPx()
                for (i in 1 until projectedPtsBuffer.size) {
                    val a = projectedPtsBuffer[i - 1]
                    val b = projectedPtsBuffer[i]
                    val segLen = hypot(b.x - a.x, b.y - a.y)
                    if (segLen < 8f) continue
                    distAccum += segLen
                    if (distAccum >= chevronSpacingPx &&
                        a.x in -40f..(w + 40f) && a.y in -40f..(h + 40f)
                    ) {
                        distAccum = 0f
                        val mx = (a.x + b.x) * 0.5f
                        val my = (a.y + b.y) * 0.5f
                        val ang = atan2((b.y - a.y).toDouble(), (b.x - a.x).toDouble())
                        val backLeft = ang + 2.45
                        val backRight = ang - 2.45
                        chevronRoutePath.reset()
                        chevronRoutePath.moveTo(
                            mx + (chevLen * 0.85f * cos(ang)).toFloat(),
                            my + (chevLen * 0.85f * sin(ang)).toFloat()
                        )
                        chevronRoutePath.lineTo(
                            mx + (chevLen * cos(backLeft)).toFloat(),
                            my + (chevLen * sin(backLeft)).toFloat()
                        )
                        chevronRoutePath.moveTo(
                            mx + (chevLen * 0.85f * cos(ang)).toFloat(),
                            my + (chevLen * 0.85f * sin(ang)).toFloat()
                        )
                        chevronRoutePath.lineTo(
                            mx + (chevLen * cos(backRight)).toFloat(),
                            my + (chevLen * sin(backRight)).toFloat()
                        )
                        drawPath(
                            path = chevronRoutePath,
                            color = Color.White.copy(alpha = 0.92f),
                            style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                    }
                }

                // Emerald Start Marker with crisp dark shadow & white ring
                drawCircle(color = Color.Black.copy(alpha = 0.55f), radius = 7.5.dp.toPx(), center = Offset(startPt.x, startPt.y + 1.5.dp.toPx()))
                drawCircle(color = Color.White, radius = 6.2.dp.toPx(), center = startPt)
                drawCircle(color = RouteStartEmerald, radius = 4.2.dp.toPx(), center = startPt)
            }

            // Precision Ground Scale Bar Bottom-Left inside subtle glass backing
            val (scaleTargetMeters, scaleLabel) = when {
                metersPerPx * 80 > 700 -> 1000 to scaleLabel1km
                metersPerPx * 80 > 320 -> 500 to scaleLabel500m
                metersPerPx * 80 > 140 -> 200 to scaleLabel200m
                metersPerPx * 80 > 65 -> 100 to scaleLabel100m
                metersPerPx * 80 > 30 -> 50 to scaleLabel50m
                metersPerPx * 80 > 14 -> 20 to scaleLabel20m
                metersPerPx * 80 > 7 -> 10 to scaleLabel10m
                metersPerPx * 80 > 3.5 -> 5 to scaleLabel5m
                else -> 2 to scaleLabel2m
            }
            val barWidthPx = (scaleTargetMeters / metersPerPx).toFloat().coerceIn(28f, w * 0.3f)
            val barX = 14.dp.toPx()
            val barY = h - 12.dp.toPx()
            drawRoundRect(
                color = MapHudOverlayDark,
                topLeft = Offset(barX - 6.dp.toPx(), barY - 19.dp.toPx()),
                size = Size(barWidthPx + 12.dp.toPx(), 24.dp.toPx()),
                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
            )
            drawLine(Color.White.copy(alpha = 0.92f), Offset(barX, barY), Offset(barX + barWidthPx, barY), 2.dp.toPx())
            drawLine(Color.White.copy(alpha = 0.92f), Offset(barX, barY - 4.dp.toPx()), Offset(barX, barY), 2.dp.toPx())
            drawLine(Color.White.copy(alpha = 0.92f), Offset(barX + barWidthPx, barY - 4.dp.toPx()), Offset(barX + barWidthPx, barY), 2.dp.toPx())
            drawIntoCanvas { c ->
                scaleTextPaint.textSize = 10.sp.toPx()
                c.nativeCanvas.drawText(scaleLabel, barX, barY - 6.dp.toPx(), scaleTextPaint)
            }
        }

        // Layer 2: Overhead Drone Reticle + Animated Realistic Runner Figure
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

                // Forward Drone Camera FOV Spotlight Cone harmonized with Athletimer crimson accent
                val coneLen = 60.dp.toPx()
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
                        colors = listOf(RouteGlowAccent, RouteCoreHighlight.copy(alpha = 0.10f), Color.Transparent),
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
                    color = RouteCoreAccent.copy(alpha = if (isActive && animationsEnabled) 0.32f * (1.22f - pulse) else 0.16f),
                    radius = pulseRadius,
                    center = runnerScreen
                )
                drawCircle(
                    color = Color.White.copy(alpha = if (isActive) 0.35f else 0.22f),
                    radius = 14.dp.toPx(),
                    center = runnerScreen,
                    style = Stroke(width = 1.dp.toPx())
                )

                // Minimal overhead drone gimbal corner ticks
                val bracketR = 19.dp.toPx()
                val arm = 4.5.dp.toPx()
                val bracketColor = Color.White.copy(alpha = 0.78f)
                val bracketStroke = 1.5.dp.toPx()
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
                drawLine(Color(0xFF1A1417), leftHip, leftFoot, strokeWidth = 5.2.dp.toPx(), cap = StrokeCap.Round)
                drawLine(Color(0xFFD69570), leftHip, leftFoot, strokeWidth = 3.2.dp.toPx(), cap = StrokeCap.Round)
                drawCircle(color = Color(0xFFFCF8F2), radius = 2.2.dp.toPx(), center = leftFoot)
                drawLine(Color(0xFF1A1417), rightHip, rightFoot, strokeWidth = 5.2.dp.toPx(), cap = StrokeCap.Round)
                drawLine(Color(0xFFD69570), rightHip, rightFoot, strokeWidth = 3.2.dp.toPx(), cap = StrokeCap.Round)
                drawCircle(color = Color(0xFFFCF8F2), radius = 2.2.dp.toPx(), center = rightFoot)

                val leftShoulder = bodyPt(forwardDp = 1.2f, rightDp = -6.4f)
                val rightShoulder = bodyPt(forwardDp = 1.2f, rightDp = 6.4f)
                val leftHand = bodyPt(forwardDp = 1.8f - legSwing * 0.72f, rightDp = -7.4f)
                val rightHand = bodyPt(forwardDp = 1.8f + legSwing * 0.72f, rightDp = 7.4f)
                drawLine(Color(0xFF1A1417), leftShoulder, leftHand, strokeWidth = 4.6.dp.toPx(), cap = StrokeCap.Round)
                drawLine(Color(0xFFF0C1A0), leftShoulder, leftHand, strokeWidth = 2.8.dp.toPx(), cap = StrokeCap.Round)
                drawLine(Color(0xFF1A1417), rightShoulder, rightHand, strokeWidth = 4.6.dp.toPx(), cap = StrokeCap.Round)
                drawLine(Color(0xFFF0C1A0), rightShoulder, rightHand, strokeWidth = 2.8.dp.toPx(), cap = StrokeCap.Round)

                drawLine(Color(0xFF3E0A04), leftShoulder, rightShoulder, strokeWidth = 8.2.dp.toPx(), cap = StrokeCap.Round)
                drawLine(RouteCoreAccent, leftShoulder, rightShoulder, strokeWidth = 5.5.dp.toPx(), cap = StrokeCap.Round)

                val headCenter = bodyPt(forwardDp = 2.6f, rightDp = 0f)
                drawCircle(color = Color(0xFFF0C1A0), radius = 4.6.dp.toPx(), center = headCenter)
                drawCircle(color = Color(0xFF1E1515), radius = 3.6.dp.toPx(), center = headCenter)
                drawCircle(color = Color(0xFF4A3936), radius = 1.5.dp.toPx(), center = Offset(headCenter.x - 1.dp.toPx(), headCenter.y - 1.dp.toPx()))

                val tipPt = bodyPt(forwardDp = 15.0f, rightDp = 0f)
                val leftArrowPt = bodyPt(forwardDp = 9.2f, rightDp = -3.6f)
                val rightArrowPt = bodyPt(forwardDp = 9.2f, rightDp = 3.6f)
                chevronPath.reset()
                chevronPath.moveTo(tipPt.x, tipPt.y)
                chevronPath.lineTo(leftArrowPt.x, leftArrowPt.y)
                chevronPath.lineTo(rightArrowPt.x, rightArrowPt.y)
                chevronPath.close()
                drawPath(path = chevronPath, color = RouteCoreAccent)
                drawPath(path = chevronPath, color = Color.White.copy(alpha = 0.8f), style = Stroke(width = 0.8.dp.toPx()))
            }
        }

        // Top-Left Glassmorphic Telemetry Pill (Altitude + Data-Saver Byte Counter)
        val droneAltitudeM = (24.0 * 2.0.pow((20.5 - manualZoom).coerceIn(-1.5, 6.0))).roundToInt().coerceIn(8, 2500)
        Surface(
            color = HudGlassDark,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, HudGlassBorder),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(8.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(if (hasRealGeoFix) RouteStartEmerald else AthletimerAmberGold)
                )
                val netModeLabel = stringResource(
                    if (mapState.isDataSaverActive) R.string.map_hud_alt_saver else R.string.map_hud_alt_lite
                )
                Text(
                    text = stringResource(R.string.map_hud_alt_format, droneAltitudeM, netModeLabel, mapState.sessionDataText),
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = MapHudTextPrimary,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
        }

        // Top-Right Pro Drone Controls: Compass + Map Look + 3D/2D + Recenter + Expand
        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(horizontal = 4.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(0.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CompassNorthBadge(
                bearingDeg = cameraBearingDeg,
                onClick = {
                    followRunner = false
                    manualBearingDeg = 0f
                }
            )
            MapHudChip(
                label = stringResource(activeStyle.shortLabelRes),
                highlighted = activeStyle == MapVisualStyle.TOPO,
                onClick = {
                    val entries = MapVisualStyle.entries
                    val next = entries[(entries.indexOf(activeStyle) + 1) % entries.size]
                    if (onVisualStyleChange != null) {
                        onVisualStyleChange(next)
                    } else {
                        localStyle = next
                    }
                },
                testTag = "map_style_toggle_button"
            )
            MapHudChip(
                label = stringResource(if (is3DMode) R.string.map_hud_3d else R.string.map_hud_2d),
                highlighted = is3DMode,
                onClick = { is3DMode = !is3DMode },
                testTag = "map_toggle_3d_button"
            )
            if (!followRunner || !compactHud) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .clickable {
                            followRunner = true
                            manualPanLat = null
                            manualPanLon = null
                            manualZoom = DEFAULT_DRONE_ZOOM
                            is3DMode = true
                        }
                        .testTag("map_recenter_button")
                ) {
                    Surface(
                        color = if (followRunner) RouteCoreAccent else HudGlassDark,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, if (followRunner) Color.White.copy(alpha = 0.7f) else HudGlassBorder)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MyLocation,
                            contentDescription = stringResource(R.string.map_hud_recenter_desc),
                            tint = Color.White,
                            modifier = Modifier
                                .padding(horizontal = 7.dp, vertical = 5.dp)
                                .size(14.dp)
                        )
                    }
                }
            }
            if (onExpandClick != null) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .clickable(onClick = onExpandClick)
                        .testTag("map_expand_button")
                ) {
                    Surface(
                        color = HudGlassDark,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, HudGlassBorder)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Fullscreen,
                            contentDescription = stringResource(R.string.map_hud_expand_desc),
                            tint = Color.White,
                            modifier = Modifier
                                .padding(horizontal = 7.dp, vertical = 5.dp)
                                .size(14.dp)
                        )
                    }
                }
            }
        }

        // Bottom-Right Drone Mode & Pitch Badge
        Surface(
            color = HudGlassDark,
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, HudGlassBorder),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(8.dp)
        ) {
            Text(
                text = when {
                    !followRunner -> stringResource(R.string.map_hud_free_pan_format, animatedPitch.roundToInt())
                    is3DMode -> stringResource(R.string.map_hud_drone_deg_format, animatedPitch.roundToInt())
                    else -> stringResource(R.string.map_hud_drone_2d)
                },
                style = MaterialTheme.typography.labelSmall.copy(
                    color = MapHudTextPrimary,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold
                ),
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
private fun CompassNorthBadge(
    bearingDeg: Float,
    onClick: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .testTag("map_compass_button")
    ) {
        Surface(
            color = HudGlassDark,
            shape = CircleShape,
            border = BorderStroke(1.dp, HudGlassBorder),
            modifier = Modifier.size(28.dp)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val c = Offset(size.width * 0.5f, size.height * 0.5f)
                val r = size.minDimension * 0.34f
                rotate(degrees = -bearingDeg, pivot = c) {
                    // Red North needle tip
                    val northPath = Path().apply {
                        moveTo(c.x, c.y - r)
                        lineTo(c.x - 2.6.dp.toPx(), c.y + 0.5.dp.toPx())
                        lineTo(c.x + 2.6.dp.toPx(), c.y + 0.5.dp.toPx())
                        close()
                    }
                    drawPath(northPath, color = RouteCoreAccent)
                    // White South needle tip
                    val southPath = Path().apply {
                        moveTo(c.x, c.y + r)
                        lineTo(c.x - 2.4.dp.toPx(), c.y - 0.5.dp.toPx())
                        lineTo(c.x + 2.4.dp.toPx(), c.y - 0.5.dp.toPx())
                        close()
                    }
                    drawPath(southPath, color = Color.White.copy(alpha = 0.65f))
                }
                drawCircle(color = Color.White, radius = 1.4.dp.toPx(), center = c)
            }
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
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Surface(
            color = if (highlighted) MapHudChipHighlight else HudGlassDark,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, if (highlighted) Color.White else HudGlassBorder)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    color = if (highlighted) MapHudChipOnHighlight else Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                ),
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
            )
        }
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
    var selectedStyle by remember { mutableStateOf(MapVisualStyle.AERIAL) }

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
                            tint = RouteCoreAccent,
                            modifier = Modifier.size(22.dp)
                        )
                        Column {
                            Text(
                                text = stringResource(R.string.map_hud_drone_title),
                                style = TextStyle(
                                    fontFamily = BebasNeueFontFamily,
                                    fontSize = 22.sp,
                                    letterSpacing = 1.3.sp,
                                    color = colors.primaryText
                                )
                            )
                            Text(
                                text = stringResource(
                                    R.string.three_part_dot_format,
                                    TimeFormatter.formatCentimeterDistance(exactDistanceCm),
                                    stringResource(
                                        R.string.pace_per_km_spaced_format,
                                        TimeFormatter.formatPace(avgPaceSecPerKm)
                                    ),
                                    mapState.sessionDataText
                                ),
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
                                color = RouteCoreAccent,
                                shape = CircleShape,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(CircleShape)
                                    .clickable(onClick = onShareClick)
                                    .testTag("fullscreen_map_share_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Share,
                                    contentDescription = stringResource(R.string.map_hud_share_desc),
                                    tint = Color.White,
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
                                contentDescription = stringResource(R.string.map_hud_close_desc),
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
                        visualStyleOverride = selectedStyle,
                        onVisualStyleChange = { selectedStyle = it },
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = colors.cardBackground,
                    border = BorderStroke(1.dp, colors.divider)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Layers,
                                contentDescription = null,
                                tint = RouteCoreAccent,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = stringResource(R.string.map_hud_look_label),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = colors.primaryText,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            Spacer(modifier = Modifier.weight(1f))
                            MapVisualStyle.entries.forEach { style ->
                                val selected = selectedStyle == style
                                Surface(
                                    color = if (selected) RouteCoreAccent else colors.secondaryBackground,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, if (selected) RouteCoreAccent else colors.divider),
                                    modifier = Modifier
                                        .height(34.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { selectedStyle = style }
                                        .testTag("fullscreen_style_${style.name.lowercase()}")
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 10.dp)
                                    ) {
                                        Text(
                                            text = stringResource(style.fullLabelRes),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                color = if (selected) Color.White else colors.primaryText,
                                                fontWeight = FontWeight.Bold
                                            )
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.map_hud_tilt_format, pitchSlider.roundToInt()),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = colors.primaryText,
                                    fontWeight = FontWeight.Bold
                                ),
                                modifier = Modifier.width(64.dp)
                            )
                            Slider(
                                value = pitchSlider,
                                onValueChange = { pitchSlider = it },
                                valueRange = 0f..62f,
                                colors = SliderDefaults.colors(
                                    thumbColor = RouteCoreAccent,
                                    activeTrackColor = RouteCoreAccent
                                ),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}
