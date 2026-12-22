package com.virgees.deltarun.location

import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Pure-Kotlin 4-state Constant-Velocity 2D Kalman Filter operating in a local
 * ENU (East-North-Up) tangent plane `[x, y, vx, vy]` with:
 * - Mahalanobis chi-square innovation gating to reject multipath reflections
 * - Carrier Doppler velocity fusion (`speedMps` + `bearingDeg`)
 * - ZUPT (Zero-Velocity Update) stationary clamping
 * - Dynamic GNSS signal-quality variance scaling from [GnssPrecisionMonitor]
 */
class Kalman2DPositionFilter {

    private var originLat: Double = 0.0
    private var originLon: Double = 0.0
    private var cosOriginLat: Double = 1.0
    private var isInitialized: Boolean = false

    // State vector: [x (East m), y (North m), vx (m/s), vy (m/s)]
    private var x: Double = 0.0
    private var y: Double = 0.0
    private var vx: Double = 0.0
    private var vy: Double = 0.0

    // Symmetric 4x4 covariance matrix P (stored row-major)
    private val p = DoubleArray(16)

    private var lastElapsedNanos: Long = 0L

    var rejectedOutliersCount: Int = 0
        private set

    fun reset() {
        isInitialized = false
        originLat = 0.0
        originLon = 0.0
        cosOriginLat = 1.0
        x = 0.0
        y = 0.0
        vx = 0.0
        vy = 0.0
        p.fill(0.0)
        lastElapsedNanos = 0L
        rejectedOutliersCount = 0
    }

    fun isReady(): Boolean = isInitialized

    fun initialize(
        lat: Double,
        lon: Double,
        horizontalAccuracyMeters: Float,
        elapsedNanos: Long
    ) {
        originLat = lat
        originLon = lon
        cosOriginLat = cos(Math.toRadians(lat)).coerceAtLeast(0.2)
        x = 0.0
        y = 0.0
        vx = 0.0
        vy = 0.0
        val posVar = (horizontalAccuracyMeters.coerceIn(0.8f, 30f).toDouble()).let { it * it }
        val velVar = 9.0 // (3 m/s)^2 initial velocity uncertainty
        p.fill(0.0)
        p[0] = posVar
        p[5] = posVar
        p[10] = velVar
        p[15] = velVar
        lastElapsedNanos = elapsedNanos
        rejectedOutliersCount = 0
        isInitialized = true
    }

    /**
     * Predicts position and velocity forward to [elapsedNanos].
     */
    fun predict(elapsedNanos: Long, isStationaryLocked: Boolean) {
        if (!isInitialized) return
        val rawDtSec = if (lastElapsedNanos > 0L && elapsedNanos > lastElapsedNanos) {
            (elapsedNanos - lastElapsedNanos) / 1_000_000_000.0
        } else {
            return
        }
        if (rawDtSec < 0.01) return
        lastElapsedNanos = elapsedNanos

        // Coast velocity for at most 5s so a long dropout cannot overshoot wildly
        val dtSec = rawDtSec.coerceAtMost(5.0)
        x += vx * dtSec
        y += vy * dtSec

        // Process noise covariance Q for continuous white-noise acceleration model
        val sigmaA = if (isStationaryLocked) STATIONARY_ACCEL_SIGMA else RUNNING_ACCEL_SIGMA
        val qScale = sigmaA * sigmaA
        val dt2 = dtSec * dtSec
        val dt3 = dt2 * dtSec
        val dt4 = dt3 * dtSec
        val qPos = 0.25 * dt4 * qScale
        val qPosVel = 0.5 * dt3 * qScale
        val qVel = dt2 * qScale

        // On multi-second GNSS dropouts (> 5s), expand position variance proportionally
        // to plausible runner travel so valid re-acquisition fixes pass the outlier gate.
        val extraGapVar = if (rawDtSec > 5.0 && !isStationaryLocked) {
            val extraSec = (rawDtSec - 5.0).coerceAtMost(60.0)
            (extraSec * 4.0) * (extraSec * 4.0)
        } else {
            0.0
        }

        // P' = F * P * F^T + Q (expanded analytically for speed & zero allocations)
        val p00 = p[0]; val p01 = p[1]; val p02 = p[2]; val p03 = p[3]
        val p11 = p[5]; val p12 = p[6]; val p13 = p[7]
        val p22 = p[10]; val p23 = p[11]
        val p33 = p[15]

        val np00 = p00 + 2.0 * dtSec * p02 + dt2 * p22 + qPos + extraGapVar
        val np01 = p01 + dtSec * (p03 + p12) + dt2 * p23
        val np02 = p02 + dtSec * p22 + qPosVel
        val np03 = p03 + dtSec * p23
        val np11 = p11 + 2.0 * dtSec * p13 + dt2 * p33 + qPos + extraGapVar
        val np12 = p12 + dtSec * p23
        val np13 = p13 + dtSec * p33 + qPosVel
        val np22 = p22 + qVel
        val np23 = p23
        val np33 = p33 + qVel

        setSymmetric(np00, np01, np02, np03, np11, np12, np13, np22, np23, np33)
    }

    /**
     * Fuses a GNSS horizontal position fix into the filter.
     * Returns null if rejected by the Mahalanobis chi-square outlier gate (multipath spike).
     */
    fun updatePosition(
        lat: Double,
        lon: Double,
        horizontalAccuracyMeters: Float,
        noiseMultiplier: Float = 1.0f,
        rejectOutliers: Boolean = true
    ): Pair<Double, Double>? {
        if (!isInitialized) return lat to lon

        val zx = (lon - originLon) * METERS_PER_DEGREE_LAT * cosOriginLat
        val zy = (lat - originLat) * METERS_PER_DEGREE_LAT

        val nuX = zx - x
        val nuY = zy - y

        val sigmaPos = (horizontalAccuracyMeters.coerceIn(0.6f, 35f).toDouble()) *
            noiseMultiplier.coerceIn(0.45f, 3.5f).toDouble()
        val rVar = sigmaPos * sigmaPos

        // Innovation covariance S = P_pos + R
        val s00 = p[0] + rVar
        val s01 = p[1]
        val s11 = p[5] + rVar
        val det = s00 * s11 - s01 * s01
        if (det <= 1e-9 || !det.isFinite()) return currentLatLon()

        val invS00 = s11 / det
        val invS01 = -s01 / det
        val invS11 = s00 / det

        // Mahalanobis distance squared d^2 = nu^T * S^-1 * nu
        val d2 = nuX * (invS00 * nuX + invS01 * nuY) + nuY * (invS01 * nuX + invS11 * nuY)
        if (rejectOutliers && d2 > OUTLIER_CHI2_THRESHOLD_2DOF) {
            // Only reject genuine multipath jumps (ignore tiny sub-2m noise at very tight variance)
            val distSq = nuX * nuX + nuY * nuY
            if (distSq > MIN_OUTLIER_DISTANCE_METERS * MIN_OUTLIER_DISTANCE_METERS) {
                rejectedOutliersCount++
                return null
            }
        }

        // Kalman gain K = P * H^T * S^-1 (4x2)
        val k00 = p[0] * invS00 + p[1] * invS01
        val k01 = p[0] * invS01 + p[1] * invS11
        val k10 = p[1] * invS00 + p[5] * invS01
        val k11 = p[1] * invS01 + p[5] * invS11
        val k20 = p[2] * invS00 + p[6] * invS01
        val k21 = p[2] * invS01 + p[6] * invS11
        val k30 = p[3] * invS00 + p[7] * invS01
        val k31 = p[3] * invS01 + p[7] * invS11

        // State update
        x += k00 * nuX + k01 * nuY
        y += k10 * nuX + k11 * nuY
        vx += k20 * nuX + k21 * nuY
        vy += k30 * nuX + k31 * nuY

        // Clamp unrealistic velocity estimates
        val speed = sqrt(vx * vx + vy * vy)
        if (speed > MAX_FILTER_SPEED_MPS) {
            val scale = MAX_FILTER_SPEED_MPS / speed
            vx *= scale
            vy *= scale
        }

        // Covariance update P = (I - K*H) * P
        val p00 = p[0]; val p01 = p[1]; val p02 = p[2]; val p03 = p[3]
        val p11 = p[5]; val p12 = p[6]; val p13 = p[7]
        val p22 = p[10]; val p23 = p[11]
        val p33 = p[15]

        val np00 = max(1e-4, p00 - (k00 * p00 + k01 * p01))
        val np01 = p01 - (k00 * p01 + k01 * p11)
        val np02 = p02 - (k00 * p02 + k01 * p12)
        val np03 = p03 - (k00 * p03 + k01 * p13)
        val np11 = max(1e-4, p11 - (k10 * p01 + k11 * p11))
        val np12 = p12 - (k10 * p02 + k11 * p12)
        val np13 = p13 - (k10 * p03 + k11 * p13)
        val np22 = max(1e-4, p22 - (k20 * p02 + k21 * p12))
        val np23 = p23 - (k20 * p03 + k21 * p13)
        val np33 = max(1e-4, p33 - (k30 * p03 + k31 * p13))

        setSymmetric(np00, np01, np02, np03, np11, np12, np13, np22, np23, np33)
        return currentLatLon()
    }

    /**
     * Fuses carrier Doppler velocity (`speedMps`, `bearingDeg`) directly into `[vx, vy]`
     * to eliminate cornering/sprint lag without position-differencing noise.
     */
    fun updateVelocityDoppler(
        speedMps: Float,
        bearingDeg: Float,
        speedAccuracyMps: Float? = null,
        bearingAccuracyDeg: Float? = null
    ) {
        if (!isInitialized || !speedMps.isFinite() || !bearingDeg.isFinite()) return
        if (speedMps < 0f || speedMps > MAX_FILTER_SPEED_MPS) return
        if (bearingAccuracyDeg != null && bearingAccuracyDeg > 45f) return

        val rad = Math.toRadians(bearingDeg.toDouble())
        val zvx = speedMps * sin(rad)
        val zvy = speedMps * cos(rad)

        // Adaptive maneuver detector: if the runner accelerates sharply out of a ZUPT lock,
        // release tight stationary velocity covariance so Doppler velocity responds immediately.
        val dvx = zvx - vx
        val dvy = zvy - vy
        val dvSq = dvx * dvx + dvy * dvy
        if (speedMps >= 1.0f && dvSq > 2.25 && (p[10] < 1.0 || p[15] < 1.0)) {
            p[10] = max(p[10], 4.0)
            p[15] = max(p[15], 4.0)
        }

        val baseSigma = (speedAccuracyMps?.takeIf { it.isFinite() && it > 0f } ?: 0.45f)
            .coerceIn(0.08f, 3.0f).toDouble()
        // Add small bearing uncertainty penalty proportional to speed
        val bearingRad = Math.toRadians((bearingAccuracyDeg ?: 12f).coerceIn(2f, 45f).toDouble())
        val crossTrackSigma = speedMps * sin(bearingRad) * 0.5
        val rVel = (baseSigma * baseSigma) + (crossTrackSigma * crossTrackSigma)

        applyVelocityMeasurement(zvx, zvy, rVel)
    }

    /**
     * Real ZUPT (Zero-Velocity Update): pins Kalman velocity to (0, 0) when IMU confirms stillness.
     */
    fun applyStationaryZeroVelocityUpdate() {
        if (!isInitialized) return
        applyVelocityMeasurement(0.0, 0.0, ZUPT_VELOCITY_VARIANCE)
    }

    fun currentLatLon(): Pair<Double, Double> {
        val lat = originLat + (y / METERS_PER_DEGREE_LAT)
        val lon = originLon + (x / (METERS_PER_DEGREE_LAT * cosOriginLat))
        return lat to lon
    }

    fun currentUncertaintyMeters(): Float {
        if (!isInitialized) return 999f
        val avgVar = ((p[0] + p[5]) * 0.5).coerceAtLeast(0.01)
        return sqrt(avgVar).toFloat()
    }

    private fun applyVelocityMeasurement(zvx: Double, zvy: Double, rVel: Double) {
        val nuVx = zvx - vx
        val nuVy = zvy - vy

        val s00 = p[10] + rVel
        val s01 = p[11]
        val s11 = p[15] + rVel
        val det = s00 * s11 - s01 * s01
        if (det <= 1e-9 || !det.isFinite()) return

        val invS00 = s11 / det
        val invS01 = -s01 / det
        val invS11 = s00 / det

        val k00 = p[2] * invS00 + p[3] * invS01
        val k01 = p[2] * invS01 + p[3] * invS11
        val k10 = p[6] * invS00 + p[7] * invS01
        val k11 = p[6] * invS01 + p[7] * invS11
        val k20 = p[10] * invS00 + p[11] * invS01
        val k21 = p[10] * invS01 + p[11] * invS11
        val k30 = p[11] * invS00 + p[15] * invS01
        val k31 = p[11] * invS01 + p[15] * invS11

        x += k00 * nuVx + k01 * nuVy
        y += k10 * nuVx + k11 * nuVy
        vx += k20 * nuVx + k21 * nuVy
        vy += k30 * nuVx + k31 * nuVy

        val p00 = p[0]; val p01 = p[1]; val p02 = p[2]; val p03 = p[3]
        val p11 = p[5]; val p12 = p[6]; val p13 = p[7]
        val p22 = p[10]; val p23 = p[11]
        val p33 = p[15]

        val np00 = max(1e-4, p00 - (k00 * p02 + k01 * p03))
        val np01 = p01 - (k00 * p12 + k01 * p13)
        val np02 = p02 - (k00 * p22 + k01 * p23)
        val np03 = p03 - (k00 * p23 + k01 * p33)
        val np11 = max(1e-4, p11 - (k10 * p12 + k11 * p13))
        val np12 = p12 - (k10 * p22 + k11 * p23)
        val np13 = p13 - (k10 * p23 + k11 * p33)
        val np22 = max(1e-4, p22 - (k20 * p22 + k21 * p23))
        val np23 = p23 - (k20 * p23 + k21 * p33)
        val np33 = max(1e-4, p33 - (k30 * p23 + k31 * p33))

        setSymmetric(np00, np01, np02, np03, np11, np12, np13, np22, np23, np33)
    }

    private fun setSymmetric(
        p00: Double, p01: Double, p02: Double, p03: Double,
        p11: Double, p12: Double, p13: Double,
        p22: Double, p23: Double,
        p33: Double
    ) {
        p[0] = p00; p[1] = p01; p[2] = p02; p[3] = p03
        p[4] = p01; p[5] = p11; p[6] = p12; p[7] = p13
        p[8] = p02; p[9] = p12; p[10] = p22; p[11] = p23
        p[12] = p03; p[13] = p13; p[14] = p23; p[15] = p33
    }

    companion object {
        private const val METERS_PER_DEGREE_LAT = 111_320.0
        private const val RUNNING_ACCEL_SIGMA = 2.6
        private const val STATIONARY_ACCEL_SIGMA = 0.25
        private const val MAX_FILTER_SPEED_MPS = 13.5
        private const val ZUPT_VELOCITY_VARIANCE = 0.0025 // (0.05 m/s)^2
        // 2-DoF chi-square gate (~3.55 sigma -> rejects multipath reflections cleanly)
        private const val OUTLIER_CHI2_THRESHOLD_2DOF = 12.6
        private const val MIN_OUTLIER_DISTANCE_METERS = 3.5
    }
}
