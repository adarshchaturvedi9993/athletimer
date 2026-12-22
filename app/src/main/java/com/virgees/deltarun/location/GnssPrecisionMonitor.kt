package com.virgees.deltarun.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.GnssMeasurement
import android.location.GnssMeasurementsEvent
import android.location.GnssStatus
import android.location.LocationManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.core.content.ContextCompat
import com.virgees.deltarun.util.DeltaRunLog
import kotlin.math.abs

/**
 * Real hardware GNSS diagnostics snapshot populated by [GnssStatus.Callback]
 * and [GnssMeasurementsEvent.Callback] (zero simulated values).
 */
data class GnssDiagnosticsSnapshot(
    val satellitesVisible: Int = 0,
    val satellitesUsed: Int = 0,
    val meanCn0DbHz: Float = 0f,
    val hasDualFrequencyL5: Boolean = false,
    val hasCarrierPhaseAdr: Boolean = false,
    val constellationCount: Int = 0,
    val dualFreqRawCount: Int = 0,
    val rawMeasurementsSupported: Boolean = false,
    val measurementNoiseMultiplier: Float = 1.0f
) {
    fun buildQualityBadge(): String {
        if (satellitesUsed <= 0) return ""
        return if (hasDualFrequencyL5) {
            "L1+L5 · $satellitesUsed SAT"
        } else {
            "GNSS · $satellitesUsed SAT"
        }
    }

    fun buildCorrectionMode(): String {
        val base = "2D KALMAN + DOPPLER + IMU"
        return when {
            hasDualFrequencyL5 && hasCarrierPhaseAdr -> "L1+L5 ADR · $base"
            hasDualFrequencyL5 -> "L1+L5 · $base"
            else -> base
        }
    }
}

/**
 * Monitors real multi-constellation GNSS satellite status, signal quality (C/N0),
 * dual-frequency L1/L5 carrier presence, and raw carrier-phase ADR availability.
 * Feeds physics-based measurement noise scaling directly into [Kalman2DPositionFilter].
 */
class GnssPrecisionMonitor(
    private val context: Context,
    private val onSnapshot: (GnssDiagnosticsSnapshot) -> Unit
) {
    private val locationManager: LocationManager? by lazy {
        context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
    }
    private val mainHandler = Handler(Looper.getMainLooper())

    private var statusRegistered = false
    private var measurementsRegistered = false
    private var rawMeasurementsActive = false
    private var latestSnapshot = GnssDiagnosticsSnapshot()

    private var latestRawDualFreqCount = 0
    private var latestHasAdr = false

    private val statusCallback = object : GnssStatus.Callback() {
        override fun onSatelliteStatusChanged(status: GnssStatus) {
            val count = status.satelliteCount
            var used = 0
            var cn0Sum = 0f
            var cn0Count = 0
            var hasL1Band = false
            var hasSecondaryBand = false
            val constellations = HashSet<Int>(8)

            for (i in 0 until count) {
                val usedInFix = status.usedInFix(i)
                val cn0 = status.getCn0DbHz(i)
                if (usedInFix) {
                    used++
                    if (cn0.isFinite() && cn0 > 0f) {
                        cn0Sum += cn0
                        cn0Count++
                    }
                    constellations.add(status.getConstellationType(i))
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && status.hasCarrierFrequencyHz(i)) {
                        val freqMHz = status.getCarrierFrequencyHz(i) / 1_000_000f
                        if (isL1PrimaryBand(freqMHz)) hasL1Band = true
                        if (isL5OrSecondaryBand(freqMHz)) hasSecondaryBand = true
                    }
                }
            }

            val meanCn0 = if (cn0Count > 0) cn0Sum / cn0Count else 0f
            val dualFreq = (hasL1Band && hasSecondaryBand) || latestRawDualFreqCount >= 2
            val noiseMultiplier = computeNoiseMultiplier(
                satellitesUsed = used,
                meanCn0DbHz = meanCn0,
                hasDualFrequency = dualFreq,
                hasCarrierPhaseAdr = latestHasAdr,
                constellationCount = constellations.size
            )

            latestSnapshot = GnssDiagnosticsSnapshot(
                satellitesVisible = count,
                satellitesUsed = used,
                meanCn0DbHz = meanCn0,
                hasDualFrequencyL5 = dualFreq,
                hasCarrierPhaseAdr = latestHasAdr,
                constellationCount = constellations.size,
                dualFreqRawCount = latestRawDualFreqCount,
                rawMeasurementsSupported = rawMeasurementsActive,
                measurementNoiseMultiplier = noiseMultiplier
            )
            onSnapshot(latestSnapshot)
        }
    }

    private val measurementsCallback = object : GnssMeasurementsEvent.Callback() {
        override fun onGnssMeasurementsReceived(eventArgs: GnssMeasurementsEvent) {
            var dualFreqCount = 0
            var adrValidCount = 0

            for (measurement in eventArgs.measurements) {
                val adrState = measurement.accumulatedDeltaRangeState
                if ((adrState and GnssMeasurement.ADR_STATE_VALID) != 0 &&
                    (adrState and GnssMeasurement.ADR_STATE_CYCLE_SLIP) == 0
                ) {
                    adrValidCount++
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && measurement.hasCarrierFrequencyHz()) {
                    val freqMHz = measurement.carrierFrequencyHz / 1_000_000f
                    if (isL5OrSecondaryBand(freqMHz) && measurement.cn0DbHz >= 22.0) {
                        dualFreqCount++
                    }
                }
            }

            latestRawDualFreqCount = dualFreqCount
            latestHasAdr = adrValidCount >= 4
            rawMeasurementsActive = true

            val dualFreq = latestSnapshot.hasDualFrequencyL5 || dualFreqCount >= 2
            val updated = latestSnapshot.copy(
                hasDualFrequencyL5 = dualFreq,
                hasCarrierPhaseAdr = latestHasAdr,
                dualFreqRawCount = dualFreqCount,
                rawMeasurementsSupported = true,
                measurementNoiseMultiplier = computeNoiseMultiplier(
                    satellitesUsed = latestSnapshot.satellitesUsed,
                    meanCn0DbHz = latestSnapshot.meanCn0DbHz,
                    hasDualFrequency = dualFreq,
                    hasCarrierPhaseAdr = latestHasAdr,
                    constellationCount = latestSnapshot.constellationCount
                )
            )
            if (updated != latestSnapshot) {
                latestSnapshot = updated
                onSnapshot(updated)
            }
        }
    }

    fun currentSnapshot(): GnssDiagnosticsSnapshot = latestSnapshot

    @SuppressLint("MissingPermission")
    fun start(enableRawMeasurements: Boolean) {
        val manager = locationManager ?: return
        val hasFine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasFine) return

        if (!statusRegistered) {
            statusRegistered = try {
                manager.registerGnssStatusCallback(statusCallback, mainHandler)
            } catch (t: Throwable) {
                DeltaRunLog.w("GnssPrecisionMonitor", "Failed registering GnssStatus callback", t)
                false
            }
        }

        if (enableRawMeasurements && !measurementsRegistered) {
            measurementsRegistered = try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    manager.registerGnssMeasurementsCallback(
                        ContextCompat.getMainExecutor(context),
                        measurementsCallback
                    )
                } else {
                    @Suppress("DEPRECATION")
                    manager.registerGnssMeasurementsCallback(measurementsCallback, mainHandler)
                }
            } catch (t: Throwable) {
                DeltaRunLog.w("GnssPrecisionMonitor", "Raw GNSS measurements unavailable on this device", t)
                false
            }
        } else if (!enableRawMeasurements && measurementsRegistered) {
            unregisterMeasurementsOnly()
        }
    }

    fun stop() {
        val manager = locationManager
        if (statusRegistered && manager != null) {
            runCatching { manager.unregisterGnssStatusCallback(statusCallback) }
        }
        statusRegistered = false
        unregisterMeasurementsOnly()
        latestRawDualFreqCount = 0
        latestHasAdr = false
    }

    private fun unregisterMeasurementsOnly() {
        val manager = locationManager
        if (measurementsRegistered && manager != null) {
            runCatching { manager.unregisterGnssMeasurementsCallback(measurementsCallback) }
        }
        measurementsRegistered = false
        rawMeasurementsActive = false
    }

    companion object {
        private fun isL1PrimaryBand(freqMHz: Float): Boolean {
            // GPS L1 / Galileo E1 / QZSS L1 (~1575.42 MHz), BeiDou B1I/B1C (~1561-1575 MHz), GLONASS L1 (~1598-1606 MHz)
            return abs(freqMHz - 1575.42f) <= 20f || (freqMHz in 1595f..1612f)
        }

        private fun isL5OrSecondaryBand(freqMHz: Float): Boolean {
            // GPS/QZSS L5 / Galileo E5a / BeiDou B2a / NavIC L5 (~1176.45 MHz)
            // Galileo E5b / BeiDou B2b (~1207.14 MHz), GPS L2 (~1227.60 MHz), GLONASS L2 (~1242-1250 MHz)
            return abs(freqMHz - 1176.45f) <= 20f ||
                abs(freqMHz - 1207.14f) <= 15f ||
                abs(freqMHz - 1227.60f) <= 15f ||
                (freqMHz in 1240f..1255f)
        }

        /**
         * Derives a physics-informed Kalman measurement variance multiplier from real GNSS metrics.
         * Dual-frequency L1+L5 + strong C/N0 + multi-constellation diversity lowers variance;
         * weak canopy/urban-canyon C/N0 or sparse satellites inflate variance to suppress drift.
         */
        fun computeNoiseMultiplier(
            satellitesUsed: Int,
            meanCn0DbHz: Float,
            hasDualFrequency: Boolean,
            hasCarrierPhaseAdr: Boolean,
            constellationCount: Int
        ): Float {
            if (satellitesUsed <= 0) return 1.0f
            var mult = 1.0f
            if (hasDualFrequency) mult *= 0.72f
            if (hasCarrierPhaseAdr) mult *= 0.88f
            if (constellationCount >= 3) mult *= 0.90f

            mult *= when {
                meanCn0DbHz >= 36f -> 0.82f
                meanCn0DbHz >= 30f -> 0.95f
                meanCn0DbHz in 1f..22f -> 1.85f
                meanCn0DbHz in 22f..26f -> 1.35f
                else -> 1.0f
            }

            mult *= when {
                satellitesUsed >= 16 -> 0.85f
                satellitesUsed >= 10 -> 0.95f
                satellitesUsed < 6 -> 1.75f
                else -> 1.0f
            }

            return mult.coerceIn(0.45f, 3.5f)
        }
    }
}
