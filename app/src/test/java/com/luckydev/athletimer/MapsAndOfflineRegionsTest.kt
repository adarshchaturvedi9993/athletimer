package com.luckydev.athletimer

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.luckydev.athletimer.domain.model.AppSettings
import com.luckydev.athletimer.domain.model.RoutePoint
import com.luckydev.athletimer.location.BackgroundReadinessState
import com.luckydev.athletimer.location.BackgroundReadinessStatus
import com.luckydev.athletimer.map.MapDownloadStatus
import com.luckydev.athletimer.map.MapNetworkState
import com.luckydev.athletimer.map.MapRegionGeometry
import com.luckydev.athletimer.map.MapStyleProvider
import com.luckydev.athletimer.map.MapVisualStyle
import com.luckydev.athletimer.map.OfflineMapRepository
import com.luckydev.athletimer.map.OfflineMapUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MapsAndOfflineRegionsTest {

    private lateinit var context: Context

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
    }

    @Test
    fun `map style provider returns all 5 OpenFreeMap themes with OSM attribution and no proprietary providers`() {
        assertEquals("https://tiles.openfreemap.org/styles/liberty", MapStyleProvider.LIBERTY_STYLE_URL)
        assertEquals("https://tiles.openfreemap.org/styles/bright", MapStyleProvider.BRIGHT_STYLE_URL)
        assertEquals("https://tiles.openfreemap.org/styles/dark", MapStyleProvider.DARK_STYLE_URL)
        assertEquals("https://tiles.openfreemap.org/styles/positron", MapStyleProvider.POSITRON_STYLE_URL)
        assertEquals("https://tiles.openfreemap.org/styles/fiord", MapStyleProvider.FIORD_STYLE_URL)
        assertEquals("© OpenMapTiles © OpenStreetMap contributors", MapStyleProvider.ATTRIBUTION_TEXT)
        assertEquals(3, MapStyleProvider.DEFAULT_OFFLINE_RADIUS_KM)
        assertEquals(10.0, MapStyleProvider.MIN_OFFLINE_ZOOM, 0.001)
        assertEquals(16.0, MapStyleProvider.MAX_OFFLINE_ZOOM, 0.001)

        assertEquals(5, MapVisualStyle.selectableThemes.size)
        assertEquals(MapVisualStyle.AUTO, MapVisualStyle.fromKey(null))
        assertEquals(MapVisualStyle.AUTO, MapVisualStyle.fromKey("unknown"))
        assertEquals(MapVisualStyle.FIORD, MapVisualStyle.fromKey("fiord"))

        val lightStyle = MapStyleProvider.defaultStyleUrl(isDarkTheme = false)
        val darkStyle = MapStyleProvider.defaultStyleUrl(isDarkTheme = true)
        assertEquals(MapStyleProvider.LIBERTY_STYLE_URL, lightStyle)
        assertEquals(MapStyleProvider.DARK_STYLE_URL, darkStyle)

        assertEquals(MapStyleProvider.LIBERTY_STYLE_URL, MapStyleProvider.styleUrl(MapVisualStyle.AUTO, isDarkTheme = false))
        assertEquals(MapStyleProvider.DARK_STYLE_URL, MapStyleProvider.styleUrl(MapVisualStyle.AUTO, isDarkTheme = true))
        assertEquals(MapStyleProvider.BRIGHT_STYLE_URL, MapStyleProvider.styleUrl(MapVisualStyle.BRIGHT, isDarkTheme = true))
        assertEquals(MapStyleProvider.POSITRON_STYLE_URL, MapStyleProvider.styleUrl(MapVisualStyle.MINIMAL, isDarkTheme = true))
        assertEquals(MapStyleProvider.FIORD_STYLE_URL, MapStyleProvider.styleUrl(MapVisualStyle.FIORD, isDarkTheme = false))

        assertTrue(MapVisualStyle.DARK.isDarkLook(isDarkTheme = false))
        assertTrue(MapVisualStyle.FIORD.isDarkLook(isDarkTheme = false))
        assertFalse(MapVisualStyle.LIBERTY.isDarkLook(isDarkTheme = true))
        assertFalse(MapVisualStyle.BRIGHT.isDarkLook(isDarkTheme = true))
        assertFalse(MapVisualStyle.MINIMAL.isDarkLook(isDarkTheme = true))

        MapVisualStyle.selectableThemes.forEach { theme ->
            val url = MapStyleProvider.styleUrl(theme, isDarkTheme = false)
            assertTrue(url.startsWith("https://tiles.openfreemap.org/styles/"))
            assertFalse(url.contains("arcgisonline.com"))
            assertFalse(url.contains("tile.openstreetmap.org"))
        }
    }

    @Test
    fun `offline region bounds scale with radius clamp safely and expand for active route`() {
        val smallBox = MapRegionGeometry.boundingBoxAround(28.6139, 77.2090, radiusKm = 1.0)
        val defaultBox = MapRegionGeometry.boundingBoxAround(28.6139, 77.2090, radiusKm = 3.0)
        val largeBox = MapRegionGeometry.boundingBoxAround(28.6139, 77.2090, radiusKm = 10.0)

        assertTrue(defaultBox.north > 28.6139 && defaultBox.south < 28.6139)
        assertTrue(defaultBox.east > 77.2090 && defaultBox.west < 77.2090)

        val defaultLatSpan = defaultBox.north - defaultBox.south
        val smallLatSpan = smallBox.north - smallBox.south
        val largeLatSpan = largeBox.north - largeBox.south
        assertTrue(smallLatSpan < defaultLatSpan && defaultLatSpan < largeLatSpan)
        assertEquals(3.0, defaultLatSpan / smallLatSpan, 0.05)

        // Clamping extreme radii & latitudes stays within valid Web Mercator bounds
        val clampedSmall = MapRegionGeometry.boundingBoxAround(0.0, 0.0, radiusKm = 0.05)
        val minAllowed = MapRegionGeometry.boundingBoxAround(0.0, 0.0, radiusKm = 0.5)
        assertEquals(minAllowed.north, clampedSmall.north, 0.0001)

        val clampedMax = MapRegionGeometry.boundingBoxAround(84.9, 179.8, radiusKm = 100.0)
        assertTrue(clampedMax.north <= 85.0)
        assertTrue(clampedMax.east <= 179.9)

        // Null location with <2 route points returns null
        assertNull(MapRegionGeometry.boundingBoxForRouteOrLocation(emptyList(), null, null, 3.0))

        // Route spanning beyond the 3km center expands the box cleanly with padding
        val route = listOf(
            RoutePoint(28.6000, 77.2000, 0.0, 0.0),
            RoutePoint(28.7200, 77.3100, 0.0, 18000.0)
        )
        val routeBox = requireNotNull(
            MapRegionGeometry.boundingBoxForRouteOrLocation(route, centerLat = 28.60, centerLon = 77.20, radiusKm = 3.0)
        )
        assertTrue(routeBox.north > 28.7200)
        assertTrue(routeBox.south < 28.6000)
        assertTrue(routeBox.east > 77.3100)
        assertTrue(routeBox.west < 77.2000)
    }

    @Test
    fun `offline map defaults restrict cellular downloads default to 3km radius max zoom 16 and manage regions`() {
        val defaultSettings = AppSettings()
        assertEquals(false, defaultSettings.autoDownloadOfflineMap)
        assertEquals(3, defaultSettings.offlineMapRadiusKm)
        assertEquals(true, defaultSettings.offlineMapWifiOnly)

        val cellularState = OfflineMapUiState(
            networkState = MapNetworkState.ONLINE_CELLULAR,
            wifiOnly = true,
            sessionBytesFetched = 480 * 1024L
        )
        assertEquals(true, cellularState.isDataSaverActive)
        assertEquals("480 KB", cellularState.sessionDataText)

        val wifiState = cellularState.copy(
            networkState = MapNetworkState.ONLINE_WIFI,
            sessionBytesFetched = 2L * 1024L * 1024L
        )
        assertEquals(false, wifiState.isDataSaverActive)
        assertEquals("2.0 MB", wifiState.sessionDataText)

        val fakeBackend = FakeOfflineMapBackend()
        var currentNet = MapNetworkState.ONLINE_CELLULAR
        val repo = OfflineMapRepository(
            context = context,
            backend = fakeBackend,
            initialNetworkDetector = { currentNet }
        )
        try {
            repo.downloadArea(centerLat = 28.6139, centerLon = 77.2090)
            assertEquals(MapDownloadStatus.WAITING_FOR_NETWORK, repo.uiState.value.downloadStatus)
            assertEquals(0, repo.uiState.value.regionCount)

            currentNet = MapNetworkState.ONLINE_WIFI
            repo.refreshNetworkState()
            repo.downloadArea(centerLat = 28.6139, centerLon = 77.2090)
            assertEquals(MapStyleProvider.MIN_OFFLINE_ZOOM, fakeBackend.lastMinZoom, 0.001)
            assertEquals(MapStyleProvider.MAX_OFFLINE_ZOOM, fakeBackend.lastMaxZoom, 0.001)
            assertEquals(MapDownloadStatus.READY_OFFLINE, repo.uiState.value.downloadStatus)
            assertEquals(1, repo.uiState.value.regionCount)
            assertEquals("2.0 MB", repo.uiState.value.cachedSizeMbText)

            val regionId = repo.uiState.value.regions.first().id
            repo.deleteRegion(regionId)
            assertEquals(0, repo.uiState.value.regionCount)
            assertEquals(MapDownloadStatus.NOT_DOWNLOADED, repo.uiState.value.downloadStatus)
        } finally {
            repo.release()
        }
    }

    @Test
    fun `background readiness state transitions from blocked to partial to unlimited ready`() {
        val blocked = BackgroundReadinessState(
            hasFineLocation = false,
            hasBackgroundLocation = false,
            hasNotifications = false,
            isIgnoringBatteryOptimizations = false
        )
        assertEquals(BackgroundReadinessStatus.BLOCKED, blocked.status)

        val partial = blocked.copy(hasFineLocation = true)
        assertEquals(BackgroundReadinessStatus.PARTIAL_LIMITED, partial.status)

        val unlimited = partial.copy(
            hasBackgroundLocation = true,
            hasActivityRecognition = true,
            hasNotifications = true,
            isIgnoringBatteryOptimizations = true
        )
        assertEquals(BackgroundReadinessStatus.UNLIMITED_READY, unlimited.status)
        assertEquals(true, unlimited.isFullyUnrestricted)
    }
}
