package com.luckydev.deltarun.location

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.SystemClock
import androidx.core.content.ContextCompat
import com.luckydev.deltarun.util.DeltaRunLog
import kotlin.math.abs
import kotlin.math.sqrt

/**
 * Hardware IMU accelerometer, Android 10+ ACTIVITY_RECOGNITION step detector,
 * and tilt-compensated rotation-vector compass for smooth synced movement & heading.
 */
class MotionSensorClient(
    context: Context,
    private val onMotionSample: (linearMagnitudeMps2: Float, dtSec: Double, timestampMs: Long) -> Unit,
    private val onHardwareStep: (() -> Unit)? = null,
    private val onCompassHeading: ((azimuthDeg: Float) -> Unit)? = null
) {
    private val appContext = context.applicationContext
    private val sensorManager: SensorManager? =
        appContext.getSystemService(Context.SENSOR_SERVICE) as? SensorManager

    private val linearSensor: Sensor? =
        sensorManager?.getDefaultSensor(Sensor.TYPE_LINEAR_ACCELERATION)

    private val accelSensor: Sensor? =
        if (linearSensor == null) sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) else null

    private val stepDetectorSensor: Sensor? =
        sensorManager?.getDefaultSensor(Sensor.TYPE_STEP_DETECTOR)

    private val rotationVectorSensor: Sensor? =
        sensorManager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
            ?: sensorManager?.getDefaultSensor(Sensor.TYPE_GEOMAGNETIC_ROTATION_VECTOR)

    private var isStarted = false
    private var isCompassStarted = false
    private var lastEventNanos: Long = 0L
    private val gravity = FloatArray(3)
    private var hasGravityEstimate = false

    private val rotMatrix = FloatArray(9)
    private val remappedRotMatrix = FloatArray(9)
    private val orientationAngles = FloatArray(3)
    private var useUprightCompassRemap = false
    private var lastCompassEmitMs = 0L
    private var lastEmittedCompassDeg = Float.NaN

    private val listener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent) {
            if (event.sensor.type == Sensor.TYPE_STEP_DETECTOR) {
                onHardwareStep?.invoke()
                return
            }
            if (event.values.size < 3) return

            val nowNanos = if (event.timestamp > 0L) event.timestamp else SystemClock.elapsedRealtimeNanos()
            val dtSec = if (lastEventNanos > 0L && nowNanos > lastEventNanos) {
                ((nowNanos - lastEventNanos) / 1_000_000_000.0).coerceIn(0.005, 0.20)
            } else {
                0.02
            }
            lastEventNanos = nowNanos

            val mag = when (event.sensor.type) {
                Sensor.TYPE_LINEAR_ACCELERATION -> {
                    val x = event.values[0]
                    val y = event.values[1]
                    val z = event.values[2]
                    sqrt(x * x + y * y + z * z)
                }
                Sensor.TYPE_ACCELEROMETER -> {
                    if (!hasGravityEstimate) {
                        gravity[0] = event.values[0]
                        gravity[1] = event.values[1]
                        gravity[2] = event.values[2]
                        hasGravityEstimate = true
                        0f
                    } else {
                        val alpha = 0.82f
                        gravity[0] = alpha * gravity[0] + (1f - alpha) * event.values[0]
                        gravity[1] = alpha * gravity[1] + (1f - alpha) * event.values[1]
                        gravity[2] = alpha * gravity[2] + (1f - alpha) * event.values[2]
                        val lx = event.values[0] - gravity[0]
                        val ly = event.values[1] - gravity[1]
                        val lz = event.values[2] - gravity[2]
                        sqrt(lx * lx + ly * ly + lz * lz)
                    }
                }
                else -> 0f
            }

            onMotionSample(mag, dtSec, System.currentTimeMillis())
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
    }

    private val compassListener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent) {
            val type = event.sensor.type
            if (type != Sensor.TYPE_ROTATION_VECTOR && type != Sensor.TYPE_GEOMAGNETIC_ROTATION_VECTOR) {
                return
            }
            if (event.accuracy == SensorManager.SENSOR_STATUS_UNRELIABLE) return
            if (event.values.size < 3) return

            val matrixOk = runCatching {
                SensorManager.getRotationMatrixFromVector(rotMatrix, event.values)
            }.isSuccess
            if (!matrixOk) return

            // Hysteresis switch between flat-in-palm and upright runner viewing angle without 180-deg flip
            val absZWorld = abs(rotMatrix[8])
            if (!useUprightCompassRemap && absZWorld < 0.45f) {
                useUprightCompassRemap = true
            } else if (useUprightCompassRemap && absZWorld > 0.60f) {
                useUprightCompassRemap = false
            }

            val matrixForOrientation = if (useUprightCompassRemap) {
                SensorManager.remapCoordinateSystem(
                    rotMatrix,
                    SensorManager.AXIS_X,
                    SensorManager.AXIS_MINUS_Z,
                    remappedRotMatrix
                )
                remappedRotMatrix
            } else {
                rotMatrix
            }

            SensorManager.getOrientation(matrixForOrientation, orientationAngles)
            val rawDeg = ((Math.toDegrees(orientationAngles[0].toDouble()) % 360.0) + 360.0) % 360.0
            if (rawDeg.isNaN() || rawDeg.isInfinite()) return
            val azimuthDeg = rawDeg.toFloat()

            val nowMs = SystemClock.elapsedRealtime()
            val angleDelta = if (lastEmittedCompassDeg.isNaN()) {
                360f
            } else {
                var diff = ((azimuthDeg - lastEmittedCompassDeg) % 360f + 540f) % 360f - 180f
                if (diff < -180f) diff += 360f
                abs(diff)
            }
            if ((nowMs - lastCompassEmitMs) >= 80L && angleDelta >= 1.5f) {
                lastCompassEmitMs = nowMs
                lastEmittedCompassDeg = azimuthDeg
                onCompassHeading?.invoke(azimuthDeg)
            }
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
    }

    fun isAvailable(): Boolean = linearSensor != null || accelSensor != null

    fun hasActivityRecognitionPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.ACTIVITY_RECOGNITION
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun startCompass(): Boolean {
        if (isCompassStarted) return true
        val callback = onCompassHeading ?: return false
        val manager = sensorManager ?: return false
        val compassSensor = rotationVectorSensor ?: return false
        @Suppress("UNUSED_VARIABLE")
        val unused = callback
        lastCompassEmitMs = 0L
        lastEmittedCompassDeg = Float.NaN
        useUprightCompassRemap = false
        val registered = try {
            manager.registerListener(compassListener, compassSensor, SensorManager.SENSOR_DELAY_UI)
        } catch (t: Throwable) {
            DeltaRunLog.w("MotionSensorClient", "Failed registering compass listener", t)
            false
        }
        isCompassStarted = registered
        return registered
    }

    fun stopCompass() {
        if (!isCompassStarted) return
        isCompassStarted = false
        lastCompassEmitMs = 0L
        lastEmittedCompassDeg = Float.NaN
        try {
            sensorManager?.unregisterListener(compassListener)
        } catch (t: Throwable) {
            DeltaRunLog.w("MotionSensorClient", "Failed unregistering compass listener", t)
        }
    }

    fun start(): Boolean {
        if (isStarted) return true
        val manager = sensorManager ?: return false
        val targetSensor = linearSensor ?: accelSensor ?: return false
        lastEventNanos = 0L
        hasGravityEstimate = false
        val registered = try {
            manager.registerListener(
                listener,
                targetSensor,
                SensorManager.SENSOR_DELAY_UI,
                IMU_BATCH_LATENCY_US
            )
        } catch (t: Throwable) {
            DeltaRunLog.w("MotionSensorClient", "Failed registering accelerometer sensor listener", t)
            false
        }
        if (registered && stepDetectorSensor != null && hasActivityRecognitionPermission()) {
            try {
                manager.registerListener(
                    listener,
                    stepDetectorSensor,
                    SensorManager.SENSOR_DELAY_NORMAL,
                    STEP_BATCH_LATENCY_US
                )
            } catch (t: Throwable) {
                DeltaRunLog.w("MotionSensorClient", "Failed registering step detector listener", t)
            }
        }
        isStarted = registered
        return registered
    }

    fun stop() {
        if (!isStarted) return
        isStarted = false
        lastEventNanos = 0L
        hasGravityEstimate = false
        try {
            sensorManager?.unregisterListener(listener)
        } catch (t: Throwable) {
            DeltaRunLog.w("MotionSensorClient", "Failed unregistering motion sensor listener", t)
        }
    }

    companion object {
        private const val IMU_BATCH_LATENCY_US = 200_000
        private const val STEP_BATCH_LATENCY_US = 500_000
    }
}

