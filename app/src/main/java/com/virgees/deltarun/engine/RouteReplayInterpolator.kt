package com.virgees.deltarun.engine

import com.virgees.deltarun.domain.model.RoutePoint
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class RouteReplayFrame(
    val progress: Float,
    val currentPoint: RoutePoint,
    val bearingDeg: Float,
    val distanceMeters: Double,
    val totalDistanceMeters: Double,
    val estimatedElapsedMs: Long,
    val visiblePoints: List<RoutePoint>,
    val segmentIndex: Int
)

/**
 * Pure distance-aware interpolator for smooth route replay playback and scrubber seeking.
 */
object RouteReplayInterpolator {

    fun computeCumulativeDistances(points: List<RoutePoint>): DoubleArray {
        val out = DoubleArray(points.size)
        if (points.isEmpty()) return out
        var total = 0.0
        for (i in 1 until points.size) {
            val recorded = points[i].cumulativeMeters
            if (recorded.isFinite() && recorded >= total && recorded > 0.0) {
                total = recorded
            } else {
                total += haversineMeters(
                    points[i - 1].latitude,
                    points[i - 1].longitude,
                    points[i].latitude,
                    points[i].longitude
                )
            }
            out[i] = total
        }
        return out
    }

    fun sampleFrame(
        points: List<RoutePoint>,
        cumulativeDistances: DoubleArray,
        totalDurationMs: Long,
        rawProgress: Float
    ): RouteReplayFrame? {
        if (points.isEmpty() || cumulativeDistances.size != points.size) return null
        val progress = rawProgress.coerceIn(0f, 1f)
        val totalDistance = cumulativeDistances.lastOrNull()?.coerceAtLeast(0.0) ?: 0.0
        val safeDuration = totalDurationMs.coerceAtLeast(0L)

        if (points.size == 1) {
            val only = points.first()
            return RouteReplayFrame(
                progress = progress,
                currentPoint = only,
                bearingDeg = 0f,
                distanceMeters = 0.0,
                totalDistanceMeters = 0.0,
                estimatedElapsedMs = (safeDuration * progress).toLong(),
                visiblePoints = listOf(only),
                segmentIndex = 0
            )
        }

        val targetDist = totalDistance * progress.toDouble()
        var segIdx = 0
        if (totalDistance > 1e-6) {
            while (segIdx < points.lastIndex - 1 && cumulativeDistances[segIdx + 1] < targetDist) {
                segIdx++
            }
        } else {
            val floatIdx = progress * points.lastIndex
            segIdx = floatIdx.toInt().coerceIn(0, points.lastIndex - 1)
        }

        val a = points[segIdx]
        val b = points[segIdx + 1]
        val d0 = cumulativeDistances[segIdx]
        val d1 = cumulativeDistances[segIdx + 1]
        val segSpan = d1 - d0
        val t = if (segSpan > 1e-6) {
            ((targetDist - d0) / segSpan).coerceIn(0.0, 1.0)
        } else if (totalDistance <= 1e-6) {
            ((progress * points.lastIndex) - segIdx).coerceIn(0f, 1f).toDouble()
        } else {
            1.0
        }

        val lat = a.latitude + (b.latitude - a.latitude) * t
        val lon = a.longitude + (b.longitude - a.longitude) * t
        val alt = a.altitudeMeters + (b.altitudeMeters - a.altitudeMeters) * t
        val interpDist = d0 + (d1 - d0) * t
        val interpPoint = RoutePoint(
            latitude = lat,
            longitude = lon,
            altitudeMeters = alt,
            cumulativeMeters = interpDist
        )

        val bearing = computeBearingDeg(a.latitude, a.longitude, b.latitude, b.longitude)
        val visible = ArrayList<RoutePoint>(segIdx + 2)
        for (i in 0..segIdx) {
            visible.add(points[i])
        }
        visible.add(interpPoint)

        val distRatio = if (totalDistance > 1e-6) (interpDist / totalDistance).coerceIn(0.0, 1.0) else progress.toDouble()

        return RouteReplayFrame(
            progress = progress,
            currentPoint = interpPoint,
            bearingDeg = bearing,
            distanceMeters = interpDist,
            totalDistanceMeters = totalDistance,
            estimatedElapsedMs = (safeDuration * distRatio).toLong(),
            visiblePoints = visible,
            segmentIndex = segIdx
        )
    }

    fun computeBearingDeg(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Float {
        val dLon = Math.toRadians(lon2 - lon1)
        val rLat1 = Math.toRadians(lat1)
        val rLat2 = Math.toRadians(lat2)
        val y = sin(dLon) * cos(rLat2)
        val x = cos(rLat1) * sin(rLat2) - sin(rLat1) * cos(rLat2) * cos(dLon)
        val raw = Math.toDegrees(atan2(y, x))
        return ((raw + 360.0) % 360.0).toFloat()
    }

    fun haversineMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6_371_000.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLon / 2) * sin(dLon / 2)
        val c = 2 * atan2(sqrt(a), sqrt((1 - a).coerceAtLeast(0.0)))
        return r * c
    }
}
