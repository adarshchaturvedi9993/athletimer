package com.luckydev.deltarun.data.transfer

import android.util.JsonReader
import android.util.JsonToken
import android.util.JsonWriter
import com.luckydev.deltarun.domain.model.RoutePoint
import com.luckydev.deltarun.domain.model.SprintDistance
import com.luckydev.deltarun.domain.model.StopwatchSession

internal object BackupSessionJsonCodec {

    private const val MAX_NOTES_LENGTH = 10_000
    private const val MAX_ROUTE_POINTS_PER_SESSION = 200_000
    const val MAX_TIMESTAMP_MS = 4_102_444_800_000L // Year 2100
    private const val MAX_DURATION_MS = 7L * 86_400_000L

    private val VALID_DISTANCE_CODES = SprintDistance.entries.mapTo(HashSet()) { it.code }

    fun writeSession(out: JsonWriter, session: StopwatchSession) {
        out.beginObject()
        out.name("distance").value(session.distance.code)
        out.name("elapsedTimeMs").value(session.elapsedTimeMs)
        out.name("sessionDate").value(session.sessionDate)
        out.name("sessionTimestamp").value(session.sessionTimestamp)
        if (session.notes != null) {
            out.name("notes").value(session.notes)
        } else {
            out.name("notes").nullValue()
        }
        out.name("createdAt").value(session.createdAt)
        out.name("distanceMeters").value(session.distanceMeters)
        out.name("distanceCm").value(session.distanceCm)
        out.name("targetMeters").value(session.targetMeters)
        out.name("targetTimeSeconds").value(session.targetTimeSeconds)
        out.name("avgPaceSecPerKm").value(session.avgPaceSecPerKm)
        out.name("topSpeedKmh").value(session.topSpeedKmh.toDouble())
        out.name("elevationGainMeters").value(session.elevationGainMeters)
        out.name("caloriesKcal").value(session.caloriesKcal)
        out.name("cadenceSpm").value(session.cadenceSpm)
        out.name("stepsCount").value(session.stepsCount)
        out.name("routePoints").beginArray()
        for (pt in session.routePoints) {
            out.beginObject()
            out.name("lat").value(pt.latitude)
            out.name("lon").value(pt.longitude)
            out.name("ele").value(pt.altitudeMeters)
            out.name("cumMeters").value(pt.cumulativeMeters)
            out.endObject()
        }
        out.endArray()
        out.endObject()
    }

    fun readSession(jr: JsonReader): StopwatchSession {
        var distanceCode: String? = null
        var elapsedTimeMs: Long? = null
        var sessionDate: String? = null
        var sessionTimestamp: Long? = null
        var notes: String? = null
        var createdAt: Long? = null
        var distanceMeters = 0
        var distanceCm = 0L
        var targetMeters = 0
        var targetTimeSeconds = 0
        var avgPaceSecPerKm = 0
        var topSpeedKmh = 0f
        var elevationGainMeters = 0
        var caloriesKcal = 0
        var cadenceSpm = 0
        var stepsCount = 0
        var routePoints: List<RoutePoint> = emptyList()

        jr.beginObject()
        while (jr.hasNext()) {
            when (jr.nextName()) {
                "distance" -> {
                    val code = jr.nextString()
                    if (code !in VALID_DISTANCE_CODES) {
                        throw BackupValidationException(
                            BackupValidationError.InvalidFormat("Unknown session distance code: $code")
                        )
                    }
                    distanceCode = code
                }
                "elapsedTimeMs" -> {
                    val ms = jr.nextLong()
                    if (ms !in 1L..MAX_DURATION_MS) {
                        throw BackupValidationException(
                            BackupValidationError.InvalidFormat("Session elapsedTimeMs out of range: $ms")
                        )
                    }
                    elapsedTimeMs = ms
                }
                "sessionDate" -> {
                    val date = jr.nextString().trim()
                    if (date.isEmpty() || date.length > 32) {
                        throw BackupValidationException(
                            BackupValidationError.InvalidFormat("Invalid sessionDate: $date")
                        )
                    }
                    sessionDate = date
                }
                "sessionTimestamp" -> {
                    val ts = jr.nextLong()
                    if (ts !in 1L..MAX_TIMESTAMP_MS) {
                        throw BackupValidationException(
                            BackupValidationError.InvalidFormat("Session timestamp out of range: $ts")
                        )
                    }
                    sessionTimestamp = ts
                }
                "notes" -> {
                    if (jr.peek() == JsonToken.NULL) {
                        jr.nextNull()
                        notes = null
                    } else {
                        val n = jr.nextString()
                        if (n.length > MAX_NOTES_LENGTH) {
                            throw BackupValidationException(
                                BackupValidationError.InvalidFormat("Session notes exceed allowed length.")
                            )
                        }
                        notes = n.takeIf { it.isNotBlank() }
                    }
                }
                "createdAt" -> {
                    val ts = jr.nextLong()
                    if (ts < 0L || ts > MAX_TIMESTAMP_MS) {
                        throw BackupValidationException(
                            BackupValidationError.InvalidFormat("Session createdAt out of range: $ts")
                        )
                    }
                    createdAt = ts
                }
                "distanceMeters" -> {
                    val m = jr.nextInt()
                    if (m !in 0..500_000) {
                        throw BackupValidationException(
                            BackupValidationError.InvalidFormat("distanceMeters out of range: $m")
                        )
                    }
                    distanceMeters = m
                }
                "distanceCm" -> {
                    val cm = jr.nextLong()
                    if (cm !in 0L..50_000_000L) {
                        throw BackupValidationException(
                            BackupValidationError.InvalidFormat("distanceCm out of range: $cm")
                        )
                    }
                    distanceCm = cm
                }
                "targetMeters" -> {
                    val t = jr.nextInt()
                    if (t !in 0..500_000) {
                        throw BackupValidationException(
                            BackupValidationError.InvalidFormat("targetMeters out of range: $t")
                        )
                    }
                    targetMeters = t
                }
                "targetTimeSeconds" -> {
                    val t = jr.nextInt()
                    if (t !in 0..86_400) {
                        throw BackupValidationException(
                            BackupValidationError.InvalidFormat("targetTimeSeconds out of range: $t")
                        )
                    }
                    targetTimeSeconds = t
                }
                "avgPaceSecPerKm" -> {
                    val p = jr.nextInt()
                    if (p !in 0..36_000) {
                        throw BackupValidationException(
                            BackupValidationError.InvalidFormat("avgPaceSecPerKm out of range: $p")
                        )
                    }
                    avgPaceSecPerKm = p
                }
                "topSpeedKmh" -> {
                    val d = jr.nextDouble()
                    if (!d.isFinite() || d < 0.0 || d > 150.0) {
                        throw BackupValidationException(
                            BackupValidationError.InvalidFormat("topSpeedKmh out of range: $d")
                        )
                    }
                    topSpeedKmh = d.toFloat()
                }
                "elevationGainMeters" -> {
                    val e = jr.nextInt()
                    if (e !in 0..50_000) {
                        throw BackupValidationException(
                            BackupValidationError.InvalidFormat("elevationGainMeters out of range: $e")
                        )
                    }
                    elevationGainMeters = e
                }
                "caloriesKcal" -> {
                    val c = jr.nextInt()
                    if (c !in 0..50_000) {
                        throw BackupValidationException(
                            BackupValidationError.InvalidFormat("caloriesKcal out of range: $c")
                        )
                    }
                    caloriesKcal = c
                }
                "cadenceSpm" -> {
                    val cad = jr.nextInt()
                    if (cad !in 0..400) {
                        throw BackupValidationException(
                            BackupValidationError.InvalidFormat("cadenceSpm out of range: $cad")
                        )
                    }
                    cadenceSpm = cad
                }
                "stepsCount" -> {
                    val steps = jr.nextInt()
                    if (steps !in 0..1_000_000) {
                        throw BackupValidationException(
                            BackupValidationError.InvalidFormat("stepsCount out of range: $steps")
                        )
                    }
                    stepsCount = steps
                }
                "routePoints" -> routePoints = readRoutePoints(jr)
                else -> jr.skipValue()
            }
        }
        jr.endObject()

        val resolvedDist = distanceCode
            ?: throw BackupValidationException(
                BackupValidationError.InvalidFormat("Session missing required field: distance")
            )
        val resolvedElapsed = elapsedTimeMs
            ?: throw BackupValidationException(
                BackupValidationError.InvalidFormat("Session missing required field: elapsedTimeMs")
            )
        val resolvedTimestamp = sessionTimestamp
            ?: throw BackupValidationException(
                BackupValidationError.InvalidFormat("Session missing required field: sessionTimestamp")
            )
        val resolvedDate = sessionDate
            ?: throw BackupValidationException(
                BackupValidationError.InvalidFormat("Session missing required field: sessionDate")
            )

        return StopwatchSession(
            id = 0L,
            distance = SprintDistance.fromCode(resolvedDist),
            elapsedTimeMs = resolvedElapsed,
            sessionDate = resolvedDate,
            sessionTimestamp = resolvedTimestamp,
            notes = notes,
            createdAt = createdAt ?: resolvedTimestamp,
            distanceMeters = distanceMeters,
            distanceCm = distanceCm,
            targetMeters = targetMeters,
            targetTimeSeconds = targetTimeSeconds,
            avgPaceSecPerKm = avgPaceSecPerKm,
            topSpeedKmh = topSpeedKmh,
            elevationGainMeters = elevationGainMeters,
            caloriesKcal = caloriesKcal,
            cadenceSpm = cadenceSpm,
            stepsCount = stepsCount,
            routePoints = routePoints
        )
    }

    private fun readRoutePoints(jr: JsonReader): List<RoutePoint> {
        val list = ArrayList<RoutePoint>()
        jr.beginArray()
        while (jr.hasNext()) {
            if (list.size >= MAX_ROUTE_POINTS_PER_SESSION) {
                throw BackupValidationException(
                    BackupValidationError.InvalidFormat("Too many routePoints in a single session.")
                )
            }
            var lat: Double? = null
            var lon: Double? = null
            var ele = 0.0
            var cumMeters = 0.0

            jr.beginObject()
            while (jr.hasNext()) {
                when (jr.nextName()) {
                    "lat" -> {
                        val v = jr.nextDouble()
                        if (!v.isFinite() || v !in -90.0..90.0) {
                            throw BackupValidationException(
                                BackupValidationError.InvalidFormat("RoutePoint latitude out of range: $v")
                            )
                        }
                        lat = v
                    }
                    "lon" -> {
                        val v = jr.nextDouble()
                        if (!v.isFinite() || v !in -180.0..180.0) {
                            throw BackupValidationException(
                                BackupValidationError.InvalidFormat("RoutePoint longitude out of range: $v")
                            )
                        }
                        lon = v
                    }
                    "ele" -> {
                        val v = jr.nextDouble()
                        if (!v.isFinite() || v !in -500.0..10_000.0) {
                            throw BackupValidationException(
                                BackupValidationError.InvalidFormat("RoutePoint elevation out of range: $v")
                            )
                        }
                        ele = v
                    }
                    "cumMeters" -> {
                        val v = jr.nextDouble()
                        if (!v.isFinite() || v !in 0.0..500_000.0) {
                            throw BackupValidationException(
                                BackupValidationError.InvalidFormat("RoutePoint cumMeters out of range: $v")
                            )
                        }
                        cumMeters = v
                    }
                    else -> jr.skipValue()
                }
            }
            jr.endObject()

            val resolvedLat = lat
                ?: throw BackupValidationException(
                    BackupValidationError.InvalidFormat("RoutePoint missing lat")
                )
            val resolvedLon = lon
                ?: throw BackupValidationException(
                    BackupValidationError.InvalidFormat("RoutePoint missing lon")
                )
            list.add(
                RoutePoint(
                    latitude = resolvedLat,
                    longitude = resolvedLon,
                    altitudeMeters = ele,
                    cumulativeMeters = cumMeters
                )
            )
        }
        jr.endArray()
        return list
    }
}
