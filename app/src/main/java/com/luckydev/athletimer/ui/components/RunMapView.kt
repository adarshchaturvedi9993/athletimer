package com.luckydev.athletimer.ui.components

import android.content.ComponentCallbacks2
import android.content.res.Configuration
import android.os.Bundle
import android.view.Gravity
import androidx.annotation.StringRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.OpenInFull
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.luckydev.athletimer.R
import com.luckydev.athletimer.config.FeatureFlags
import com.luckydev.athletimer.domain.model.RoutePoint
import com.luckydev.athletimer.map.MapDownloadStatus
import com.luckydev.athletimer.map.MapLibreInitializer
import com.luckydev.athletimer.map.MapStyleProvider
import com.luckydev.athletimer.map.OfflineMapUiState
import com.luckydev.athletimer.ui.theme.AthletimerTrackAccent
import com.luckydev.athletimer.ui.theme.BebasNeueFontFamily
import com.luckydev.athletimer.ui.theme.EmeraldSuccess
import com.luckydev.athletimer.ui.theme.LocalAthletimerColors
import com.luckydev.athletimer.ui.theme.MapHudChipHighlight
import com.luckydev.athletimer.ui.theme.MapHudChipOnHighlight
import com.luckydev.athletimer.ui.theme.MapHudGlassBorderSoft
import com.luckydev.athletimer.ui.theme.MapHudGlassDarkStrong
import com.luckydev.athletimer.util.TimeFormatter
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.style.expressions.Expression.eq
import org.maplibre.android.style.expressions.Expression.get
import org.maplibre.android.style.expressions.Expression.literal
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory.circleColor
import org.maplibre.android.style.layers.PropertyFactory.circleRadius
import org.maplibre.android.style.layers.PropertyFactory.circleStrokeColor
import org.maplibre.android.style.layers.PropertyFactory.circleStrokeWidth
import org.maplibre.android.style.layers.PropertyFactory.lineBlur
import org.maplibre.android.style.layers.PropertyFactory.lineCap
import org.maplibre.android.style.layers.PropertyFactory.lineColor
import org.maplibre.android.style.layers.PropertyFactory.lineJoin
import org.maplibre.android.style.layers.PropertyFactory.lineWidth
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.LineString
import org.maplibre.geojson.Point
import kotlin.math.roundToInt

private const val DEFAULT_DRONE_ZOOM = 16.4
private const val DEFAULT_DRONE_PITCH = 46f
private const val MIN_PITCH_DEG = 0f
private const val MAX_PITCH_DEG = 60f

private const val ROUTE_SOURCE_ID = "athletimer-route-source"
private const val ROUTE_GLOW_LAYER_ID = "athletimer-route-glow-layer"
private const val ROUTE_CASING_LAYER_ID = "athletimer-route-casing-layer"
private const val ROUTE_CORE_LAYER_ID = "athletimer-route-core-layer"

private const val MARKERS_SOURCE_ID = "athletimer-markers-source"
private const val START_MARKER_LAYER_ID = "athletimer-start-marker-layer"
private const val RUNNER_MARKER_LAYER_ID = "athletimer-runner-marker-layer"

private val RouteCoreAccent = AthletimerTrackAccent
private val HudGlassDark = MapHudGlassDarkStrong
private val HudGlassBorder = MapHudGlassBorderSoft

enum class MapVisualStyle(
    @StringRes val shortLabelRes: Int,
    @StringRes val fullLabelRes: Int
) {
    AUTO(R.string.map_style_auto_short, R.string.map_style_auto_full),
    DARK(R.string.map_style_dark_short, R.string.map_style_dark_full),
    MINIMAL(R.string.map_style_minimal_short, R.string.map_style_minimal_full);

    fun resolveStyleUrl(isDarkTheme: Boolean): String = when (this) {
        AUTO -> MapStyleProvider.defaultStyleUrl(isDarkTheme)
        DARK -> MapStyleProvider.DARK_STYLE_URL
        MINIMAL -> MapStyleProvider.POSITRON_STYLE_URL
    }

    fun isDarkLook(isDarkTheme: Boolean): Boolean = when (this) {
        AUTO -> isDarkTheme
        DARK -> true
        MINIMAL -> false
    }
}

private class MapViewLifecycleBridge {
    var mapView: MapView? = null
    var mapLibreMap: MapLibreMap? = null
    var loadedStyleUri: String? = null
    var styleReady: Boolean = false
    var isStarted: Boolean = false
    var isResumed: Boolean = false
    var isDestroyed: Boolean = false

    fun dispatchStart() {
        val mv = mapView ?: return
        if (!isDestroyed && !isStarted) {
            mv.onStart()
            isStarted = true
        }
    }

    fun dispatchResume() {
        val mv = mapView ?: return
        if (!isDestroyed) {
            if (!isStarted) {
                mv.onStart()
                isStarted = true
            }
            if (!isResumed) {
                mv.onResume()
                isResumed = true
            }
        }
    }

    fun dispatchPause() {
        val mv = mapView ?: return
        if (!isDestroyed && isResumed) {
            mv.onPause()
            isResumed = false
        }
    }

    fun dispatchStop() {
        val mv = mapView ?: return
        if (!isDestroyed) {
            if (isResumed) {
                mv.onPause()
                isResumed = false
            }
            if (isStarted) {
                mv.onStop()
                isStarted = false
            }
        }
    }

    fun dispatchDestroy(savedState: Bundle? = null) {
        val mv = mapView ?: return
        if (!isDestroyed) {
            if (savedState != null) {
                runCatching { mv.onSaveInstanceState(savedState) }
            }
            if (isResumed) {
                mv.onPause()
                isResumed = false
            }
            if (isStarted) {
                mv.onStop()
                isStarted = false
            }
            mv.onDestroy()
            isDestroyed = true
        }
        mapLibreMap = null
        mapView = null
        styleReady = false
    }
}

@Composable
fun RunMapView(
    points: List<RoutePoint>,
    currentLat: Double?,
    currentLon: Double?,
    currentBearingDeg: Float,
    isActive: Boolean,
    animationsEnabled: Boolean,
    mapState: OfflineMapUiState,
    @Suppress("UNUSED_PARAMETER") onDownloadMap: () -> Unit = {},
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
    val context = LocalContext.current
    val colors = LocalAthletimerColors.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var is3DMode by remember { mutableStateOf(FeatureFlags.enable3DMapView) }
    var followRunner by remember { mutableStateOf(true) }
    var localStyle by remember { mutableStateOf(MapVisualStyle.AUTO) }
    val activeStyle = visualStyleOverride ?: localStyle

    val styleUrl = remember(activeStyle, colors.isDark) {
        activeStyle.resolveStyleUrl(colors.isDark)
    }
    val useDarkCasing = remember(activeStyle, colors.isDark) {
        activeStyle.isDarkLook(colors.isDark)
    }

    val effectivePitch = (
        if (!FeatureFlags.enable3DMapView) 0f
        else (pitchOverrideDeg ?: if (is3DMode) initialPitchDeg else 0f)
    ).coerceIn(MIN_PITCH_DEG, MAX_PITCH_DEG)
    val animatedPitch by animateFloatAsState(
        targetValue = effectivePitch,
        animationSpec = tween(if (animationsEnabled) 260 else 0),
        label = "run_map_pitch"
    )

    val targetLat = currentLat
        ?: points.lastOrNull()?.latitude
        ?: mapState.centerLatitude
        ?: 28.6139
    val targetLon = currentLon
        ?: points.lastOrNull()?.longitude
        ?: mapState.centerLongitude
        ?: 77.2090
    val hasRealGeoFix = points.isNotEmpty() ||
        (currentLat != null && currentLon != null) ||
        (mapState.centerLatitude != null && mapState.centerLongitude != null)

    var cameraBearingDeg by remember { mutableFloatStateOf(currentBearingDeg) }
    LaunchedEffect(currentBearingDeg, followRunner) {
        if (followRunner) {
            cameraBearingDeg = currentBearingDeg
        }
    }

    val mapLibreReady = remember { MapLibreInitializer.ensureInitialized(context) }
    val bridge = remember { MapViewLifecycleBridge() }
    val savedMapState = rememberSaveable { Bundle() }
    var mapReadyTick by remember { mutableStateOf(0) }

    // Wire full Activity/Fragment lifecycle & low-memory callbacks for MapLibre MapView
    DisposableEffect(lifecycleOwner, mapLibreReady) {
        if (!mapLibreReady) {
            onDispose { }
        } else {
            val observer = LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_START -> bridge.dispatchStart()
                    Lifecycle.Event.ON_RESUME -> bridge.dispatchResume()
                    Lifecycle.Event.ON_PAUSE -> {
                        bridge.mapView?.let { mv ->
                            runCatching { mv.onSaveInstanceState(savedMapState) }
                        }
                        bridge.dispatchPause()
                    }
                    Lifecycle.Event.ON_STOP -> {
                        bridge.mapView?.let { mv ->
                            runCatching { mv.onSaveInstanceState(savedMapState) }
                        }
                        bridge.dispatchStop()
                    }
                    Lifecycle.Event.ON_DESTROY -> bridge.dispatchDestroy(savedMapState)
                    else -> Unit
                }
            }
            val memoryCallback = object : ComponentCallbacks2 {
                override fun onConfigurationChanged(newConfig: Configuration) = Unit
                override fun onLowMemory() {
                    bridge.mapView?.onLowMemory()
                }
                override fun onTrimMemory(level: Int) {
                    if (level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW) {
                        bridge.mapView?.onLowMemory()
                    }
                }
            }
            val appCtx = context.applicationContext
            lifecycleOwner.lifecycle.addObserver(observer)
            appCtx.registerComponentCallbacks(memoryCallback)

            when (lifecycleOwner.lifecycle.currentState) {
                Lifecycle.State.STARTED -> bridge.dispatchStart()
                Lifecycle.State.RESUMED -> bridge.dispatchResume()
                else -> Unit
            }

            onDispose {
                appCtx.unregisterComponentCallbacks(memoryCallback)
                lifecycleOwner.lifecycle.removeObserver(observer)
                bridge.dispatchDestroy(savedMapState)
            }
        }
    }

    // Apply style changes safely whenever theme/style toggles
    LaunchedEffect(styleUrl, mapReadyTick) {
        val map = bridge.mapLibreMap ?: return@LaunchedEffect
        if (bridge.loadedStyleUri == styleUrl && bridge.styleReady) return@LaunchedEffect
        bridge.loadedStyleUri = styleUrl
        bridge.styleReady = false
        map.setStyle(Style.Builder().fromUri(styleUrl)) { style ->
            bridge.styleReady = true
            ensureRouteAndMarkerLayers(style, useDarkCasing)
            updateRouteAndMarkerData(
                style = style,
                points = points,
                currentLat = currentLat,
                currentLon = currentLon
            )
        }
    }

    // Update GeoJSON route & markers smoothly when telemetry updates
    LaunchedEffect(points, currentLat, currentLon, useDarkCasing, mapReadyTick) {
        val map = bridge.mapLibreMap ?: return@LaunchedEffect
        val style = map.style
        if (style != null && style.isFullyLoaded) {
            ensureRouteAndMarkerLayers(style, useDarkCasing)
            updateRouteAndMarkerData(
                style = style,
                points = points,
                currentLat = currentLat,
                currentLon = currentLon
            )
        }
    }

    // Update camera to follow runner with pitch & bearing
    LaunchedEffect(
        targetLat,
        targetLon,
        cameraBearingDeg,
        animatedPitch,
        followRunner,
        hasRealGeoFix,
        points.size,
        mapReadyTick
    ) {
        val map = bridge.mapLibreMap ?: return@LaunchedEffect
        if (!followRunner) return@LaunchedEffect

        if (!isActive && points.size >= 2 && currentLat == null && currentLon == null) {
            // Static completed run (e.g. History Detail sheet): frame the entire route neatly
            val boundsBuilder = LatLngBounds.Builder()
            points.forEach { boundsBuilder.include(LatLng(it.latitude, it.longitude)) }
            val padPx = (48 * context.resources.displayMetrics.density).roundToInt()
            runCatching {
                val update = CameraUpdateFactory.newLatLngBounds(boundsBuilder.build(), padPx)
                if (animationsEnabled) {
                    map.animateCamera(update, 450)
                } else {
                    map.moveCamera(update)
                }
            }
            return@LaunchedEffect
        }

        val cameraPos = CameraPosition.Builder()
            .target(LatLng(targetLat, targetLon))
            .zoom(if (hasRealGeoFix) DEFAULT_DRONE_ZOOM else 12.0)
            .tilt(animatedPitch.toDouble())
            .bearing(cameraBearingDeg.toDouble())
            .build()
        val update = CameraUpdateFactory.newCameraPosition(cameraPos)
        if (animationsEnabled && hasRealGeoFix) {
            map.animateCamera(update, 480)
        } else {
            map.moveCamera(update)
        }
    }

    // Keep MapLibre gesture settings synced
    LaunchedEffect(interactiveGestures, mapReadyTick) {
        val ui = bridge.mapLibreMap?.uiSettings ?: return@LaunchedEffect
        ui.isScrollGesturesEnabled = interactiveGestures
        ui.isZoomGesturesEnabled = interactiveGestures
        ui.isRotateGesturesEnabled = interactiveGestures
        ui.isTiltGesturesEnabled = interactiveGestures
        ui.isDoubleTapGesturesEnabled = interactiveGestures
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(if (useDarkCasing) Color(0xFF141118) else Color(0xFFECE9E2))
            .testTag("run_map_view")
    ) {
        if (mapLibreReady) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    val density = ctx.resources.displayMetrics.density
                    val mv = MapView(ctx).apply {
                        onCreate(if (savedMapState.isEmpty) null else savedMapState)
                    }
                    bridge.mapView = mv
                    val stateNow = lifecycleOwner.lifecycle.currentState
                    if (stateNow.isAtLeast(Lifecycle.State.STARTED)) {
                        bridge.dispatchStart()
                    }
                    if (stateNow.isAtLeast(Lifecycle.State.RESUMED)) {
                        bridge.dispatchResume()
                    }
                    mv.getMapAsync { mapLibreMap ->
                        bridge.mapLibreMap = mapLibreMap
                        mapLibreMap.uiSettings.apply {
                            isAttributionEnabled = true
                            isLogoEnabled = true
                            isCompassEnabled = false
                            attributionGravity = Gravity.BOTTOM or Gravity.START
                            logoGravity = Gravity.BOTTOM or Gravity.START
                            val leftMargin = (10 * density).roundToInt()
                            val bottomMargin = (8 * density).roundToInt()
                            setLogoMargins(leftMargin, 0, 0, bottomMargin)
                            setAttributionMargins((96 * density).roundToInt(), 0, 0, bottomMargin)
                            isScrollGesturesEnabled = interactiveGestures
                            isZoomGesturesEnabled = interactiveGestures
                            isRotateGesturesEnabled = interactiveGestures
                            isTiltGesturesEnabled = interactiveGestures
                            isDoubleTapGesturesEnabled = interactiveGestures
                        }

                        mapLibreMap.addOnCameraMoveStartedListener { reason ->
                            if (reason == MapLibreMap.OnCameraMoveStartedListener.REASON_API_GESTURE) {
                                followRunner = false
                            }
                        }

                        mapReadyTick++
                    }
                    mv
                },
                update = { mv ->
                    if (bridge.mapView == null) {
                        bridge.mapView = mv
                    }
                }
            )
        } else {
            // Safe JVM/Robolectric/Preview fallback preserving visible OpenStreetMap attribution
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(10.dp),
                contentAlignment = Alignment.BottomStart
            ) {
                Surface(
                    color = HudGlassDark,
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = MapStyleProvider.ATTRIBUTION_TEXT,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = Color.White,
                            fontSize = 9.sp
                        ),
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }

        // Top HUD: Status Pill (Left) + Compass/Style/3D/Recenter/Expand (Right)
        val statusDotColor = when {
            isActive -> EmeraldSuccess
            mapState.downloadStatus == MapDownloadStatus.READY_OFFLINE -> EmeraldSuccess
            mapState.isOnline -> Color(0xFF38BDF8)
            else -> Color(0xFFF59E0B)
        }
        val statusText = when {
            !followRunner -> stringResource(R.string.map_hud_free_pan_format, cameraBearingDeg.roundToInt())
            FeatureFlags.enable3DMapView && is3DMode -> stringResource(R.string.map_hud_drone_deg_format, effectivePitch.roundToInt())
            else -> stringResource(R.string.map_hud_drone_2d)
        }

        Surface(
            color = HudGlassDark,
            shape = RoundedCornerShape(50),
            border = BorderStroke(1.dp, HudGlassBorder),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(statusDotColor)
                )
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Compass button — resets North bearing
            Surface(
                color = HudGlassDark,
                shape = CircleShape,
                border = BorderStroke(1.dp, HudGlassBorder),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .clickable {
                        followRunner = false
                        cameraBearingDeg = 0f
                        bridge.mapLibreMap?.let { map ->
                            val pos = CameraPosition.Builder(map.cameraPosition)
                                .bearing(0.0)
                                .build()
                            map.animateCamera(CameraUpdateFactory.newCameraPosition(pos), 280)
                        }
                    }
            ) {
                Icon(
                    imageVector = Icons.Filled.Explore,
                    contentDescription = stringResource(R.string.map_hud_recenter_desc),
                    tint = Color.White,
                    modifier = Modifier
                        .padding(7.dp)
                        .size(16.dp)
                        .rotate(-cameraBearingDeg)
                )
            }

            // Style pill (Auto / Dark / Positron)
            if (!compactHud || onVisualStyleChange != null) {
                MapHudActionPill(
                    label = stringResource(activeStyle.shortLabelRes),
                    highlighted = false,
                    testTag = "map_style_toggle_button",
                    onClick = {
                        val all = MapVisualStyle.entries
                        val next = all[(activeStyle.ordinal + 1) % all.size]
                        if (onVisualStyleChange != null) {
                            onVisualStyleChange(next)
                        } else {
                            localStyle = next
                        }
                    }
                )
            }

            // 3D / 2D toggle
            if (pitchOverrideDeg == null && FeatureFlags.enable3DMapView) {
                MapHudActionPill(
                    label = stringResource(if (is3DMode) R.string.map_hud_3d else R.string.map_hud_2d),
                    highlighted = is3DMode,
                    testTag = "map_3d_toggle_button",
                    onClick = { is3DMode = !is3DMode }
                )
            }

            // Recenter follow runner button when panned away
            if (!followRunner) {
                Surface(
                    color = RouteCoreAccent,
                    shape = CircleShape,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .clickable {
                            followRunner = true
                            cameraBearingDeg = currentBearingDeg
                        }
                        .testTag("map_recenter_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.MyLocation,
                        contentDescription = stringResource(R.string.map_hud_recenter_desc),
                        tint = Color.White,
                        modifier = Modifier
                            .padding(7.dp)
                            .size(16.dp)
                    )
                }
            }

            if (onExpandClick != null) {
                Surface(
                    color = HudGlassDark,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, HudGlassBorder),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .clickable(onClick = onExpandClick)
                        .testTag("map_expand_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.OpenInFull,
                        contentDescription = stringResource(R.string.map_hud_expand_desc),
                        tint = Color.White,
                        modifier = Modifier
                            .padding(7.dp)
                            .size(16.dp)
                    )
                }
            }
        }
    }
}

private fun ensureRouteAndMarkerLayers(style: Style, isDarkStyle: Boolean) {
    if (style.getSource(ROUTE_SOURCE_ID) == null) {
        style.addSource(GeoJsonSource(ROUTE_SOURCE_ID, FeatureCollection.fromFeatures(emptyArray())))
    }
    if (style.getSource(MARKERS_SOURCE_ID) == null) {
        style.addSource(GeoJsonSource(MARKERS_SOURCE_ID, FeatureCollection.fromFeatures(emptyArray())))
    }

    if (style.getLayer(ROUTE_GLOW_LAYER_ID) == null) {
        style.addLayer(
            LineLayer(ROUTE_GLOW_LAYER_ID, ROUTE_SOURCE_ID).withProperties(
                lineColor("#66D93848"),
                lineWidth(12f),
                lineBlur(5f),
                lineCap(Property.LINE_CAP_ROUND),
                lineJoin(Property.LINE_JOIN_ROUND)
            )
        )
    }

    val casingColor = if (isDarkStyle) "#14070B" else "#FFFFFF"
    val existingCasing = style.getLayerAs<LineLayer>(ROUTE_CASING_LAYER_ID)
    if (existingCasing == null) {
        style.addLayer(
            LineLayer(ROUTE_CASING_LAYER_ID, ROUTE_SOURCE_ID).withProperties(
                lineColor(casingColor),
                lineWidth(7.5f),
                lineCap(Property.LINE_CAP_ROUND),
                lineJoin(Property.LINE_JOIN_ROUND)
            )
        )
    } else {
        existingCasing.setProperties(lineColor(casingColor))
    }

    if (style.getLayer(ROUTE_CORE_LAYER_ID) == null) {
        style.addLayer(
            LineLayer(ROUTE_CORE_LAYER_ID, ROUTE_SOURCE_ID).withProperties(
                lineColor("#D93848"),
                lineWidth(4.5f),
                lineCap(Property.LINE_CAP_ROUND),
                lineJoin(Property.LINE_JOIN_ROUND)
            )
        )
    }

    if (style.getLayer(START_MARKER_LAYER_ID) == null) {
        style.addLayer(
            CircleLayer(START_MARKER_LAYER_ID, MARKERS_SOURCE_ID)
                .withFilter(eq(get("kind"), literal("start")))
                .withProperties(
                    circleRadius(6.5f),
                    circleColor("#22C55E"),
                    circleStrokeWidth(2.5f),
                    circleStrokeColor("#FFFFFF")
                )
        )
    }

    if (style.getLayer(RUNNER_MARKER_LAYER_ID) == null) {
        style.addLayer(
            CircleLayer(RUNNER_MARKER_LAYER_ID, MARKERS_SOURCE_ID)
                .withFilter(eq(get("kind"), literal("runner")))
                .withProperties(
                    circleRadius(8f),
                    circleColor("#D93848"),
                    circleStrokeWidth(3f),
                    circleStrokeColor("#FFFFFF")
                )
        )
    }
}

private fun updateRouteAndMarkerData(
    style: Style,
    points: List<RoutePoint>,
    currentLat: Double?,
    currentLon: Double?
) {
    val routeSource = style.getSourceAs<GeoJsonSource>(ROUTE_SOURCE_ID)
    if (routeSource != null) {
        if (points.size >= 2) {
            val coords = points.map { Point.fromLngLat(it.longitude, it.latitude) }
            val feature = Feature.fromGeometry(LineString.fromLngLats(coords))
            routeSource.setGeoJson(FeatureCollection.fromFeature(feature))
        } else {
            routeSource.setGeoJson(FeatureCollection.fromFeatures(emptyArray()))
        }
    }

    val markersSource = style.getSourceAs<GeoJsonSource>(MARKERS_SOURCE_ID)
    if (markersSource != null) {
        val markerFeatures = buildList {
            points.firstOrNull()?.let { start ->
                add(
                    Feature.fromGeometry(Point.fromLngLat(start.longitude, start.latitude)).apply {
                        addStringProperty("kind", "start")
                    }
                )
            }
            val endLat = currentLat ?: points.lastOrNull()?.latitude
            val endLon = currentLon ?: points.lastOrNull()?.longitude
            if (endLat != null && endLon != null) {
                add(
                    Feature.fromGeometry(Point.fromLngLat(endLon, endLat)).apply {
                        addStringProperty("kind", "runner")
                    }
                )
            }
        }
        markersSource.setGeoJson(FeatureCollection.fromFeatures(markerFeatures))
    }
}

@Composable
private fun MapHudActionPill(
    label: String,
    highlighted: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        color = if (highlighted) MapHudChipHighlight else HudGlassDark,
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, if (highlighted) RouteCoreAccent else HudGlassBorder),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    color = if (highlighted) MapHudChipOnHighlight else Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            )
        }
    }
}

@Composable
fun FullScreenRunMapDialog(
    points: List<RoutePoint>,
    currentLat: Double?,
    currentLon: Double?,
    currentBearingDeg: Float,
    exactDistanceCm: Long,
    avgPaceSecPerKm: Int,
    isActive: Boolean,
    animationsEnabled: Boolean,
    mapState: OfflineMapUiState,
    onDownloadMap: () -> Unit = {},
    onCancelDownload: () -> Unit = {},
    onShareClick: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val colors = LocalAthletimerColors.current
    var pitchSlider by remember {
        mutableFloatStateOf(if (FeatureFlags.enable3DMapView) DEFAULT_DRONE_PITCH else MIN_PITCH_DEG)
    }
    var selectedStyle by remember { mutableStateOf(MapVisualStyle.AUTO) }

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
                    RunMapView(
                        points = points,
                        currentLat = currentLat,
                        currentLon = currentLon,
                        currentBearingDeg = currentBearingDeg,
                        isActive = isActive,
                        animationsEnabled = animationsEnabled,
                        mapState = mapState,
                        onDownloadMap = onDownloadMap,
                        onCancelDownload = onCancelDownload,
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
                                tint = colors.accent,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = stringResource(R.string.map_hud_look_label),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = colors.primaryText,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            Row(
                                modifier = Modifier.weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                MapVisualStyle.entries.forEach { style ->
                                    val active = style == selectedStyle
                                    Surface(
                                        color = if (active) RouteCoreAccent else colors.secondaryBackground,
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(
                                            1.dp,
                                            if (active) RouteCoreAccent else colors.divider
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .minimumInteractiveComponentSize()
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { selectedStyle = style }
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(vertical = 8.dp)
                                        ) {
                                            Text(
                                                text = stringResource(style.fullLabelRes),
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    color = if (active) Color.White else colors.primaryText,
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (FeatureFlags.enable3DMapView) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.map_hud_tilt_format, pitchSlider.roundToInt()),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = colors.secondaryText,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                                Slider(
                                    value = pitchSlider,
                                    onValueChange = { pitchSlider = it },
                                    valueRange = MIN_PITCH_DEG..MAX_PITCH_DEG,
                                    colors = SliderDefaults.colors(
                                        thumbColor = RouteCoreAccent,
                                        activeTrackColor = RouteCoreAccent,
                                        inactiveTrackColor = colors.divider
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
}
