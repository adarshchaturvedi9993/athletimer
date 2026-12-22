package com.virgees.deltarun.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.Looper
import android.os.SystemClock
import androidx.core.content.ContextCompat
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.Granularity
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.virgees.deltarun.util.DeltaRunLog

class LocationTrackingClient(
    private val context: Context,
    private val onSample: (GpsSample) -> Unit,
    private val onMapSeed: ((Double, Double) -> Unit)? = null,
    private val onGnssDiagnostics: ((GnssDiagnosticsSnapshot) -> Unit)? = null
) {
    private val fusedClient: FusedLocationProviderClient by lazy {
        LocationServices.getFusedLocationProviderClient(context)
    }
    private val locationManager: LocationManager? by lazy {
        context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
    }
    private val gnssMonitor: GnssPrecisionMonitor by lazy {
        GnssPrecisionMonitor(context) { snapshot ->
            onGnssDiagnostics?.invoke(snapshot)
        }
    }

    private var isStarted = false
    private var isPassiveMode = false
    private var usingFused = false
    private var fusedCallback: LocationCallback? = null
    private var managerListener: LocationListener? = null
    private var lastDispatchedElapsedNanos: Long = 0L

    fun hasFineLocationPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun hasLocationPermission(): Boolean {
        val fine = hasFineLocationPermission()
        val coarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    @SuppressLint("MissingPermission")
    fun startUpdates(passive: Boolean = false) {
        if (!hasLocationPermission()) return
        if (isStarted && isPassiveMode == passive) return
        if (isStarted) {
            stopUpdates()
        }
        isPassiveMode = passive
        lastDispatchedElapsedNanos = 0L

        if (hasFineLocationPermission()) {
            gnssMonitor.start(enableRawMeasurements = !passive)
        }

        val gpsEnabled = hasFineLocationPermission() && runCatching {
            locationManager?.isProviderEnabled(LocationManager.GPS_PROVIDER) == true
        }.getOrDefault(false)

        // During active outdoor runs, bind directly to raw GNSS (GPS_PROVIDER) when available
        // so Wi-Fi/cell tower positioning cannot pull the runner's track off-course.
        if (!passive && gpsEnabled) {
            seedFromLastKnownLocationManager()
            startLocationManagerUpdates(passive = false, forceGpsOnly = true)
            usingFused = false
            isStarted = true
            return
        }

        val gmsAvailable = try {
            GoogleApiAvailability.getInstance()
                .isGooglePlayServicesAvailable(context) == ConnectionResult.SUCCESS
        } catch (t: Throwable) {
            DeltaRunLog.w("LocationTrackingClient", "Failed checking Google Play Services availability", t)
            false
        }

        if (gmsAvailable) {
            try {
                startFusedUpdates(passive)
                usingFused = true
                isStarted = true
                return
            } catch (t: Throwable) {
                DeltaRunLog.w("LocationTrackingClient", "Fused location updates failed; falling back to LocationManager", t)
            }
        }

        startLocationManagerUpdates(passive = passive, forceGpsOnly = false)
        usingFused = false
        isStarted = true
    }

    fun stopUpdates() {
        if (!isStarted) return
        isStarted = false
        isPassiveMode = false
        lastDispatchedElapsedNanos = 0L

        gnssMonitor.stop()

        fusedCallback?.let { cb ->
            try {
                fusedClient.removeLocationUpdates(cb)
            } catch (t: Throwable) {
                DeltaRunLog.w("LocationTrackingClient", "Failed removing fused location updates", t)
            }
        }
        fusedCallback = null

        managerListener?.let { listener ->
            try {
                locationManager?.removeUpdates(listener)
            } catch (t: Throwable) {
                DeltaRunLog.w("LocationTrackingClient", "Failed removing LocationManager updates", t)
            }
        }
        managerListener = null
    }

    @SuppressLint("MissingPermission")
    private fun startFusedUpdates(passive: Boolean) {
        val priority = if (passive) {
            Priority.PRIORITY_BALANCED_POWER_ACCURACY
        } else {
            Priority.PRIORITY_HIGH_ACCURACY
        }
        val intervalMs = if (passive) PASSIVE_INTERVAL_MS else ACTIVE_INTERVAL_MS
        val minIntervalMs = if (passive) PASSIVE_MIN_INTERVAL_MS else ACTIVE_MIN_INTERVAL_MS
        val maxDelayMs = if (passive) PASSIVE_MAX_DELAY_MS else ACTIVE_MAX_DELAY_MS
        val minDistanceMeters = if (passive) PASSIVE_MIN_DISTANCE_METERS else ACTIVE_MIN_DISTANCE_METERS
        val request = LocationRequest.Builder(priority, intervalMs)
            .setGranularity(Granularity.GRANULARITY_FINE)
            .setMinUpdateIntervalMillis(minIntervalMs)
            .setMaxUpdateDelayMillis(maxDelayMs)
            .setMinUpdateDistanceMeters(minDistanceMeters)
            .setWaitForAccurateLocation(false)
            .build()

        val callback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                for (location in result.locations) {
                    dispatchLocation(location)
                }
            }
        }
        fusedCallback = callback

        fusedClient.lastLocation.addOnSuccessListener { last ->
            if (last != null && isValidCoordinate(last.latitude, last.longitude)) {
                onMapSeed?.invoke(last.latitude, last.longitude)
                if (isLocationFresh(last)) {
                    dispatchLocation(last)
                }
            }
        }
        fusedClient.requestLocationUpdates(request, callback, Looper.getMainLooper())
    }

    @SuppressLint("MissingPermission")
    private fun seedFromLastKnownLocationManager() {
        val manager = locationManager ?: return
        val seedProviders = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
        for (provider in seedProviders) {
            runCatching {
                if (manager.isProviderEnabled(provider)) {
                    manager.getLastKnownLocation(provider)?.let { last ->
                        if (isValidCoordinate(last.latitude, last.longitude)) {
                            onMapSeed?.invoke(last.latitude, last.longitude)
                            if (provider == LocationManager.GPS_PROVIDER && isLocationFresh(last)) {
                                dispatchLocation(last)
                            }
                        }
                    }
                }
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun startLocationManagerUpdates(passive: Boolean, forceGpsOnly: Boolean) {
        val manager = locationManager ?: return
        val listener = object : LocationListener {
            override fun onLocationChanged(location: Location) {
                dispatchLocation(location)
            }

            @Deprecated("Deprecated in Java")
            override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit
            override fun onProviderEnabled(provider: String) = Unit
            override fun onProviderDisabled(provider: String) = Unit
        }
        managerListener = listener

        if (!forceGpsOnly) {
            seedFromLastKnownLocationManager()
        }

        val gpsEnabled = hasFineLocationPermission() && runCatching {
            manager.isProviderEnabled(LocationManager.GPS_PROVIDER)
        }.getOrDefault(false)

        val activeProvider = when {
            forceGpsOnly && gpsEnabled -> LocationManager.GPS_PROVIDER
            gpsEnabled -> LocationManager.GPS_PROVIDER
            runCatching { manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER) }.getOrDefault(false) ->
                LocationManager.NETWORK_PROVIDER
            else -> null
        }

        if (activeProvider != null) {
            try {
                manager.requestLocationUpdates(
                    activeProvider,
                    if (passive) PASSIVE_INTERVAL_MS else ACTIVE_LM_INTERVAL_MS,
                    if (passive) PASSIVE_MIN_DISTANCE_METERS else ACTIVE_MIN_DISTANCE_METERS,
                    listener,
                    Looper.getMainLooper()
                )
            } catch (t: Throwable) {
                DeltaRunLog.w("LocationTrackingClient", "Failed registering LocationManager provider=$activeProvider", t)
            }
        }
    }

    private fun isLocationFresh(location: Location): Boolean {
        val elapsedNanos = location.elapsedRealtimeNanos
        if (elapsedNanos <= 0L) return false
        val ageNanos = SystemClock.elapsedRealtimeNanos() - elapsedNanos
        return ageNanos in 0L..MAX_CACHED_LOCATION_AGE_NANOS
    }

    private fun dispatchLocation(location: Location) {
        val isMockLocation = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            location.isMock
        } else {
            @Suppress("DEPRECATION")
            location.isFromMockProvider
        }
        if (isMockLocation) {
            DeltaRunLog.w("LocationTrackingClient", "Received mock location fix from provider=${location.provider}")
        }

        val bearingAccuracyDeg = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && location.hasBearingAccuracy()) {
            location.bearingAccuracyDegrees.takeIf { it.isFinite() && it > 0f }
        } else {
            null
        }
        val validBearing = if (location.hasBearing() && location.bearing.isFinite()) {
            if (bearingAccuracyDeg == null || bearingAccuracyDeg <= 45f) location.bearing else null
        } else {
            null
        }

        val speedAccuracyMps = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && location.hasSpeedAccuracy()) {
            location.speedAccuracyMetersPerSecond.takeIf { it.isFinite() && it > 0f }
        } else {
            null
        }

        val verticalAccuracyMeters = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && location.hasVerticalAccuracy()) {
            location.verticalAccuracyMeters.takeIf { it.isFinite() && it > 0f }
        } else {
            null
        }

        val hasMsl = Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE && location.hasMslAltitude()
        val resolvedHasAlt = hasMsl || location.hasAltitude()
        val resolvedAltitude = if (hasMsl) location.mslAltitudeMeters else location.altitude
        val resolvedVertAcc = if (hasMsl && location.hasMslAltitudeAccuracy()) {
            location.mslAltitudeAccuracyMeters.takeIf { it.isFinite() && it > 0f } ?: verticalAccuracyMeters
        } else {
            verticalAccuracyMeters
        }

        val sampleElapsedNanos = if (location.elapsedRealtimeNanos > 0L) {
            location.elapsedRealtimeNanos
        } else {
            SystemClock.elapsedRealtimeNanos()
        }
        val sample = toValidatedSampleOrNull(
            latitude = location.latitude,
            longitude = location.longitude,
            hasAltitude = resolvedHasAlt,
            altitudeMeters = resolvedAltitude,
            hasAccuracy = location.hasAccuracy(),
            accuracyMeters = location.accuracy,
            hasSpeed = location.hasSpeed(),
            speedMps = location.speed,
            bearingDeg = validBearing,
            elapsedRealtimeNanos = sampleElapsedNanos,
            lastAcceptedElapsedNanos = lastDispatchedElapsedNanos,
            timestampMs = System.currentTimeMillis(),
            verticalAccuracyMeters = resolvedVertAcc,
            speedAccuracyMps = speedAccuracyMps,
            bearingAccuracyDeg = bearingAccuracyDeg
        ) ?: return
        lastDispatchedElapsedNanos = sample.elapsedRealtimeNanos
        onSample(sample)
    }

    companion object {
        private const val MAX_CACHED_LOCATION_AGE_NANOS = 2_500_000_000L
        private const val ACTIVE_INTERVAL_MS = 1_000L
        private const val ACTIVE_MIN_INTERVAL_MS = 500L
        private const val ACTIVE_MAX_DELAY_MS = 0L
        private const val ACTIVE_MIN_DISTANCE_METERS = 0f
        private const val ACTIVE_LM_INTERVAL_MS = 500L
        private const val PASSIVE_INTERVAL_MS = 5_000L
        private const val PASSIVE_MIN_INTERVAL_MS = 3_000L
        private const val PASSIVE_MAX_DELAY_MS = 8_000L
        private const val PASSIVE_MIN_DISTANCE_METERS = 5.0f
        const val UNCALIBRATED_ACCURACY_METERS = 999f

        fun isValidCoordinate(latitude: Double, longitude: Double): Boolean {
            return latitude.isFinite() &&
                longitude.isFinite() &&
                latitude in -90.0..90.0 &&
                longitude in -180.0..180.0 &&
                !(latitude == 0.0 && longitude == 0.0)
        }

        fun toValidatedSampleOrNull(
            latitude: Double,
            longitude: Double,
            hasAltitude: Boolean,
            altitudeMeters: Double,
            hasAccuracy: Boolean,
            accuracyMeters: Float,
            hasSpeed: Boolean,
            speedMps: Float,
            bearingDeg: Float?,
            elapsedRealtimeNanos: Long,
            lastAcceptedElapsedNanos: Long,
            timestampMs: Long,
            verticalAccuracyMeters: Float? = null,
            speedAccuracyMps: Float? = null,
            bearingAccuracyDeg: Float? = null
        ): GpsSample? {
            if (!isValidCoordinate(latitude, longitude)) return null
            if (lastAcceptedElapsedNanos > 0L && elapsedRealtimeNanos > 0L &&
                elapsedRealtimeNanos < lastAcceptedElapsedNanos
            ) {
                return null
            }
            val safeAccuracy = if (hasAccuracy && accuracyMeters.isFinite() && accuracyMeters > 0f) {
                accuracyMeters
            } else {
                UNCALIBRATED_ACCURACY_METERS
            }
            val validAlt = hasAltitude && altitudeMeters.isFinite()
            val safeAlt = if (validAlt) altitudeMeters else 0.0
            val safeSpeed = if (hasSpeed && speedMps.isFinite() && speedMps >= 0f) speedMps else null
            val safeBearing = bearingDeg?.takeIf { it.isFinite() }
            return GpsSample(
                latitude = latitude,
                longitude = longitude,
                altitudeMeters = safeAlt,
                accuracyMeters = safeAccuracy,
                speedMps = safeSpeed,
                bearingDeg = safeBearing,
                elapsedRealtimeNanos = elapsedRealtimeNanos,
                timestampMs = timestampMs,
                hasAltitude = validAlt,
                verticalAccuracyMeters = verticalAccuracyMeters?.takeIf { it.isFinite() && it > 0f },
                speedAccuracyMps = speedAccuracyMps?.takeIf { it.isFinite() && it > 0f },
                bearingAccuracyDeg = bearingAccuracyDeg?.takeIf { it.isFinite() && it > 0f }
            )
        }
    }
}
