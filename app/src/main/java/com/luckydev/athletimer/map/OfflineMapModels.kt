package com.luckydev.athletimer.map

import com.luckydev.athletimer.domain.model.RoutePoint
import org.json.JSONObject
import java.util.Locale
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

enum class MapNetworkState {
    ONLINE_WIFI,
    ONLINE_CELLULAR,
    OFFLINE
}

enum class MapDownloadStatus {
    NOT_DOWNLOADED,
    WAITING_FOR_GPS,
    WAITING_FOR_NETWORK,
    DOWNLOADING,
    READY_OFFLINE,
    FAILED
}

data class GeoBoundingBox(
    val north: Double,
    val south: Double,
    val east: Double,
    val west: Double,
    val centerLat: Double,
    val centerLon: Double
)

data class OfflineRegionSummary(
    val id: Long,
    val name: String,
    val centerLat: Double,
    val centerLon: Double,
    val radiusKm: Int,
    val completedResourceCount: Long,
    val requiredResourceCount: Long,
    val sizeBytes: Long,
    val isComplete: Boolean,
    val createdAtMs: Long
) {
    val sizeMbText: String
        get() = String.format(Locale.US, "%.1f MB", sizeBytes / (1024.0 * 1024.0))

    val progressFraction: Float
        get() = if (requiredResourceCount > 0L) {
            (completedResourceCount.toFloat() / requiredResourceCount.toFloat()).coerceIn(0f, 1f)
        } else {
            if (isComplete) 1f else 0f
        }
}

data class OfflineMapUiState(
    val networkState: MapNetworkState = MapNetworkState.OFFLINE,
    val downloadStatus: MapDownloadStatus = MapDownloadStatus.NOT_DOWNLOADED,
    val centerLatitude: Double? = null,
    val centerLongitude: Double? = null,
    val radiusKm: Int = MapStyleProvider.DEFAULT_OFFLINE_RADIUS_KM,
    val wifiOnly: Boolean = true,
    val maxZoom: Double = MapStyleProvider.MAX_OFFLINE_ZOOM,
    val downloadedResources: Long = 0L,
    val totalResources: Long = 0L,
    val cachedBytes: Long = 0L,
    val regions: List<OfflineRegionSummary> = emptyList(),
    val lastSyncedTimestampMs: Long = 0L,
    val autoDownloadEnabled: Boolean = false,
    val errorMessage: String? = null,
    val sessionBytesFetched: Long = 0L
) {
    val isOnline: Boolean
        get() = networkState != MapNetworkState.OFFLINE

    val isDataSaverActive: Boolean
        get() = wifiOnly && networkState == MapNetworkState.ONLINE_CELLULAR

    val regionCount: Int
        get() = regions.size

    val progressFraction: Float
        get() = if (totalResources > 0L) {
            (downloadedResources.toFloat() / totalResources.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }

    val cachedSizeMbText: String
        get() {
            val mb = cachedBytes / (1024.0 * 1024.0)
            return String.format(Locale.US, "%.1f MB", mb)
        }

    val sessionDataText: String
        get() = when {
            sessionBytesFetched <= 0L -> "0 KB"
            sessionBytesFetched < 1024L * 1024L -> "${(sessionBytesFetched / 1024L).coerceAtLeast(1L)} KB"
            else -> String.format(Locale.US, "%.1f MB", sessionBytesFetched / (1024.0 * 1024.0))
        }
}

object MapRegionGeometry {
    private const val MIN_LAT = -85.0
    private const val MAX_LAT = 85.0
    private const val MIN_LON = -179.9
    private const val MAX_LON = 179.9

    fun boundingBoxAround(lat: Double, lon: Double, radiusKm: Double): GeoBoundingBox {
        val safeRadiusKm = radiusKm.coerceIn(0.5, 25.0)
        val latDelta = safeRadiusKm / 111.32
        val cosLat = cos(Math.toRadians(lat.coerceIn(-80.0, 80.0))).coerceAtLeast(0.15)
        val lonDelta = safeRadiusKm / (111.32 * cosLat)
        val north = (lat + latDelta).coerceIn(MIN_LAT, MAX_LAT)
        val south = (lat - latDelta).coerceIn(MIN_LAT, MAX_LAT)
        val east = (lon + lonDelta).coerceIn(MIN_LON, MAX_LON)
        val west = (lon - lonDelta).coerceIn(MIN_LON, MAX_LON)
        return GeoBoundingBox(
            north = north,
            south = south,
            east = east,
            west = west,
            centerLat = lat,
            centerLon = lon
        )
    }

    fun boundingBoxForRouteOrLocation(
        routePoints: List<RoutePoint>,
        centerLat: Double?,
        centerLon: Double?,
        radiusKm: Double
    ): GeoBoundingBox? {
        val safeRadiusKm = radiusKm.coerceIn(0.5, 25.0)
        if (routePoints.size >= 2) {
            val minLat = routePoints.minOf { it.latitude }
            val maxLat = routePoints.maxOf { it.latitude }
            val minLon = routePoints.minOf { it.longitude }
            val maxLon = routePoints.maxOf { it.longitude }
            val midLat = (minLat + maxLat) * 0.5
            val midLon = (minLon + maxLon) * 0.5
            val aroundMid = boundingBoxAround(midLat, midLon, safeRadiusKm)
            val routeMargin = boundingBoxAround(midLat, midLon, minOf(safeRadiusKm, 1.0))
            val marginLat = (routeMargin.north - routeMargin.south) * 0.5
            val marginLon = (routeMargin.east - routeMargin.west) * 0.5
            return GeoBoundingBox(
                north = maxOf(aroundMid.north, maxLat + marginLat).coerceIn(MIN_LAT, MAX_LAT),
                south = minOf(aroundMid.south, minLat - marginLat).coerceIn(MIN_LAT, MAX_LAT),
                east = maxOf(aroundMid.east, maxLon + marginLon).coerceIn(MIN_LON, MAX_LON),
                west = minOf(aroundMid.west, minLon - marginLon).coerceIn(MIN_LON, MAX_LON),
                centerLat = midLat,
                centerLon = midLon
            )
        }
        if (centerLat != null && centerLon != null) {
            return boundingBoxAround(centerLat, centerLon, safeRadiusKm)
        }
        return null
    }
}

interface OfflineMapBackend {
    interface DownloadCallbacks {
        fun onProgress(completed: Long, required: Long, completedBytes: Long, isComplete: Boolean)
        fun onError(message: String)
    }

    fun listRegions(onResult: (Result<List<OfflineRegionSummary>>) -> Unit)
    fun downloadRegion(
        styleUrl: String,
        bounds: GeoBoundingBox,
        minZoom: Double,
        maxZoom: Double,
        pixelRatio: Float,
        metadata: JSONObject,
        callbacks: DownloadCallbacks
    )
    fun cancelActiveDownload()
    fun deleteRegion(regionId: Long, onResult: (Result<Unit>) -> Unit)
    fun clearAllRegions(onResult: (Result<Unit>) -> Unit)
}

internal fun approxGeoDistanceKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
    val r = 6371.0
    val dLat = Math.toRadians(lat2 - lat1)
    val dLon = Math.toRadians(lon2 - lon1)
    val a = sin(dLat / 2) * sin(dLat / 2) +
        cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
        sin(dLon / 2) * sin(dLon / 2)
    val c = 2.0 * atan2(sqrt(a), sqrt((1.0 - a).coerceAtLeast(0.0)))
    return r * c
}
