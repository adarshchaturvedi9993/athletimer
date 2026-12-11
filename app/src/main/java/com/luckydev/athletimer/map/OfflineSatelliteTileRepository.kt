package com.luckydev.athletimer.map

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Rect
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.util.LruCache
import com.luckydev.athletimer.location.GpsRunTracker
import com.luckydev.athletimer.util.AthletimerLog
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.PI
import kotlin.math.atan
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sinh
import kotlin.math.tan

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

data class TileKey(
    val z: Int,
    val x: Int,
    val y: Int
)

data class TileLookupResult(
    val bitmap: Bitmap,
    val srcRect: Rect
)

data class OfflineMapUiState(
    val networkState: MapNetworkState = MapNetworkState.OFFLINE,
    val downloadStatus: MapDownloadStatus = MapDownloadStatus.NOT_DOWNLOADED,
    val centerLatitude: Double? = null,
    val centerLongitude: Double? = null,
    val radiusKm: Double = 10.0,
    val downloadedTiles: Int = 0,
    val totalTiles: Int = 0,
    val cachedTileCount: Int = 0,
    val cachedBytes: Long = 0L,
    val lastSyncedTimestampMs: Long = 0L,
    val autoDownloadEnabled: Boolean = false,
    val errorMessage: String? = null,
    val tileRevision: Long = 0L,
    val sessionBytesFetched: Long = 0L,
    val sessionTilesFetched: Int = 0
) {
    val isOnline: Boolean
        get() = networkState != MapNetworkState.OFFLINE

    val isDataSaverActive: Boolean
        get() = networkState == MapNetworkState.ONLINE_CELLULAR

    val progressFraction: Float
        get() = if (totalTiles > 0) (downloadedTiles.toFloat() / totalTiles.toFloat()).coerceIn(0f, 1f) else 0f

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

object SatelliteTileMath {
    const val TILE_SIZE = 256
    private const val MIN_LAT = -85.05112878
    private const val MAX_LAT = 85.05112878

    fun clampLat(lat: Double): Double = lat.coerceIn(MIN_LAT, MAX_LAT)

    fun wrapX(x: Int, z: Int): Int {
        val n = 1 shl z
        return ((x % n) + n) % n
    }

    fun latLonToTile(lat: Double, lon: Double, zoom: Int): Pair<Int, Int> {
        val safeLat = clampLat(lat)
        val n = 1 shl zoom
        val x = floor((lon + 180.0) / 360.0 * n).toInt().coerceIn(0, n - 1)
        val latRad = Math.toRadians(safeLat)
        val y = floor((1.0 - ln(tan(latRad) + 1.0 / cos(latRad)) / PI) / 2.0 * n).toInt()
            .coerceIn(0, n - 1)
        return x to y
    }

    fun latLonToWorldPixel(lat: Double, lon: Double, zoom: Double): Pair<Double, Double> {
        val safeLat = clampLat(lat)
        val scale = TILE_SIZE * 2.0.pow(zoom)
        val px = (lon + 180.0) / 360.0 * scale
        val latRad = Math.toRadians(safeLat)
        val py = (1.0 - ln(tan(latRad) + 1.0 / cos(latRad)) / PI) / 2.0 * scale
        return px to py
    }

    fun worldPixelToLatLon(px: Double, py: Double, zoom: Double): Pair<Double, Double> {
        val scale = TILE_SIZE * 2.0.pow(zoom)
        val lon = (px / scale) * 360.0 - 180.0
        val n = PI - 2.0 * PI * (py / scale)
        val lat = Math.toDegrees(atan(sinh(n)))
        return clampLat(lat) to lon.coerceIn(-180.0, 180.0)
    }

    fun tileCenterLatLon(z: Int, x: Int, y: Int): Pair<Double, Double> {
        val n = (1 shl z).toDouble()
        val lon = ((x + 0.5) / n) * 360.0 - 180.0
        val mercN = PI - 2.0 * PI * ((y + 0.5) / n)
        val lat = Math.toDegrees(atan(sinh(mercN)))
        return lat to lon
    }

    /**
     * Builds the exact Web Mercator tile pyramid covering a circular [radiusKm] (default 10 km)
     * across overview-to-neighborhood zooms (z 11..15) plus ultra-sharp 2 km local core (z 16..17).
     */
    fun tilesForRadiusKm(
        centerLat: Double,
        centerLon: Double,
        radiusKm: Double = 10.0
    ): List<TileKey> {
        val result = ArrayList<TileKey>(640)
        val safeLat = clampLat(centerLat)
        val cosLat = cos(Math.toRadians(safeLat)).coerceAtLeast(0.2)

        for (z in 11..17) {
            val layerRadiusKm = if (z <= 15) radiusKm else minOf(radiusKm, 1.8)
            val latDeltaDeg = (layerRadiusKm / 111.32)
            val lonDeltaDeg = (layerRadiusKm / (111.32 * cosLat))

            val minLat = clampLat(safeLat - latDeltaDeg)
            val maxLat = clampLat(safeLat + latDeltaDeg)
            val minLon = (centerLon - lonDeltaDeg).coerceIn(-180.0, 180.0)
            val maxLon = (centerLon + lonDeltaDeg).coerceIn(-180.0, 180.0)

            val (xMin, yMax) = latLonToTile(minLat, minLon, z)
            val (xMax, yMin) = latLonToTile(maxLat, maxLon, z)

            val n = 1 shl z
            val tileSizeMeters = (40_075_016.686 * cosLat) / n
            val maxDistMeters = layerRadiusKm * 1000.0 + tileSizeMeters * 0.72

            for (x in xMin.coerceAtLeast(0)..xMax.coerceAtMost(n - 1)) {
                for (y in yMin.coerceAtLeast(0)..yMax.coerceAtMost(n - 1)) {
                    val (tLat, tLon) = tileCenterLatLon(z, x, y)
                    val dist = GpsRunTracker.haversineMeters(safeLat, centerLon, tLat, tLon)
                    if (dist <= maxDistMeters) {
                        result.add(TileKey(z, x, y))
                    }
                }
            }
        }
        return result
    }
}

class OfflineSatelliteTileRepository(context: Context) {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val tileRootDir = File(appContext.filesDir, "offline_satellite_tiles").apply { mkdirs() }
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val connectivityManager =
        appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager

    // Lightweight RGB_565 LRU cache (160 tiles ~20MB max) for crisp, low-RAM 3D drone rendering
    private val memoryCache = object : LruCache<String, Bitmap>(160) {}
    private val inFlightFetches = ConcurrentHashMap<String, Boolean>()
    private val liveTileSemaphore = Semaphore(3)
    private val revisionDirty = java.util.concurrent.atomic.AtomicBoolean(false)
    private var revisionFlushJob: Job? = null
    private val sessionBytesAtomic = AtomicLong(0L)
    private val sessionTilesAtomic = AtomicInteger(0)

    private val _uiState = MutableStateFlow(loadInitialUiState())
    val uiState: StateFlow<OfflineMapUiState> = _uiState.asStateFlow()

    private var activeDownloadJob: Job? = null
    private var lastKnownLat: Double? = null
    private var lastKnownLon: Double? = null
    private var lastPrewarmLat: Double? = null
    private var lastPrewarmLon: Double? = null
    private var networkCallback: ConnectivityManager.NetworkCallback? = null

    init {
        refreshNetworkState()
        registerNetworkObserver()
        scope.launch {
            recomputeDiskStats()
            val savedLat = _uiState.value.centerLatitude
            val savedLon = _uiState.value.centerLongitude
            if (savedLat != null && savedLon != null) {
                prewarmViewportTiles(savedLat, savedLon)
            }
        }
    }

    fun setAutoDownloadEnabled(enabled: Boolean) {
        _uiState.update { it.copy(autoDownloadEnabled = enabled) }
        if (enabled) {
            maybeAutoDownloadForCurrentLocation()
        }
    }

    fun updateCurrentCoordinate(lat: Double?, lon: Double?) {
        if (lat == null || lon == null) return
        val prevLat = lastKnownLat
        val prevLon = lastKnownLon
        val changedSignificantly = prevLat == null || prevLon == null ||
            GpsRunTracker.haversineMeters(prevLat, prevLon, lat, lon) > 25.0
        val preLat = lastPrewarmLat
        val preLon = lastPrewarmLon
        val movedForPrewarm = preLat == null || preLon == null ||
            GpsRunTracker.haversineMeters(preLat, preLon, lat, lon) > 350.0
        lastKnownLat = lat
        lastKnownLon = lon
        if (movedForPrewarm) {
            lastPrewarmLat = lat
            lastPrewarmLon = lon
            scope.launch {
                prewarmViewportTiles(lat, lon)
            }
        }
        if (changedSignificantly) {
            maybeAutoDownloadForCurrentLocation()
        }
    }

    fun refreshNetworkState() {
        val netState = readNetworkState()
        _uiState.update { current ->
            val updatedStatus = when {
                netState == MapNetworkState.OFFLINE &&
                    current.downloadStatus == MapDownloadStatus.NOT_DOWNLOADED &&
                    current.cachedTileCount == 0 -> MapDownloadStatus.WAITING_FOR_NETWORK
                netState != MapNetworkState.OFFLINE &&
                    current.downloadStatus == MapDownloadStatus.WAITING_FOR_NETWORK -> {
                    if (current.cachedTileCount > 0 && current.centerLatitude != null) {
                        MapDownloadStatus.READY_OFFLINE
                    } else {
                        MapDownloadStatus.NOT_DOWNLOADED
                    }
                }
                else -> current.downloadStatus
            }
            current.copy(networkState = netState, downloadStatus = updatedStatus)
        }
        if (netState != MapNetworkState.OFFLINE) {
            maybeAutoDownloadForCurrentLocation()
        }
    }

    fun download10KmRadius(
        centerLat: Double? = lastKnownLat ?: _uiState.value.centerLatitude,
        centerLon: Double? = lastKnownLon ?: _uiState.value.centerLongitude,
        forceRefresh: Boolean = false
    ) {
        if (centerLat == null || centerLon == null) {
            _uiState.update {
                it.copy(
                    downloadStatus = MapDownloadStatus.WAITING_FOR_GPS,
                    errorMessage = null
                )
            }
            return
        }
        val netState = readNetworkState()
        _uiState.update { it.copy(networkState = netState) }
        if (netState == MapNetworkState.OFFLINE) {
            _uiState.update {
                it.copy(
                    downloadStatus = if (it.cachedTileCount > 0) {
                        MapDownloadStatus.READY_OFFLINE
                    } else {
                        MapDownloadStatus.WAITING_FOR_NETWORK
                    },
                    errorMessage = null
                )
            }
            return
        }

        if (activeDownloadJob?.isActive == true && !forceRefresh) return
        activeDownloadJob?.cancel()

        activeDownloadJob = scope.launch {
            val tiles = SatelliteTileMath.tilesForRadiusKm(centerLat, centerLon, DEFAULT_RADIUS_KM)
            val total = tiles.size
            val completedCounter = AtomicInteger(0)
            val failedCounter = AtomicInteger(0)
            val bytesCounter = AtomicLong(0L)
            val semaphore = Semaphore(8)

            _uiState.update {
                it.copy(
                    downloadStatus = MapDownloadStatus.DOWNLOADING,
                    centerLatitude = centerLat,
                    centerLongitude = centerLon,
                    radiusKm = DEFAULT_RADIUS_KM,
                    downloadedTiles = 0,
                    totalTiles = total,
                    errorMessage = null
                )
            }

            try {
                coroutineScope {
                    tiles.map { tile ->
                        async {
                            semaphore.withPermit {
                                val file = tileFile(tile.z, tile.x, tile.y)
                                if (!forceRefresh && file.exists() && file.length() > 128L) {
                                    bytesCounter.addAndGet(file.length())
                                } else {
                                    val bytes = fetchAndSaveTile(tile.z, tile.x, tile.y, file)
                                    if (bytes > 0L) {
                                        bytesCounter.addAndGet(bytes)
                                    } else {
                                        failedCounter.incrementAndGet()
                                    }
                                }
                                val done = completedCounter.incrementAndGet()
                                if (done % 15 == 0 || done == total) {
                                    _uiState.update { state ->
                                        state.copy(
                                            downloadedTiles = done,
                                            totalTiles = total
                                        )
                                    }
                                }
                            }
                        }
                    }.awaitAll()
                }

                val nowMs = System.currentTimeMillis()
                val stats = scanDiskCacheStats()
                val succeeded = total - failedCounter.get()
                if (succeeded > 0) {
                    saveRegionMetadata(centerLat, centerLon, nowMs)
                    _uiState.update {
                        it.copy(
                            downloadStatus = MapDownloadStatus.READY_OFFLINE,
                            centerLatitude = centerLat,
                            centerLongitude = centerLon,
                            radiusKm = DEFAULT_RADIUS_KM,
                            downloadedTiles = total,
                            totalTiles = total,
                            cachedTileCount = stats.first,
                            cachedBytes = stats.second,
                            lastSyncedTimestampMs = nowMs,
                            errorMessage = null,
                            tileRevision = it.tileRevision + 1L
                        )
                    }
                } else {
                    val currentNet = readNetworkState()
                    _uiState.update {
                        it.copy(
                            networkState = currentNet,
                            downloadStatus = if (currentNet == MapNetworkState.OFFLINE) {
                                MapDownloadStatus.WAITING_FOR_NETWORK
                            } else {
                                MapDownloadStatus.FAILED
                            },
                            errorMessage = if (currentNet == MapNetworkState.OFFLINE) null else "Satellite server unreachable"
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                AthletimerLog.w("OfflineTileRepo", "10km region download failed", t)
                _uiState.update {
                    it.copy(
                        downloadStatus = MapDownloadStatus.FAILED,
                        errorMessage = t.message ?: "Map download failed"
                    )
                }
            }
        }
    }

    fun cancelDownload() {
        activeDownloadJob?.cancel()
        activeDownloadJob = null
        scope.launch {
            val stats = scanDiskCacheStats()
            _uiState.update {
                it.copy(
                    downloadStatus = if (stats.first > 0) MapDownloadStatus.READY_OFFLINE else MapDownloadStatus.NOT_DOWNLOADED,
                    cachedTileCount = stats.first,
                    cachedBytes = stats.second
                )
            }
        }
    }

    fun clearCache() {
        scope.launch {
            clearCacheAndWait()
        }
    }

    suspend fun clearCacheAndWait() {
        activeDownloadJob?.cancel()
        activeDownloadJob = null
        memoryCache.evictAll()
        lastKnownLat = null
        lastKnownLon = null
        lastPrewarmLat = null
        lastPrewarmLon = null
        sessionBytesAtomic.set(0L)
        sessionTilesAtomic.set(0)
        kotlinx.coroutines.withContext(Dispatchers.IO) {
            tileRootDir.deleteRecursively()
            tileRootDir.mkdirs()
            prefs.edit().clear().commit()
        }
        val netState = readNetworkState()
        _uiState.update {
            OfflineMapUiState(
                networkState = netState,
                downloadStatus = if (netState != MapNetworkState.OFFLINE) {
                    MapDownloadStatus.NOT_DOWNLOADED
                } else {
                    MapDownloadStatus.WAITING_FOR_NETWORK
                },
                autoDownloadEnabled = false,
                tileRevision = it.tileRevision + 1L
            )
        }
    }

    /**
     * Synchronous fast lookup for smooth Canvas drawing.
     * Falls back seamlessly to cropped parent tiles (up to 5 zoom levels up) when exact zoom is still loading.
     */
    fun lookupCachedTileOrParent(z: Int, x: Int, y: Int): TileLookupResult? {
        val key = cacheKey(z, x, y)
        memoryCache.get(key)?.let { bmp ->
            return TileLookupResult(bmp, FULL_TILE_RECT)
        }

        // Kick off background disk-read or network-fetch for the exact tile
        requestTileLoadAsync(z, x, y)

        // Check cached parent tiles in memory for immediate gap-free rendering
        for (dz in 1..5) {
            val pz = z - dz
            if (pz < 1) break
            val px = x shr dz
            val py = y shr dz
            val pKey = cacheKey(pz, px, py)
            val parentBmp = memoryCache.get(pKey)
            if (parentBmp != null) {
                val factor = 1 shl dz
                val cellW = parentBmp.width / factor
                val cellH = parentBmp.height / factor
                val subX = x and (factor - 1)
                val subY = y and (factor - 1)
                val rect = Rect(
                    subX * cellW,
                    subY * cellH,
                    (subX + 1) * cellW,
                    (subY + 1) * cellH
                )
                return TileLookupResult(parentBmp, rect)
            }
        }
        return null
    }

    fun release() {
        activeDownloadJob?.cancel()
        revisionFlushJob?.cancel()
        networkCallback?.let { cb ->
            try {
                connectivityManager?.unregisterNetworkCallback(cb)
            } catch (t: Throwable) {
                AthletimerLog.w("OfflineTileRepo", "Failed unregistering network callback", t)
            }
        }
        networkCallback = null
    }

    private fun scheduleTileRevisionBump() {
        revisionDirty.set(true)
        if (revisionFlushJob?.isActive == true) return
        revisionFlushJob = scope.launch {
            delay(140L)
            if (revisionDirty.getAndSet(false)) {
                _uiState.update { it.copy(tileRevision = it.tileRevision + 1L) }
            }
        }
    }

    private fun prewarmViewportTiles(lat: Double, lon: Double) {
        var loadedAny = false
        for (z in 14..18) {
            val radius = if (z <= 16) 1 else 2
            val (cx, cy) = SatelliteTileMath.latLonToTile(lat, lon, z)
            val n = 1 shl z
            for (dx in -radius..radius) {
                for (dy in -radius..radius) {
                    val wx = SatelliteTileMath.wrapX(cx + dx, z)
                    val wy = (cy + dy).coerceIn(0, n - 1)
                    val key = cacheKey(z, wx, wy)
                    if (memoryCache.get(key) != null) continue
                    val file = tileFile(z, wx, wy)
                    if (file.exists() && file.length() > 128L) {
                        decodeBitmapSafe(file)?.let { bmp ->
                            memoryCache.put(key, bmp)
                            loadedAny = true
                        }
                    }
                }
            }
        }
        if (loadedAny) {
            scheduleTileRevisionBump()
        }
    }

    private fun requestTileLoadAsync(z: Int, x: Int, y: Int) {
        val key = cacheKey(z, x, y)
        if (inFlightFetches.putIfAbsent(key, true) != null) return

        var acquiredFetchKey: String? = null
        scope.launch {
            try {
                val file = tileFile(z, x, y)
                if (file.exists() && file.length() > 128L) {
                    val bmp = decodeBitmapSafe(file)
                    if (bmp != null) {
                        memoryCache.put(key, bmp)
                        scheduleTileRevisionBump()
                        return@launch
                    }
                }
                val netState = readNetworkState()
                if (netState == MapNetworkState.OFFLINE) return@launch

                // Strict data-friendly zoom budget:
                // - On cellular data: only fetch lightweight z <= 15 regional tiles (crop/upscale locally above z15)
                // - On Wi-Fi: cap live fetches at z <= 17 (skip massive z=18 tiles)
                val maxLiveZoom = if (netState == MapNetworkState.ONLINE_CELLULAR) 15 else 17
                val fetchZ = z.coerceAtMost(maxLiveZoom)
                val shift = z - fetchZ
                val fetchX = SatelliteTileMath.wrapX(x shr shift, fetchZ)
                val fetchY = (y shr shift).coerceIn(0, (1 shl fetchZ) - 1)
                val fetchKey = cacheKey(fetchZ, fetchX, fetchY)
                if (memoryCache.get(fetchKey) != null) return@launch
                if (fetchKey != key) {
                    if (inFlightFetches.putIfAbsent(fetchKey, true) != null) return@launch
                    acquiredFetchKey = fetchKey
                }

                val fetchFile = tileFile(fetchZ, fetchX, fetchY)
                if (fetchFile.exists() && fetchFile.length() > 128L) {
                    decodeBitmapSafe(fetchFile)?.let { bmp ->
                        memoryCache.put(fetchKey, bmp)
                        scheduleTileRevisionBump()
                    }
                    return@launch
                }

                liveTileSemaphore.withPermit {
                    val bytes = fetchAndSaveTile(fetchZ, fetchX, fetchY, fetchFile)
                    if (bytes > 0L) {
                        val totalBytes = sessionBytesAtomic.addAndGet(bytes)
                        val totalTiles = sessionTilesAtomic.incrementAndGet()
                        _uiState.update {
                            it.copy(
                                sessionBytesFetched = totalBytes,
                                sessionTilesFetched = totalTiles
                            )
                        }
                        decodeBitmapSafe(fetchFile)?.let { bmp ->
                            memoryCache.put(fetchKey, bmp)
                            scheduleTileRevisionBump()
                        }
                    }
                }
            } finally {
                acquiredFetchKey?.let { inFlightFetches.remove(it) }
                inFlightFetches.remove(key)
            }
        }
    }

    private fun fetchAndSaveTile(z: Int, x: Int, y: Int, targetFile: File): Long {
        var connection: HttpURLConnection? = null
        var tmpFile: File? = null
        return try {
            targetFile.parentFile?.mkdirs()
            val url = URL(String.format(Locale.US, ESRI_SATELLITE_URL_FORMAT, z, y, x))
            connection = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 7_000
                readTimeout = 8_000
                requestMethod = "GET"
                setRequestProperty("User-Agent", "Athletimer/2.0 (Android Runner Map)")
            }
            if (connection.responseCode !in 200..299) return 0L
            val attemptTmp = File(targetFile.parentFile, "${targetFile.name}.${System.nanoTime()}.tmp")
            tmpFile = attemptTmp
            val writtenBytes = connection.inputStream.use { input ->
                FileOutputStream(attemptTmp).use { output ->
                    input.copyTo(output)
                }
            }
            if (writtenBytes > 128L) {
                if (targetFile.exists()) targetFile.delete()
                if (attemptTmp.renameTo(targetFile)) {
                    writtenBytes
                } else {
                    0L
                }
            } else {
                0L
            }
        } catch (t: Throwable) {
            AthletimerLog.w("OfflineTileRepo", "Tile HTTP fetch failed z=$z x=$x y=$y", t)
            0L
        } finally {
            tmpFile?.let { file ->
                if (file.exists()) {
                    file.delete()
                }
            }
            connection?.disconnect()
        }
    }

    private fun decodeBitmapSafe(file: File): Bitmap? {
        return try {
            val opts = BitmapFactory.Options().apply {
                // RGB_565 halves bitmap RAM footprint while preserving crisp opaque satellite terrain
                inPreferredConfig = Bitmap.Config.RGB_565
                inScaled = false
                inDither = true
            }
            BitmapFactory.decodeFile(file.absolutePath, opts)?.takeIf {
                it.width >= 64 && it.height >= 64
            }
        } catch (t: Throwable) {
            AthletimerLog.w("OfflineTileRepo", "Failed decoding tile bitmap ${file.name}", t)
            null
        }
    }

    private fun maybeAutoDownloadForCurrentLocation() {
        val state = _uiState.value
        // Strict Data-Friendly Guard: never bulk-download 10km pyramids unless explicitly enabled AND on Wi-Fi
        if (!state.autoDownloadEnabled || state.networkState != MapNetworkState.ONLINE_WIFI) return
        val lat = lastKnownLat ?: return
        val lon = lastKnownLon ?: return
        if (activeDownloadJob?.isActive == true) return

        val savedLat = state.centerLatitude
        val savedLon = state.centerLongitude
        val needsNewRegion = savedLat == null || savedLon == null ||
            state.cachedTileCount < 150 ||
            GpsRunTracker.haversineMeters(savedLat, savedLon, lat, lon) > AUTO_REDOWNLOAD_SHIFT_METERS

        if (needsNewRegion) {
            download10KmRadius(centerLat = lat, centerLon = lon, forceRefresh = false)
        }
    }

    private fun readNetworkState(): MapNetworkState {
        val cm = connectivityManager ?: return MapNetworkState.OFFLINE
        return try {
            val network = cm.activeNetwork ?: return MapNetworkState.OFFLINE
            val caps = cm.getNetworkCapabilities(network) ?: return MapNetworkState.OFFLINE
            val hasInternet = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            if (!hasInternet) return MapNetworkState.OFFLINE
            when {
                caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                    caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> MapNetworkState.ONLINE_WIFI
                else -> MapNetworkState.ONLINE_CELLULAR
            }
        } catch (t: Throwable) {
            AthletimerLog.w("OfflineTileRepo", "Failed reading active network state", t)
            MapNetworkState.OFFLINE
        }
    }

    private fun registerNetworkObserver() {
        val cm = connectivityManager ?: return
        val cb = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                refreshNetworkState()
            }

            override fun onLost(network: Network) {
                refreshNetworkState()
            }

            override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
                refreshNetworkState()
            }
        }
        try {
            cm.registerDefaultNetworkCallback(cb)
            networkCallback = cb
        } catch (t: Throwable) {
            AthletimerLog.w("OfflineTileRepo", "Failed registering default network callback", t)
        }
    }

    private fun loadInitialUiState(): OfflineMapUiState {
        val hasLat = prefs.contains(KEY_CENTER_LAT) && prefs.contains(KEY_CENTER_LON)
        val lat = if (hasLat) Double.fromBits(prefs.getLong(KEY_CENTER_LAT, 0L)) else null
        val lon = if (hasLat) Double.fromBits(prefs.getLong(KEY_CENTER_LON, 0L)) else null
        val lastSync = prefs.getLong(KEY_LAST_SYNC_MS, 0L)
        return OfflineMapUiState(
            centerLatitude = lat,
            centerLongitude = lon,
            lastSyncedTimestampMs = lastSync
        )
    }

    private fun saveRegionMetadata(lat: Double, lon: Double, syncedAtMs: Long) {
        prefs.edit()
            .putLong(KEY_CENTER_LAT, lat.toRawBits())
            .putLong(KEY_CENTER_LON, lon.toRawBits())
            .putLong(KEY_LAST_SYNC_MS, syncedAtMs)
            .apply()
    }

    private fun recomputeDiskStats() {
        val (count, bytes) = scanDiskCacheStats()
        _uiState.update { current ->
            val nextStatus = when {
                current.downloadStatus == MapDownloadStatus.DOWNLOADING -> MapDownloadStatus.DOWNLOADING
                count > 0 && current.centerLatitude != null -> MapDownloadStatus.READY_OFFLINE
                !current.isOnline -> MapDownloadStatus.WAITING_FOR_NETWORK
                else -> MapDownloadStatus.NOT_DOWNLOADED
            }
            current.copy(
                cachedTileCount = count,
                cachedBytes = bytes,
                downloadStatus = nextStatus
            )
        }
    }

    private fun scanDiskCacheStats(): Pair<Int, Long> {
        var count = 0
        var totalBytes = 0L
        tileRootDir.walkTopDown().forEach { file ->
            if (file.isFile && file.name.endsWith(".jpg")) {
                count++
                totalBytes += file.length()
            }
        }
        return count to totalBytes
    }

    private fun tileFile(z: Int, x: Int, y: Int): File {
        return File(File(tileRootDir, z.toString()), "${x}_${y}.jpg")
    }

    private fun cacheKey(z: Int, x: Int, y: Int): String = "$z/$x/$y"

    companion object {
        private const val ESRI_SATELLITE_URL_FORMAT =
            "https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/%d/%d/%d"
        private const val PREFS_NAME = "athletimer_offline_map_prefs"
        private const val KEY_CENTER_LAT = "center_lat_bits"
        private const val KEY_CENTER_LON = "center_lon_bits"
        private const val KEY_LAST_SYNC_MS = "last_sync_ms"
        private const val DEFAULT_RADIUS_KM = 10.0
        private const val AUTO_REDOWNLOAD_SHIFT_METERS = 4_000.0
        private val FULL_TILE_RECT = Rect(0, 0, SatelliteTileMath.TILE_SIZE, SatelliteTileMath.TILE_SIZE)
    }
}
