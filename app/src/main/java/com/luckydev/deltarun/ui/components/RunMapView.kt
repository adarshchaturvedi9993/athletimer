package com.luckydev.deltarun.ui.components

import android.content.ComponentCallbacks2
import android.content.res.Configuration
import android.os.Bundle
import android.view.Gravity
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.luckydev.deltarun.config.LocalFeatureFlagsProvider
import com.luckydev.deltarun.domain.model.RoutePoint
import com.luckydev.deltarun.domain.model.StopwatchSession
import com.luckydev.deltarun.map.MapHeatmapOption
import com.luckydev.deltarun.map.MapLibreInitializer
import com.luckydev.deltarun.map.MapStyleProvider
import com.luckydev.deltarun.map.MapTerrainOption
import com.luckydev.deltarun.map.MapTypeOption
import com.luckydev.deltarun.map.OfflineMapUiState
import com.luckydev.deltarun.ui.theme.LocalDeltaRunColors
import com.luckydev.deltarun.ui.theme.MapCanvasDarkBg
import com.luckydev.deltarun.ui.theme.MapCanvasLightBg
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import kotlin.math.roundToInt

internal class MapViewLifecycleBridge {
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
            runCatching { mv.onStart() }
            isStarted = true
        }
    }

    fun dispatchResume() {
        val mv = mapView ?: return
        if (!isDestroyed) {
            if (!isStarted) {
                runCatching { mv.onStart() }
                isStarted = true
            }
            if (!isResumed) {
                runCatching { mv.onResume() }
                isResumed = true
            }
        }
    }

    fun dispatchPause() {
        val mv = mapView ?: return
        if (!isDestroyed && isResumed) {
            runCatching { mv.onPause() }
            isResumed = false
        }
    }

    fun dispatchStop() {
        val mv = mapView ?: return
        if (!isDestroyed) {
            if (isResumed) {
                runCatching { mv.onPause() }
                isResumed = false
            }
            if (isStarted) {
                runCatching { mv.onStop() }
                isStarted = false
            }
        }
    }

    fun dispatchDestroy(savedState: Bundle? = null) {
        val mv = mapView ?: return
        if (!isDestroyed) {
            isDestroyed = true
            if (savedState != null) {
                runCatching { mv.onSaveInstanceState(savedState) }
            }
            if (isResumed) {
                runCatching { mv.onPause() }
                isResumed = false
            }
            if (isStarted) {
                runCatching { mv.onStop() }
                isStarted = false
            }
            runCatching { mv.onDestroy() }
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
    showBuiltInHud: Boolean = true,
    initialPitchDeg: Float = DEFAULT_DRONE_PITCH,
    pitchOverrideDeg: Float? = null,
    is3DModeOverride: Boolean? = null,
    recenterRequestTick: Int = 0,
    resetNorthRequestTick: Int = 0,
    onFollowRunnerChanged: ((Boolean) -> Unit)? = null,
    onBearingChanged: ((Float) -> Unit)? = null,
    visualStyleOverride: MapVisualStyle? = null,
    onVisualStyleChange: ((MapVisualStyle) -> Unit)? = null,
    mapType: MapTypeOption = MapTypeOption.STANDARD,
    mapHeatmap: MapHeatmapOption = MapHeatmapOption.NONE,
    showPointsOfInterest: Boolean = true,
    showBikeLanes: Boolean = false,
    mapTerrain: MapTerrainOption = MapTerrainOption.NONE,
    historicalSessions: List<StopwatchSession> = emptyList(),
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val colors = LocalDeltaRunColors.current
    val featureFlags = LocalFeatureFlagsProvider.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var is3DMode by remember { mutableStateOf(featureFlags.enable3DMapView) }
    val effectiveIs3D = is3DModeOverride ?: is3DMode
    var followRunner by remember { mutableStateOf(true) }
    var localStyle by remember { mutableStateOf(MapVisualStyle.AUTO) }
    val activeStyle = visualStyleOverride ?: localStyle

    LaunchedEffect(followRunner) {
        onFollowRunnerChanged?.invoke(followRunner)
    }

    val styleKey = remember(mapType, activeStyle, colors.isDark) {
        MapStyleProvider.styleCacheKey(mapType, activeStyle, colors.isDark)
    }
    val useDarkCasing = remember(mapType, activeStyle, colors.isDark) {
        mapType.isDarkLook(activeStyle, colors.isDark)
    }

    val effectivePitch = (
        if (!featureFlags.enable3DMapView) 0f
        else (pitchOverrideDeg ?: if (effectiveIs3D) initialPitchDeg else 0f)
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
    LaunchedEffect(cameraBearingDeg) {
        onBearingChanged?.invoke(cameraBearingDeg)
    }

    val mapLibreReady = remember { MapLibreInitializer.ensureInitialized(context) }
    val bridge = remember { MapViewLifecycleBridge() }
    val savedMapState = rememberSaveable { Bundle() }
    var mapReadyTick by remember { mutableIntStateOf(0) }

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
                    if (!bridge.isDestroyed) {
                        runCatching { bridge.mapView?.onLowMemory() }
                    }
                }
                override fun onTrimMemory(level: Int) {
                    if (!bridge.isDestroyed && level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW) {
                        runCatching { bridge.mapView?.onLowMemory() }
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

    RunMapStyleSwitcherEffect(
        bridge = bridge,
        styleKey = styleKey,
        styleBuilderProvider = {
            MapStyleProvider.buildStyleBuilder(mapType, activeStyle, colors.isDark)
        },
        useDarkCasing = useDarkCasing,
        points = points,
        historicalSessions = historicalSessions,
        currentLat = currentLat,
        currentLon = currentLon,
        mapHeatmap = mapHeatmap,
        showPointsOfInterest = showPointsOfInterest,
        showBikeLanes = showBikeLanes,
        mapTerrain = mapTerrain,
        mapReadyTick = mapReadyTick
    )

    RunMapRouteLayersEffect(
        bridge = bridge,
        points = points,
        historicalSessions = historicalSessions,
        currentLat = currentLat,
        currentLon = currentLon,
        useDarkCasing = useDarkCasing,
        mapHeatmap = mapHeatmap,
        showPointsOfInterest = showPointsOfInterest,
        showBikeLanes = showBikeLanes,
        mapTerrain = mapTerrain,
        mapReadyTick = mapReadyTick
    )

    RunMapCameraFollowEffect(
        bridge = bridge,
        context = context,
        points = points,
        currentLat = currentLat,
        currentLon = currentLon,
        targetLat = targetLat,
        targetLon = targetLon,
        cameraBearingDeg = cameraBearingDeg,
        animatedPitch = animatedPitch,
        followRunner = followRunner,
        hasRealGeoFix = hasRealGeoFix,
        isActive = isActive,
        animationsEnabled = animationsEnabled,
        mapReadyTick = mapReadyTick
    )

    RunMapGestureSettingsEffect(
        bridge = bridge,
        interactiveGestures = interactiveGestures,
        mapReadyTick = mapReadyTick
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(if (useDarkCasing) MapCanvasDarkBg else MapCanvasLightBg)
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
                        if (bridge.isDestroyed) return@getMapAsync
                        bridge.mapLibreMap = mapLibreMap
                        runCatching {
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

    LaunchedEffect(recenterRequestTick) {
        if (recenterRequestTick > 0) {
            followRunner = true
            cameraBearingDeg = currentBearingDeg
        }
    }

    LaunchedEffect(resetNorthRequestTick) {
        if (resetNorthRequestTick > 0) {
            followRunner = false
            cameraBearingDeg = 0f
            resetCameraBearingToNorth(bridge.mapLibreMap)
        }
    }

    if (showBuiltInHud) {
        RunMapHudOverlay(
            isActive = isActive,
            mapState = mapState,
            followRunner = followRunner,
            enable3DMapView = featureFlags.enable3DMapView,
            is3DMode = effectiveIs3D,
            effectivePitch = effectivePitch,
            cameraBearingDeg = cameraBearingDeg,
            compactHud = compactHud,
            activeStyle = activeStyle,
            pitchOverrideDeg = pitchOverrideDeg,
            onVisualStyleChange = onVisualStyleChange,
            onResetNorth = {
                followRunner = false
                cameraBearingDeg = 0f
                resetCameraBearingToNorth(bridge.mapLibreMap)
            },
            onCycleStyle = {
                val all = MapVisualStyle.entries
                val next = all[(activeStyle.ordinal + 1) % all.size]
                if (onVisualStyleChange != null) {
                    onVisualStyleChange(next)
                } else {
                    localStyle = next
                }
            },
            onToggle3D = { is3DMode = !is3DMode },
            onRecenter = {
                followRunner = true
                cameraBearingDeg = currentBearingDeg
            },
            onExpandClick = onExpandClick
        )
    }
    }
}
