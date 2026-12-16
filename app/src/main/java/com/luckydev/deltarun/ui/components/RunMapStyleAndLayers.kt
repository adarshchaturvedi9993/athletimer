package com.luckydev.deltarun.ui.components

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.Color
import com.luckydev.deltarun.R
import com.luckydev.deltarun.domain.model.RoutePoint
import com.luckydev.deltarun.domain.model.StopwatchSession
import com.luckydev.deltarun.map.MapHeatmapOption
import com.luckydev.deltarun.map.MapTerrainOption
import com.luckydev.deltarun.ui.theme.MapSwatchAuto
import com.luckydev.deltarun.ui.theme.MapSwatchBright
import com.luckydev.deltarun.ui.theme.MapSwatchDark
import com.luckydev.deltarun.ui.theme.MapSwatchFiord
import com.luckydev.deltarun.ui.theme.MapSwatchLiberty
import com.luckydev.deltarun.ui.theme.MapSwatchMinimal
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression.any
import org.maplibre.android.style.expressions.Expression.eq
import org.maplibre.android.style.expressions.Expression.get
import org.maplibre.android.style.expressions.Expression.literal
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.FillLayer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory.circleColor
import org.maplibre.android.style.layers.PropertyFactory.circleRadius
import org.maplibre.android.style.layers.PropertyFactory.circleStrokeColor
import org.maplibre.android.style.layers.PropertyFactory.circleStrokeWidth
import org.maplibre.android.style.layers.PropertyFactory.fillColor
import org.maplibre.android.style.layers.PropertyFactory.fillOpacity
import org.maplibre.android.style.layers.PropertyFactory.lineBlur
import org.maplibre.android.style.layers.PropertyFactory.lineCap
import org.maplibre.android.style.layers.PropertyFactory.lineColor
import org.maplibre.android.style.layers.PropertyFactory.lineJoin
import org.maplibre.android.style.layers.PropertyFactory.lineOpacity
import org.maplibre.android.style.layers.PropertyFactory.lineWidth
import org.maplibre.android.style.layers.PropertyFactory.visibility
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.LineString
import org.maplibre.geojson.Point

private const val HEATMAP_SOURCE_ID = "deltarun-heatmap-source"
private const val HEATMAP_HALO_LAYER_ID = "deltarun-heatmap-halo-layer"
private const val HEATMAP_CORE_LAYER_ID = "deltarun-heatmap-core-layer"

private const val BIKE_LANES_LAYER_ID = "deltarun-bike-lanes-layer"
private const val TERRAIN_TINT_LAYER_ID = "deltarun-terrain-tint-layer"

private const val ROUTE_SOURCE_ID = "deltarun-route-source"
private const val ROUTE_GLOW_LAYER_ID = "deltarun-route-glow-layer"
private const val ROUTE_CASING_LAYER_ID = "deltarun-route-casing-layer"
private const val ROUTE_CORE_LAYER_ID = "deltarun-route-core-layer"

private const val MARKERS_SOURCE_ID = "deltarun-markers-source"
private const val START_MARKER_LAYER_ID = "deltarun-start-marker-layer"
private const val RUNNER_MARKER_LAYER_ID = "deltarun-runner-marker-layer"

typealias MapVisualStyle = com.luckydev.deltarun.map.MapVisualStyle

val MapVisualStyle.shortLabelRes: Int
    @StringRes get() = when (this) {
        MapVisualStyle.AUTO -> R.string.map_style_auto_short
        MapVisualStyle.LIBERTY -> R.string.map_style_liberty_short
        MapVisualStyle.BRIGHT -> R.string.map_style_bright_short
        MapVisualStyle.MINIMAL -> R.string.map_style_minimal_short
        MapVisualStyle.DARK -> R.string.map_style_dark_short
        MapVisualStyle.FIORD -> R.string.map_style_fiord_short
    }

val MapVisualStyle.fullLabelRes: Int
    @StringRes get() = when (this) {
        MapVisualStyle.AUTO -> R.string.map_style_auto_full
        MapVisualStyle.LIBERTY -> R.string.map_style_liberty_full
        MapVisualStyle.BRIGHT -> R.string.map_style_bright_full
        MapVisualStyle.MINIMAL -> R.string.map_style_minimal_full
        MapVisualStyle.DARK -> R.string.map_style_dark_full
        MapVisualStyle.FIORD -> R.string.map_style_fiord_full
    }

val MapVisualStyle.descriptionRes: Int
    @StringRes get() = when (this) {
        MapVisualStyle.AUTO -> R.string.map_style_auto_desc
        MapVisualStyle.LIBERTY -> R.string.map_style_liberty_desc
        MapVisualStyle.BRIGHT -> R.string.map_style_bright_desc
        MapVisualStyle.MINIMAL -> R.string.map_style_minimal_desc
        MapVisualStyle.DARK -> R.string.map_style_dark_desc
        MapVisualStyle.FIORD -> R.string.map_style_fiord_desc
    }

val MapVisualStyle.swatchColor: Color
    get() = when (this) {
        MapVisualStyle.AUTO -> MapSwatchAuto
        MapVisualStyle.LIBERTY -> MapSwatchLiberty
        MapVisualStyle.BRIGHT -> MapSwatchBright
        MapVisualStyle.MINIMAL -> MapSwatchMinimal
        MapVisualStyle.DARK -> MapSwatchDark
        MapVisualStyle.FIORD -> MapSwatchFiord
    }

@Composable
internal fun RunMapStyleSwitcherEffect(
    bridge: MapViewLifecycleBridge,
    styleKey: String,
    styleBuilderProvider: () -> Style.Builder,
    offlineFallbackStyleBuilderProvider: () -> Style.Builder,
    isOfflineWithoutCache: Boolean,
    useDarkCasing: Boolean,
    points: List<RoutePoint>,
    historicalSessions: List<StopwatchSession>,
    currentLat: Double?,
    currentLon: Double?,
    mapHeatmap: MapHeatmapOption,
    showPointsOfInterest: Boolean,
    showBikeLanes: Boolean,
    mapTerrain: MapTerrainOption,
    mapReadyTick: Int
) {
    LaunchedEffect(styleKey, mapReadyTick, isOfflineWithoutCache) {
        val map = bridge.mapLibreMap ?: return@LaunchedEffect
        if (bridge.isDestroyed) return@LaunchedEffect
        val effectiveStyleKey = if (isOfflineWithoutCache) "offline:$styleKey" else styleKey
        if (bridge.loadedStyleUri == effectiveStyleKey && bridge.styleReady) return@LaunchedEffect
        bridge.loadedStyleUri = effectiveStyleKey
        bridge.styleReady = false

        val applyLoadedStyle: (Style) -> Unit = { style ->
            if (!bridge.isDestroyed && style.isFullyLoaded) {
                runCatching {
                    bridge.styleReady = true
                    ensureRouteAndMarkerLayers(style, useDarkCasing)
                    applyMapOverlayOptions(
                        style = style,
                        heatmap = mapHeatmap,
                        showPointsOfInterest = showPointsOfInterest,
                        showBikeLanes = showBikeLanes,
                        terrain = mapTerrain,
                        currentPoints = points,
                        historicalSessions = historicalSessions
                    )
                    updateRouteAndMarkerData(
                        style = style,
                        points = points,
                        currentLat = currentLat,
                        currentLon = currentLon
                    )
                }
            }
        }

        if (isOfflineWithoutCache) {
            runCatching {
                map.setStyle(offlineFallbackStyleBuilderProvider(), applyLoadedStyle)
            }
        } else {
            runCatching {
                map.setStyle(styleBuilderProvider(), applyLoadedStyle)
            }
        }
    }
}

@Composable
internal fun RunMapRouteLayersEffect(
    bridge: MapViewLifecycleBridge,
    points: List<RoutePoint>,
    historicalSessions: List<StopwatchSession>,
    currentLat: Double?,
    currentLon: Double?,
    useDarkCasing: Boolean,
    mapHeatmap: MapHeatmapOption,
    showPointsOfInterest: Boolean,
    showBikeLanes: Boolean,
    mapTerrain: MapTerrainOption,
    mapReadyTick: Int
) {
    LaunchedEffect(
        points,
        historicalSessions,
        currentLat,
        currentLon,
        useDarkCasing,
        mapHeatmap,
        showPointsOfInterest,
        showBikeLanes,
        mapTerrain,
        mapReadyTick
    ) {
        if (bridge.isDestroyed) return@LaunchedEffect
        val map = bridge.mapLibreMap ?: return@LaunchedEffect
        val style = map.style
        if (style != null && style.isFullyLoaded) {
            runCatching {
                ensureRouteAndMarkerLayers(style, useDarkCasing)
                applyMapOverlayOptions(
                    style = style,
                    heatmap = mapHeatmap,
                    showPointsOfInterest = showPointsOfInterest,
                    showBikeLanes = showBikeLanes,
                    terrain = mapTerrain,
                    currentPoints = points,
                    historicalSessions = historicalSessions
                )
                updateRouteAndMarkerData(
                    style = style,
                    points = points,
                    currentLat = currentLat,
                    currentLon = currentLon
                )
            }
        }
    }
}

internal fun applyMapOverlayOptions(
    style: Style,
    heatmap: MapHeatmapOption,
    showPointsOfInterest: Boolean,
    showBikeLanes: Boolean,
    terrain: MapTerrainOption,
    currentPoints: List<RoutePoint>,
    historicalSessions: List<StopwatchSession>
) {
    // 1. Toggle built-in POI symbol layers smoothly
    val poiVisibility = if (showPointsOfInterest) Property.VISIBLE else Property.NONE
    style.layers.forEach { layer ->
        val idLower = layer.id.lowercase()
        if (idLower.contains("poi")) {
            layer.setProperties(visibility(poiVisibility))
        }
    }

    // 2. Highlight cycling & multi-use paths when OpenMapTiles vector source is active
    val hasVectorSource = style.getSource("openmaptiles") != null
    if (hasVectorSource) {
        val existingBikeLayer = style.getLayerAs<LineLayer>(BIKE_LANES_LAYER_ID)
        val bikeVisibility = if (showBikeLanes) Property.VISIBLE else Property.NONE
        if (existingBikeLayer == null) {
            val bikeLayer = LineLayer(BIKE_LANES_LAYER_ID, "openmaptiles")
                .withSourceLayer("transportation")
                .withFilter(
                    any(
                        eq(get("class"), literal("cycleway")),
                        eq(get("class"), literal("path")),
                        eq(get("class"), literal("track"))
                    )
                )
                .withProperties(
                    lineColor("#22C55E"),
                    lineWidth(3.0f),
                    lineOpacity(0.92f),
                    lineCap(Property.LINE_CAP_ROUND),
                    lineJoin(Property.LINE_JOIN_ROUND),
                    visibility(bikeVisibility)
                )
            if (style.getLayer(ROUTE_GLOW_LAYER_ID) != null) {
                style.addLayerBelow(bikeLayer, ROUTE_GLOW_LAYER_ID)
            } else {
                style.addLayer(bikeLayer)
            }
        } else {
            existingBikeLayer.setProperties(visibility(bikeVisibility))
        }

        // 3. Terrain slope/aspect tint overlay over landcover when vector source is loaded
        val existingTerrainLayer = style.getLayerAs<FillLayer>(TERRAIN_TINT_LAYER_ID)
        val terrainVisible = terrain != MapTerrainOption.NONE
        val terrainHex = when (terrain) {
            MapTerrainOption.ASPECT -> "#FB923C"
            MapTerrainOption.AVALANCHE_GRADIENT -> "#EF4444"
            MapTerrainOption.GRADIENT -> "#84CC16"
            MapTerrainOption.NONE -> "#000000"
        }
        val terrainVis = if (terrainVisible) Property.VISIBLE else Property.NONE
        if (existingTerrainLayer == null) {
            val terrainLayer = FillLayer(TERRAIN_TINT_LAYER_ID, "openmaptiles")
                .withSourceLayer("landcover")
                .withProperties(
                    fillColor(terrainHex),
                    fillOpacity(0.24f),
                    visibility(terrainVis)
                )
            if (style.getLayer(ROUTE_GLOW_LAYER_ID) != null) {
                style.addLayerBelow(terrainLayer, ROUTE_GLOW_LAYER_ID)
            } else {
                style.addLayer(terrainLayer)
            }
        } else {
            existingTerrainLayer.setProperties(
                fillColor(terrainHex),
                visibility(terrainVis)
            )
        }
    }

    // 4. Heatmap layers for historical & active trails
    if (style.getSource(HEATMAP_SOURCE_ID) == null) {
        style.addSource(GeoJsonSource(HEATMAP_SOURCE_ID, FeatureCollection.fromFeatures(emptyArray())))
    }
    val (haloHex, coreHex, heatVisible) = when (heatmap) {
        MapHeatmapOption.NONE -> Triple("#38BDF8", "#E0F2FE", false)
        MapHeatmapOption.GLOBAL -> Triple("#38BDF8", "#E0F2FE", true)
        MapHeatmapOption.WEEKLY -> Triple("#EF4444", "#FBBF24", true)
        MapHeatmapOption.NIGHT -> Triple("#F59E0B", "#FDE68A", true)
        MapHeatmapOption.PERSONAL -> Triple("#A855F7", "#F3E8FF", true)
    }
    val heatVis = if (heatVisible) Property.VISIBLE else Property.NONE

    val existingHalo = style.getLayerAs<LineLayer>(HEATMAP_HALO_LAYER_ID)
    if (existingHalo == null) {
        val haloLayer = LineLayer(HEATMAP_HALO_LAYER_ID, HEATMAP_SOURCE_ID).withProperties(
            lineColor(haloHex),
            lineWidth(16f),
            lineBlur(9f),
            lineOpacity(0.42f),
            lineCap(Property.LINE_CAP_ROUND),
            lineJoin(Property.LINE_JOIN_ROUND),
            visibility(heatVis)
        )
        if (style.getLayer(ROUTE_GLOW_LAYER_ID) != null) {
            style.addLayerBelow(haloLayer, ROUTE_GLOW_LAYER_ID)
        } else {
            style.addLayer(haloLayer)
        }
    } else {
        existingHalo.setProperties(lineColor(haloHex), visibility(heatVis))
    }

    val existingHeatCore = style.getLayerAs<LineLayer>(HEATMAP_CORE_LAYER_ID)
    if (existingHeatCore == null) {
        val coreLayer = LineLayer(HEATMAP_CORE_LAYER_ID, HEATMAP_SOURCE_ID).withProperties(
            lineColor(coreHex),
            lineWidth(4.2f),
            lineOpacity(0.85f),
            lineCap(Property.LINE_CAP_ROUND),
            lineJoin(Property.LINE_JOIN_ROUND),
            visibility(heatVis)
        )
        if (style.getLayer(ROUTE_GLOW_LAYER_ID) != null) {
            style.addLayerBelow(coreLayer, ROUTE_GLOW_LAYER_ID)
        } else {
            style.addLayer(coreLayer)
        }
    } else {
        existingHeatCore.setProperties(lineColor(coreHex), visibility(heatVis))
    }

    val heatmapSource = style.getSourceAs<GeoJsonSource>(HEATMAP_SOURCE_ID)
    if (heatmapSource != null) {
        if (!heatVisible) {
            heatmapSource.setGeoJson(FeatureCollection.fromFeatures(emptyArray()))
        } else {
            val sevenDaysAgoMs = System.currentTimeMillis() - 7L * 86_400_000L
            val candidateRoutes = buildList {
                historicalSessions
                    .filter { it.routePoints.size >= 2 }
                    .filter { session ->
                        heatmap != MapHeatmapOption.WEEKLY || session.sessionTimestamp >= sevenDaysAgoMs
                    }
                    .forEach { add(it.routePoints) }
                if (currentPoints.size >= 2) {
                    add(currentPoints)
                }
            }
            val features = candidateRoutes.mapNotNull { route ->
                val validRoute = route.filter {
                    it.latitude.isFinite() && it.longitude.isFinite() &&
                        it.latitude in -90.0..90.0 && it.longitude in -180.0..180.0
                }
                if (validRoute.size >= 2) {
                    Feature.fromGeometry(
                        LineString.fromLngLats(validRoute.map { Point.fromLngLat(it.longitude, it.latitude) })
                    )
                } else {
                    null
                }
            }
            heatmapSource.setGeoJson(FeatureCollection.fromFeatures(features))
        }
    }
}

internal fun ensureRouteAndMarkerLayers(style: Style, isDarkStyle: Boolean) {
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
                lineColor("#FC4C02"),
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
                    circleColor("#FC4C02"),
                    circleStrokeWidth(3f),
                    circleStrokeColor("#FFFFFF")
                )
        )
    }
}

internal fun updateRouteAndMarkerData(
    style: Style,
    points: List<RoutePoint>,
    currentLat: Double?,
    currentLon: Double?
) {
    val validPoints = points.filter {
        it.latitude.isFinite() && it.longitude.isFinite() &&
            it.latitude in -90.0..90.0 && it.longitude in -180.0..180.0
    }
    val routeSource = style.getSourceAs<GeoJsonSource>(ROUTE_SOURCE_ID)
    if (routeSource != null) {
        if (validPoints.size >= 2) {
            val coords = validPoints.map { Point.fromLngLat(it.longitude, it.latitude) }
            val feature = Feature.fromGeometry(LineString.fromLngLats(coords))
            routeSource.setGeoJson(FeatureCollection.fromFeature(feature))
        } else {
            routeSource.setGeoJson(FeatureCollection.fromFeatures(emptyArray()))
        }
    }

    val markersSource = style.getSourceAs<GeoJsonSource>(MARKERS_SOURCE_ID)
    if (markersSource != null) {
        val markerFeatures = buildList {
            validPoints.firstOrNull()?.let { start ->
                add(
                    Feature.fromGeometry(Point.fromLngLat(start.longitude, start.latitude)).apply {
                        addStringProperty("kind", "start")
                    }
                )
            }
            val endLat = currentLat ?: validPoints.lastOrNull()?.latitude
            val endLon = currentLon ?: validPoints.lastOrNull()?.longitude
            if (endLat != null && endLon != null &&
                endLat.isFinite() && endLon.isFinite() &&
                endLat in -90.0..90.0 && endLon in -180.0..180.0
            ) {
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

