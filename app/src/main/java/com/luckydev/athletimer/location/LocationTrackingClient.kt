package com.luckydev.athletimer.location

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
import com.luckydev.athletimer.util.AthletimerLog

class LocationTrackingClient(
    private val context: Context,
    private val onSample: (GpsSample) -> Unit,
    private val onMapSeed: ((Double, Double) -> Unit)? = null
) {
    private val fusedClient: FusedLocationProviderClient by lazy {
        LocationServices.getFusedLocationProviderClient(context)
    }
    private val locationManager: LocationManager? by lazy {
        context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
    }

    private var isStarted = false
    private var usingFused = false
    private var fusedCallback: LocationCallback? = null
    private var managerListener: LocationListener? = null

    fun hasLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    @SuppressLint("MissingPermission")
    fun startUpdates() {
        if (isStarted || !hasLocationPermission()) return

        val gmsAvailable = try {
            GoogleApiAvailability.getInstance()
                .isGooglePlayServicesAvailable(context) == ConnectionResult.SUCCESS
        } catch (t: Throwable) {
            AthletimerLog.w("LocationTrackingClient", "Failed checking Google Play Services availability", t)
            false
        }

        if (gmsAvailable) {
            try {
                startFusedUpdates()
                usingFused = true
                isStarted = true
                return
            } catch (t: Throwable) {
                AthletimerLog.w("LocationTrackingClient", "Fused location updates failed; falling back to LocationManager", t)
            }
        }

        startLocationManagerUpdates()
        usingFused = false
        isStarted = true
    }

    fun stopUpdates() {
        if (!isStarted) return
        isStarted = false

        fusedCallback?.let { cb ->
            try {
                fusedClient.removeLocationUpdates(cb)
            } catch (t: Throwable) {
                AthletimerLog.w("LocationTrackingClient", "Failed removing fused location updates", t)
            }
        }
        fusedCallback = null

        managerListener?.let { listener ->
            try {
                locationManager?.removeUpdates(listener)
            } catch (t: Throwable) {
                AthletimerLog.w("LocationTrackingClient", "Failed removing LocationManager updates", t)
            }
        }
        managerListener = null
    }

    @SuppressLint("MissingPermission")
    private fun startFusedUpdates() {
        val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 500L)
            .setGranularity(Granularity.GRANULARITY_FINE)
            .setMinUpdateIntervalMillis(250L)
            .setMaxUpdateDelayMillis(800L)
            .setMinUpdateDistanceMeters(0.0f)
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
            if (last != null) {
                onMapSeed?.invoke(last.latitude, last.longitude)
                if (isLocationFresh(last)) {
                    dispatchLocation(last)
                }
            }
        }
        fusedClient.requestLocationUpdates(request, callback, Looper.getMainLooper())
    }

    @SuppressLint("MissingPermission")
    private fun startLocationManagerUpdates() {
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

        val providers = listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER
        )
        providers.forEach { provider ->
            try {
                if (manager.isProviderEnabled(provider)) {
                    manager.getLastKnownLocation(provider)
                        ?.let { last ->
                            onMapSeed?.invoke(last.latitude, last.longitude)
                            if (isLocationFresh(last)) {
                                dispatchLocation(last)
                            }
                        }
                    manager.requestLocationUpdates(
                        provider,
                        500L,
                        0.0f,
                        listener,
                        Looper.getMainLooper()
                    )
                }
            } catch (t: Throwable) {
                AthletimerLog.w("LocationTrackingClient", "Failed registering LocationManager provider=$provider", t)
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
        val validBearing = if (location.hasBearing()) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && location.hasBearingAccuracy()) {
                if (location.bearingAccuracyDegrees <= 45f) location.bearing else null
            } else {
                location.bearing
            }
        } else {
            null
        }
        val sample = GpsSample(
            latitude = location.latitude,
            longitude = location.longitude,
            altitudeMeters = if (location.hasAltitude()) location.altitude else 0.0,
            accuracyMeters = if (location.hasAccuracy()) location.accuracy else 25f,
            speedMps = if (location.hasSpeed()) location.speed else null,
            bearingDeg = validBearing,
            elapsedRealtimeNanos = if (location.elapsedRealtimeNanos > 0L) {
                location.elapsedRealtimeNanos
            } else {
                SystemClock.elapsedRealtimeNanos()
            },
            timestampMs = System.currentTimeMillis()
        )
        onSample(sample)
    }

    companion object {
        private const val MAX_CACHED_LOCATION_AGE_NANOS = 2_500_000_000L
    }
}
