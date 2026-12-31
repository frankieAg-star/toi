package app.toi.sensor

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlin.math.sqrt

/**
 * Streams the world "up" vector in device coordinates.
 *
 * Primary source is TYPE_ROTATION_VECTOR, a sensor-fusion result that combines
 * the gyroscope, the accelerometer (and the magnetometer when present). The
 * gyro gives fast, smooth response; the accelerometer anchors the result to
 * gravity so it never drifts the way a raw gyro integration does.
 *
 * If rotation vector is unavailable we fall back to a low-pass filtered
 * accelerometer, which is slower but still gives an absolute angle.
 */
class LeanSensor(context: Context) {

    fun interface Callback {
        /** Unit "up" vector in device coordinates. Do not retain the array. */
        fun onGravity(g: FloatArray)
    }

    private val manager =
        context.applicationContext.getSystemService(Context.SENSOR_SERVICE) as SensorManager

    private val rotationSensor: Sensor? = manager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
    private val accelSensor: Sensor? = manager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

    val hasGyroscope: Boolean = manager.getDefaultSensor(Sensor.TYPE_GYROSCOPE) != null
    val isSupported: Boolean = rotationSensor != null || accelSensor != null
    val usesFusion: Boolean = rotationSensor != null

    private var callback: Callback? = null
    private var registered = false

    private val rotationMatrix = FloatArray(9)
    private val out = FloatArray(3)
    private val accelLowPass = FloatArray(3)
    private var accelSeeded = false

    private val listener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent) {
            when (event.sensor.type) {
                Sensor.TYPE_ROTATION_VECTOR -> {
                    SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                    // Third row of R is world-up expressed in device coordinates.
                    out[0] = rotationMatrix[2]
                    out[1] = rotationMatrix[5]
                    out[2] = rotationMatrix[8]
                    callback?.onGravity(out)
                }

                Sensor.TYPE_ACCELEROMETER -> {
                    val v = event.values
                    if (!accelSeeded) {
                        accelLowPass[0] = v[0]
                        accelLowPass[1] = v[1]
                        accelLowPass[2] = v[2]
                        accelSeeded = true
                    } else {
                        for (i in 0..2) {
                            accelLowPass[i] += 0.12f * (v[i] - accelLowPass[i])
                        }
                    }
                    val norm = sqrt(
                        accelLowPass[0] * accelLowPass[0] +
                            accelLowPass[1] * accelLowPass[1] +
                            accelLowPass[2] * accelLowPass[2]
                    )
                    if (norm > 0.1f) {
                        out[0] = accelLowPass[0] / norm
                        out[1] = accelLowPass[1] / norm
                        out[2] = accelLowPass[2] / norm
                        callback?.onGravity(out)
                    }
                }
            }
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
    }

    fun start(cb: Callback): Boolean {
        callback = cb
        val sensor = rotationSensor ?: accelSensor ?: return false
        manager.unregisterListener(listener)
        accelSeeded = false
        registered = manager.registerListener(
            listener,
            sensor,
            SensorManager.SENSOR_DELAY_GAME,
            0
        )
        return registered
    }

    fun stop() {
        manager.unregisterListener(listener)
        callback = null
        registered = false
    }

    val isRunning: Boolean get() = registered
}
