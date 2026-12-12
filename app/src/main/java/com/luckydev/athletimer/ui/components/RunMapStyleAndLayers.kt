package com.luckydev.athletimer.ui.components

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.Color
import com.luckydev.athletimer.R
import com.luckydev.athletimer.domain.model.RoutePoint
import com.luckydev.athletimer.map.MapStyleProvider
import com.luckydev.athletimer.ui.theme.MapSwatchAuto
import com.luckydev.athletimer.ui.theme.MapSwatchBright
import com.luckydev.athletimer.ui.theme.MapSwatchDark
import com.luckydev.athletimer.ui.theme.MapSwatchFiord
import com.luckydev.athletimer.ui.theme.MapSwatchLiberty
import com.luckydev.athletimer.ui.theme.MapSwatchMinimal
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression.eq
import org.maplibre.android.style.expressions.Expression.get
import org.maplibre.android.style.expressions.Expression.literal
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

private const val ROUTE_SOURCE_ID = "athletimer-route-source"
private const val ROUTE_GLOW_LAYER_ID = "athletimer-route-glow-layer"
private const val ROUTE_CASING_LAYER_ID = "athletimer-route-casing-layer"
private const val ROUTE_CORE_LAYER_ID = "athletimer-route-core-layer"

private const val MARKERS_SOURCE_ID = "athletimer-markers-source"
private const val START_MARKER_LAYER_ID = "athletimer-start-marker-layer"
private const val RUNNER_MARKER_LAYER_ID = "athletimer-runner-marker-layer"

typealias MapVisualStyle = com.luckydev.athletimer.map.MapVisualStyle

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

fun MapVisualStyle.resolveStyleUrl(isDarkTheme: Boolean): String =
    MapStyleProvider.styleUrl(this, isDarkTheme)

fun MapVisualStyle.isDarkLook(isDarkTheme: Boolean): Boolean = when (this) {
    MapVisualStyle.AUTO -> isDarkTheme
    MapVisualStyle.DARK, MapVisualStyle.FIORD -> true
    MapVisualStyle.LIBERTY, MapVisualStyle.BRIGHT, MapVisualStyle.MINIMAL -> false
}

@Composable
internal fun RunMapStyleSwitcherEffect(
    bridge: MapViewLifecycleBridge,
    styleUrl: String,
    useDarkCasing: Boolean,
    points: List<RoutePoint>,
    currentLat: Double?,
    currentLon: Double?,
    mapReadyTick: Int
) {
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
}

@Composable
internal fun RunMapRouteLayersEffect(
    bridge: MapViewLifecycleBridge,
    points: List<RoutePoint>,
    currentLat: Double?,
    currentLon: Double?,
    useDarkCasing: Boolean,
    mapReadyTick: Int
) {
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

internal fun updateRouteAndMarkerData(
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
