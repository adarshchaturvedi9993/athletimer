package com.example.location

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.SystemClock
import kotlin.math.sqrt

/**
 * Zero-permission hardware IMU accelerometer listener for 1-cm micro-displacement fusion
 * and stride cadence detection using Sensor.TYPE_LINEAR_ACCELERATION (with filtered
 * Sensor.TYPE_ACCELEROMETER fallback on devices without a fused gravity sensor).
 */
class MotionSensorClient(
    context: Context,
    private val onMotionSample: (linearMagnitudeMps2: Float, dtSec: Double, timestampMs: Long) -> Unit
) {
    private val sensorManager: SensorManager? =
        context.applicationContext.getSystemService(Context.SENSOR_SERVICE) as? SensorManager

    private val linearSensor: Sensor? =
        sensorManager?.getDefaultSensor(Sensor.TYPE_LINEAR_ACCELERATION)

    private val accelSensor: Sensor? =
        if (linearSensor == null) sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) else null

    private var isStarted = false
    private var lastEventNanos: Long = 0L
    private val gravity = FloatArray(3)
    private var hasGravityEstimate = false

    private val listener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent) {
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

    fun isAvailable(): Boolean = linearSensor != null || accelSensor != null

    fun start(): Boolean {
        if (isStarted) return true
        val manager = sensorManager ?: return false
        val targetSensor = linearSensor ?: accelSensor ?: return false
        lastEventNanos = 0L
        hasGravityEstimate = false
        val registered = try {
            manager.registerListener(listener, targetSensor, SensorManager.SENSOR_DELAY_GAME)
        } catch (_: Throwable) {
            false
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
        } catch (_: Throwable) {
        }
    }
}
