package com.luckydev.athletimer.map

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Handler
import android.os.Looper
import com.luckydev.athletimer.domain.model.RoutePoint
import com.luckydev.athletimer.util.AthletimerLog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import org.json.JSONObject
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.offline.OfflineManager
import org.maplibre.android.offline.OfflineRegion
import org.maplibre.android.offline.OfflineRegionError
import org.maplibre.android.offline.OfflineRegionStatus
import org.maplibre.android.offline.OfflineTilePyramidRegionDefinition
import java.io.File
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.math.cos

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

internal class MapLibreOfflineBackend(
    private val appContext: Context
) : OfflineMapBackend {

    private val mainHandler = Handler(Looper.getMainLooper())

    @Volatile
    private var activeRegion: OfflineRegion? = null

    private fun runOnMain(action: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            action()
        } else {
            mainHandler.post(action)
        }
    }

    private fun offlineManagerOrNull(): OfflineManager? {
        if (!MapLibreInitializer.ensureInitialized(appContext)) return null
        return try {
            OfflineManager.getInstance(appContext)
        } catch (t: Throwable) {
            AthletimerLog.w("OfflineMapRepo", "OfflineManager unavailable", t)
            null
        }
    }

    override fun listRegions(onResult: (Result<List<OfflineRegionSummary>>) -> Unit) {
        runOnMain {
            val manager = offlineManagerOrNull()
            if (manager == null) {
                onResult(Result.success(emptyList()))
                return@runOnMain
            }
            manager.listOfflineRegions(object : OfflineManager.ListOfflineRegionsCallback {
                override fun onList(offlineRegions: Array<OfflineRegion>?) {
                    val regions = offlineRegions?.toList().orEmpty()
                    if (regions.isEmpty()) {
                        onResult(Result.success(emptyList()))
                        return
                    }
                    val summaries = ArrayList<OfflineRegionSummary>(regions.size)
                    var remaining = regions.size
                    regions.forEach { region ->
                        val meta = parseRegionMetadata(region.metadata)
                        region.getStatus(object : OfflineRegion.OfflineRegionStatusCallback {
                            override fun onStatus(status: OfflineRegionStatus?) {
                                summaries.add(
                                    OfflineRegionSummary(
                                        id = region.id,
                                        name = meta.name,
                                        centerLat = meta.centerLat,
                                        centerLon = meta.centerLon,
                                        radiusKm = meta.radiusKm,
                                        completedResourceCount = status?.completedResourceCount ?: 0L,
                                        requiredResourceCount = status?.requiredResourceCount ?: 0L,
                                        sizeBytes = status?.completedResourceSize ?: 0L,
                                        isComplete = status?.isComplete ?: false,
                                        createdAtMs = meta.createdAtMs
                                    )
                                )
                                remaining--
                                if (remaining == 0) {
                                    onResult(Result.success(summaries.sortedByDescending { it.createdAtMs }))
                                }
                            }

                            override fun onError(error: String?) {
                                summaries.add(
                                    OfflineRegionSummary(
                                        id = region.id,
                                        name = meta.name,
                                        centerLat = meta.centerLat,
                                        centerLon = meta.centerLon,
                                        radiusKm = meta.radiusKm,
                                        completedResourceCount = 0L,
                                        requiredResourceCount = 0L,
                                        sizeBytes = 0L,
                                        isComplete = false,
                                        createdAtMs = meta.createdAtMs
                                    )
                                )
                                remaining--
                                if (remaining == 0) {
                                    onResult(Result.success(summaries.sortedByDescending { it.createdAtMs }))
                                }
                            }
                        })
                    }
                }

                override fun onError(error: String) {
                    onResult(Result.failure(IllegalStateException(error)))
                }
            })
        }
    }

    override fun downloadRegion(
        styleUrl: String,
        bounds: GeoBoundingBox,
        minZoom: Double,
        maxZoom: Double,
        pixelRatio: Float,
        metadata: JSONObject,
        callbacks: OfflineMapBackend.DownloadCallbacks
    ) {
        runOnMain {
            val manager = offlineManagerOrNull()
            if (manager == null) {
                callbacks.onError("Offline map engine unavailable")
                return@runOnMain
            }
            val latLngBounds = LatLngBounds.from(bounds.north, bounds.east, bounds.south, bounds.west)
            val clampedMaxZoom = maxZoom.coerceAtMost(MapStyleProvider.MAX_OFFLINE_ZOOM)
            val definition = OfflineTilePyramidRegionDefinition(
                styleUrl,
                latLngBounds,
                minZoom.coerceAtLeast(MapStyleProvider.MIN_OFFLINE_ZOOM),
                clampedMaxZoom,
                pixelRatio
            )
            val metaBytes = metadata.toString().toByteArray(Charsets.UTF_8)
            manager.createOfflineRegion(
                definition,
                metaBytes,
                object : OfflineManager.CreateOfflineRegionCallback {
                    override fun onCreate(offlineRegion: OfflineRegion) {
                        activeRegion = offlineRegion
                        offlineRegion.setObserver(object : OfflineRegion.OfflineRegionObserver {
                            override fun onStatusChanged(status: OfflineRegionStatus) {
                                callbacks.onProgress(
                                    completed = status.completedResourceCount,
                                    required = status.requiredResourceCount,
                                    completedBytes = status.completedResourceSize,
                                    isComplete = status.isComplete
                                )
                                if (status.isComplete) {
                                    offlineRegion.setDownloadState(OfflineRegion.STATE_INACTIVE)
                                    if (activeRegion?.id == offlineRegion.id) {
                                        activeRegion = null
                                    }
                                }
                            }

                            override fun onError(error: OfflineRegionError) {
                                callbacks.onError(error.message.ifBlank { error.reason })
                            }

                            override fun mapboxTileCountLimitExceeded(limit: Long) {
                                offlineRegion.setDownloadState(OfflineRegion.STATE_INACTIVE)
                                callbacks.onError("Map tile limit ($limit) exceeded for offline region.")
                            }
                        })
                        offlineRegion.setDownloadState(OfflineRegion.STATE_ACTIVE)
                    }

                    override fun onError(error: String) {
                        callbacks.onError(error)
                    }
                }
            )
        }
    }

    override fun cancelActiveDownload() {
        runOnMain {
            activeRegion?.setDownloadState(OfflineRegion.STATE_INACTIVE)
            activeRegion = null
        }
    }

    override fun deleteRegion(regionId: Long, onResult: (Result<Unit>) -> Unit) {
        runOnMain {
            val manager = offlineManagerOrNull()
            if (manager == null) {
                onResult(Result.success(Unit))
                return@runOnMain
            }
            if (activeRegion?.id == regionId) {
                activeRegion?.setDownloadState(OfflineRegion.STATE_INACTIVE)
                activeRegion = null
            }
            manager.listOfflineRegions(object : OfflineManager.ListOfflineRegionsCallback {
                override fun onList(offlineRegions: Array<OfflineRegion>?) {
                    val target = offlineRegions?.firstOrNull { it.id == regionId }
                    if (target == null) {
                        onResult(Result.success(Unit))
                        return
                    }
                    target.setDownloadState(OfflineRegion.STATE_INACTIVE)
                    target.delete(object : OfflineRegion.OfflineRegionDeleteCallback {
                        override fun onDelete() {
                            onResult(Result.success(Unit))
                        }

                        override fun onError(error: String) {
                            onResult(Result.failure(IllegalStateException(error)))
                        }
                    })
                }

                override fun onError(error: String) {
                    onResult(Result.failure(IllegalStateException(error)))
                }
            })
        }
    }

    override fun clearAllRegions(onResult: (Result<Unit>) -> Unit) {
        runOnMain {
            activeRegion?.setDownloadState(OfflineRegion.STATE_INACTIVE)
            activeRegion = null
            val manager = offlineManagerOrNull()
            if (manager == null) {
                onResult(Result.success(Unit))
                return@runOnMain
            }
            manager.listOfflineRegions(object : OfflineManager.ListOfflineRegionsCallback {
                override fun onList(offlineRegions: Array<OfflineRegion>?) {
                    val regions = offlineRegions?.toList().orEmpty()
                    if (regions.isEmpty()) {
                        clearAmbientCacheSafe(manager) { onResult(Result.success(Unit)) }
                        return
                    }
                    var remaining = regions.size
                    regions.forEach { region ->
                        region.setDownloadState(OfflineRegion.STATE_INACTIVE)
                        region.delete(object : OfflineRegion.OfflineRegionDeleteCallback {
                            override fun onDelete() {
                                remaining--
                                if (remaining == 0) {
                                    clearAmbientCacheSafe(manager) { onResult(Result.success(Unit)) }
                                }
                            }

                            override fun onError(error: String) {
                                remaining--
                                if (remaining == 0) {
                                    clearAmbientCacheSafe(manager) { onResult(Result.success(Unit)) }
                                }
                            }
                        })
                    }
                }

                override fun onError(error: String) {
                    onResult(Result.failure(IllegalStateException(error)))
                }
            })
        }
    }

    private fun clearAmbientCacheSafe(manager: OfflineManager, onDone: () -> Unit) {
        try {
            manager.clearAmbientCache(object : OfflineManager.FileSourceCallback {
                override fun onSuccess() = onDone()
                override fun onError(message: String) = onDone()
            })
        } catch (_: Throwable) {
            onDone()
        }
    }

    private data class ParsedRegionMeta(
        val name: String,
        val centerLat: Double,
        val centerLon: Double,
        val radiusKm: Int,
        val createdAtMs: Long
    )

    private fun parseRegionMetadata(bytes: ByteArray?): ParsedRegionMeta {
        if (bytes == null || bytes.isEmpty()) {
            return ParsedRegionMeta("Run Area", 0.0, 0.0, MapStyleProvider.DEFAULT_OFFLINE_RADIUS_KM, 0L)
        }
        return try {
            val json = JSONObject(String(bytes, Charsets.UTF_8))
            ParsedRegionMeta(
                name = json.optString("name", "Run Area"),
                centerLat = json.optDouble("centerLat", 0.0),
                centerLon = json.optDouble("centerLon", 0.0),
                radiusKm = json.optInt("radiusKm", MapStyleProvider.DEFAULT_OFFLINE_RADIUS_KM),
                createdAtMs = json.optLong("createdAtMs", 0L)
            )
        } catch (_: Throwable) {
            ParsedRegionMeta("Run Area", 0.0, 0.0, MapStyleProvider.DEFAULT_OFFLINE_RADIUS_KM, 0L)
        }
    }
}

class OfflineMapRepository(
    context: Context,
    private val backend: OfflineMapBackend = MapLibreOfflineBackend(context.applicationContext),
    private val initialNetworkDetector: (() -> MapNetworkState)? = null
) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val connectivityManager =
        appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager

    private val _uiState = MutableStateFlow(OfflineMapUiState())
    val uiState: StateFlow<OfflineMapUiState> = _uiState.asStateFlow()

    @Volatile
    private var autoDownloadEnabled = false

    @Volatile
    private var wifiOnlyEnabled = true

    @Volatile
    private var configuredRadiusKm = MapStyleProvider.DEFAULT_OFFLINE_RADIUS_KM

    @Volatile
    private var isDarkStylePreferred = false

    @Volatile
    private var isDownloadActive = false

    @Volatile
    private var lastAutoTriggerTimestampMs = 0L

    private var lastSessionCompletedBytes = 0L

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) = refreshNetworkState()
        override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) =
            refreshNetworkState()
        override fun onLost(network: Network) = refreshNetworkState()
    }

    init {
        registerNetworkObserver()
        cleanupLegacySatelliteCache()
        refreshNetworkState()
        refreshRegions()
    }

    fun updateSettings(
        autoDownload: Boolean,
        radiusKm: Int,
        wifiOnly: Boolean,
        isDarkTheme: Boolean? = null
    ) {
        autoDownloadEnabled = autoDownload
        configuredRadiusKm = radiusKm.coerceIn(1, 25)
        wifiOnlyEnabled = wifiOnly
        if (isDarkTheme != null) {
            isDarkStylePreferred = isDarkTheme
        }
        _uiState.update {
            it.copy(
                autoDownloadEnabled = autoDownload,
                radiusKm = configuredRadiusKm,
                wifiOnly = wifiOnly
            )
        }
        if (autoDownload && !isDownloadActive) {
            maybeAutoDownload()
        }
    }

    fun setAutoDownloadEnabled(enabled: Boolean) {
        updateSettings(
            autoDownload = enabled,
            radiusKm = configuredRadiusKm,
            wifiOnly = wifiOnlyEnabled
        )
    }

    fun updateCurrentCoordinate(lat: Double, lon: Double) {
        if (!lat.isFinite() || !lon.isFinite()) return
        val current = _uiState.value
        val movedSignificantly = current.centerLatitude == null ||
            current.centerLongitude == null ||
            approxDistanceKm(current.centerLatitude, current.centerLongitude, lat, lon) > 1.5
        _uiState.update {
            it.copy(
                centerLatitude = lat,
                centerLongitude = lon
            )
        }
        if (autoDownloadEnabled && movedSignificantly && !isDownloadActive) {
            maybeAutoDownload()
        }
    }

    fun refreshNetworkState() {
        val state = initialNetworkDetector?.invoke() ?: detectNetworkState()
        val prev = _uiState.value
        val nextStatus = when {
            isDownloadActive -> MapDownloadStatus.DOWNLOADING
            state != MapNetworkState.OFFLINE && prev.downloadStatus == MapDownloadStatus.WAITING_FOR_NETWORK -> {
                if (prev.regions.any { it.isComplete }) MapDownloadStatus.READY_OFFLINE
                else MapDownloadStatus.NOT_DOWNLOADED
            }
            else -> prev.downloadStatus
        }
        _uiState.update {
            it.copy(
                networkState = state,
                downloadStatus = nextStatus
            )
        }
        if (autoDownloadEnabled && state == MapNetworkState.ONLINE_WIFI && !isDownloadActive) {
            maybeAutoDownload()
        }
    }

    fun refreshRegions() {
        backend.listRegions { result ->
            result.onSuccess { list ->
                val totalBytes = list.sumOf { it.sizeBytes }
                val hasComplete = list.any { it.isComplete }
                _uiState.update { prev ->
                    val status = when {
                        isDownloadActive -> MapDownloadStatus.DOWNLOADING
                        hasComplete -> MapDownloadStatus.READY_OFFLINE
                        prev.downloadStatus == MapDownloadStatus.READY_OFFLINE -> MapDownloadStatus.NOT_DOWNLOADED
                        else -> prev.downloadStatus
                    }
                    prev.copy(
                        regions = list,
                        cachedBytes = totalBytes,
                        downloadStatus = status
                    )
                }
            }.onFailure { err ->
                AthletimerLog.w("OfflineMapRepo", "Failed listing offline regions", err)
            }
        }
    }

    private fun maybeAutoDownload() {
        val current = _uiState.value
        if (current.networkState != MapNetworkState.ONLINE_WIFI) return
        val lat = current.centerLatitude ?: return
        val lon = current.centerLongitude ?: return
        val now = System.currentTimeMillis()
        if (now - lastAutoTriggerTimestampMs < 60_000L) return
        val coveredAlready = current.regions.any { region ->
            region.isComplete && approxDistanceKm(region.centerLat, region.centerLon, lat, lon) <=
                (region.radiusKm * 0.5).coerceAtLeast(0.5)
        }
        if (!coveredAlready) {
            lastAutoTriggerTimestampMs = now
            downloadArea(centerLat = lat, centerLon = lon, routePoints = emptyList())
        }
    }

    fun downloadArea(
        centerLat: Double? = _uiState.value.centerLatitude,
        centerLon: Double? = _uiState.value.centerLongitude,
        routePoints: List<RoutePoint> = emptyList(),
        radiusKm: Int = configuredRadiusKm,
        isDarkTheme: Boolean = isDarkStylePreferred
    ) {
        val safeRadius = radiusKm.coerceIn(1, 25)
        val net = _uiState.value.networkState
        if (net == MapNetworkState.OFFLINE) {
            _uiState.update {
                it.copy(
                    downloadStatus = MapDownloadStatus.WAITING_FOR_NETWORK,
                    errorMessage = "Connect to a network to download this offline map region."
                )
            }
            return
        }
        if (wifiOnlyEnabled && net == MapNetworkState.ONLINE_CELLULAR) {
            _uiState.update {
                it.copy(
                    downloadStatus = MapDownloadStatus.WAITING_FOR_NETWORK,
                    errorMessage = "Wi-Fi only is enabled. Connect to Wi-Fi or allow cellular downloads in Settings."
                )
            }
            return
        }

        val bounds = MapRegionGeometry.boundingBoxForRouteOrLocation(
            routePoints = routePoints,
            centerLat = centerLat,
            centerLon = centerLon,
            radiusKm = safeRadius.toDouble()
        )
        if (bounds == null) {
            _uiState.update {
                it.copy(
                    downloadStatus = MapDownloadStatus.WAITING_FOR_GPS,
                    errorMessage = "Waiting for GPS lock or run route to select an area."
                )
            }
            return
        }

        if (isDownloadActive) return
        isDownloadActive = true
        lastSessionCompletedBytes = 0L

        val nowMs = System.currentTimeMillis()
        val label = if (routePoints.size >= 2) {
            String.format(Locale.US, "Route · %d km (%.3f, %.3f)", safeRadius, bounds.centerLat, bounds.centerLon)
        } else {
            String.format(Locale.US, "Area · %d km (%.3f, %.3f)", safeRadius, bounds.centerLat, bounds.centerLon)
        }
        val metadata = JSONObject().apply {
            put("name", label)
            put("centerLat", bounds.centerLat)
            put("centerLon", bounds.centerLon)
            put("radiusKm", safeRadius)
            put("createdAtMs", nowMs)
        }
        val pixelRatio = appContext.resources.displayMetrics.density.coerceIn(1f, 2f)
        val styleUrl = MapStyleProvider.defaultStyleUrl(isDarkTheme)

        _uiState.update {
            it.copy(
                downloadStatus = MapDownloadStatus.DOWNLOADING,
                centerLatitude = bounds.centerLat,
                centerLongitude = bounds.centerLon,
                radiusKm = safeRadius,
                downloadedResources = 0L,
                totalResources = 0L,
                errorMessage = null
            )
        }

        backend.downloadRegion(
            styleUrl = styleUrl,
            bounds = bounds,
            minZoom = MapStyleProvider.MIN_OFFLINE_ZOOM,
            maxZoom = MapStyleProvider.MAX_OFFLINE_ZOOM,
            pixelRatio = pixelRatio,
            metadata = metadata,
            callbacks = object : OfflineMapBackend.DownloadCallbacks {
                override fun onProgress(
                    completed: Long,
                    required: Long,
                    completedBytes: Long,
                    isComplete: Boolean
                ) {
                    val deltaBytes = (completedBytes - lastSessionCompletedBytes).coerceAtLeast(0L)
                    lastSessionCompletedBytes = completedBytes
                    if (isComplete) {
                        isDownloadActive = false
                    }
                    _uiState.update { prev ->
                        prev.copy(
                            downloadStatus = if (isComplete) MapDownloadStatus.READY_OFFLINE else MapDownloadStatus.DOWNLOADING,
                            downloadedResources = completed,
                            totalResources = required,
                            sessionBytesFetched = prev.sessionBytesFetched + deltaBytes,
                            lastSyncedTimestampMs = if (isComplete) System.currentTimeMillis() else prev.lastSyncedTimestampMs,
                            errorMessage = null
                        )
                    }
                    if (isComplete) {
                        refreshRegions()
                    }
                }

                override fun onError(message: String) {
                    isDownloadActive = false
                    _uiState.update {
                        it.copy(
                            downloadStatus = MapDownloadStatus.FAILED,
                            errorMessage = message.ifBlank { "Offline map download failed." }
                        )
                    }
                }
            }
        )
    }

    fun cancelDownload() {
        isDownloadActive = false
        backend.cancelActiveDownload()
        _uiState.update { prev ->
            prev.copy(
                downloadStatus = if (prev.regions.any { it.isComplete }) {
                    MapDownloadStatus.READY_OFFLINE
                } else {
                    MapDownloadStatus.NOT_DOWNLOADED
                },
                errorMessage = null
            )
        }
        refreshRegions()
    }

    fun deleteRegion(regionId: Long) {
        backend.deleteRegion(regionId) {
            refreshRegions()
        }
    }

    fun clearCache() {
        scope.launch {
            clearCacheAndWait()
        }
    }

    suspend fun clearCacheAndWait() {
        isDownloadActive = false
        backend.cancelActiveDownload()
        cleanupLegacySatelliteCache()
        suspendCancellableCoroutine { cont ->
            backend.clearAllRegions {
                if (cont.isActive) cont.resume(Unit)
            }
        }
        deleteMapLibreFilesDirectFallback()
        _uiState.update { prev ->
            prev.copy(
                downloadStatus = MapDownloadStatus.NOT_DOWNLOADED,
                downloadedResources = 0L,
                totalResources = 0L,
                cachedBytes = 0L,
                regions = emptyList(),
                lastSyncedTimestampMs = 0L,
                errorMessage = null
            )
        }
    }

    fun release() {
        isDownloadActive = false
        backend.cancelActiveDownload()
        unregisterNetworkObserver()
    }

    private fun cleanupLegacySatelliteCache() {
        try {
            val legacyDir = File(appContext.filesDir, "offline_satellite_tiles")
            if (legacyDir.exists()) {
                legacyDir.deleteRecursively()
            }
        } catch (_: Throwable) {
        }
    }

    private fun deleteMapLibreFilesDirectFallback() {
        try {
            val names = listOf(
                "mbgl-offline.db",
                "mbgl-offline.db-wal",
                "mbgl-offline.db-shm",
                "mbgl-offline.db-journal",
                "mbgl-cache.db"
            )
            names.forEach { name ->
                File(appContext.filesDir, name).takeIf { it.exists() }?.delete()
            }
        } catch (_: Throwable) {
        }
    }

    private fun detectNetworkState(): MapNetworkState {
        val cm = connectivityManager ?: return MapNetworkState.OFFLINE
        val active = cm.activeNetwork ?: return MapNetworkState.OFFLINE
        val caps = cm.getNetworkCapabilities(active) ?: return MapNetworkState.OFFLINE
        if (!caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) {
            return MapNetworkState.OFFLINE
        }
        return when {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> MapNetworkState.ONLINE_WIFI
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> MapNetworkState.ONLINE_CELLULAR
            else -> MapNetworkState.ONLINE_WIFI
        }
    }

    private fun registerNetworkObserver() {
        try {
            connectivityManager?.registerDefaultNetworkCallback(networkCallback)
        } catch (_: Throwable) {
        }
    }

    private fun unregisterNetworkObserver() {
        try {
            connectivityManager?.unregisterNetworkCallback(networkCallback)
        } catch (_: Throwable) {
        }
    }

    private fun approxDistanceKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = kotlin.math.sin(dLat / 2) * kotlin.math.sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            kotlin.math.sin(dLon / 2) * kotlin.math.sin(dLon / 2)
        val c = 2.0 * kotlin.math.atan2(kotlin.math.sqrt(a), kotlin.math.sqrt((1.0 - a).coerceAtLeast(0.0)))
        return r * c
    }
}
