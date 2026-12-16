package com.luckydev.deltarun.ui.components

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import com.luckydev.deltarun.domain.model.RoutePoint
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapLibreMap
import kotlin.math.roundToInt

internal const val DEFAULT_DRONE_ZOOM = 16.4
internal const val DEFAULT_DRONE_PITCH = 46f
internal const val MIN_PITCH_DEG = 0f
internal const val MAX_PITCH_DEG = 60f

@Composable
internal fun RunMapCameraFollowEffect(
    bridge: MapViewLifecycleBridge,
    context: Context,
    points: List<RoutePoint>,
    currentLat: Double?,
    currentLon: Double?,
    targetLat: Double,
    targetLon: Double,
    cameraBearingDeg: Float,
    animatedPitch: Float,
    followRunner: Boolean,
    hasRealGeoFix: Boolean,
    isActive: Boolean,
    animationsEnabled: Boolean,
    mapReadyTick: Int
) {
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
        if (bridge.isDestroyed) return@LaunchedEffect
        val map = bridge.mapLibreMap ?: return@LaunchedEffect
        if (!followRunner) return@LaunchedEffect

        if (!isActive && points.size >= 2 && currentLat == null && currentLon == null) {
            val validPoints = points.filter {
                it.latitude.isFinite() && it.longitude.isFinite() &&
                    it.latitude in -90.0..90.0 && it.longitude in -180.0..180.0
            }
            if (validPoints.size >= 2) {
                val padPx = (48 * context.resources.displayMetrics.density).roundToInt()
                runCatching {
                    val boundsBuilder = LatLngBounds.Builder()
                    validPoints.forEach { boundsBuilder.include(LatLng(it.latitude, it.longitude)) }
                    val update = CameraUpdateFactory.newLatLngBounds(boundsBuilder.build(), padPx)
                    if (animationsEnabled) {
                        map.animateCamera(update, 450)
                    } else {
                        map.moveCamera(update)
                    }
                }
            }
            return@LaunchedEffect
        }

        if (!targetLat.isFinite() || !targetLon.isFinite() ||
            targetLat !in -90.0..90.0 || targetLon !in -180.0..180.0 ||
            !animatedPitch.isFinite() || !cameraBearingDeg.isFinite()
        ) {
            return@LaunchedEffect
        }

        runCatching {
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
    }
}

@Composable
internal fun RunMapGestureSettingsEffect(
    bridge: MapViewLifecycleBridge,
    interactiveGestures: Boolean,
    mapReadyTick: Int
) {
    LaunchedEffect(interactiveGestures, mapReadyTick) {
        if (bridge.isDestroyed) return@LaunchedEffect
        val ui = bridge.mapLibreMap?.uiSettings ?: return@LaunchedEffect
        runCatching {
            ui.isScrollGesturesEnabled = interactiveGestures
            ui.isZoomGesturesEnabled = interactiveGestures
            ui.isRotateGesturesEnabled = interactiveGestures
            ui.isTiltGesturesEnabled = interactiveGestures
            ui.isDoubleTapGesturesEnabled = interactiveGestures
        }
    }
}

internal fun resetCameraBearingToNorth(map: MapLibreMap?) {
    map ?: return
    runCatching {
        val pos = CameraPosition.Builder(map.cameraPosition)
            .bearing(0.0)
            .build()
        map.animateCamera(CameraUpdateFactory.newCameraPosition(pos), 280)
    }
}
