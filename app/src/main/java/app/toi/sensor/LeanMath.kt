package app.toi.sensor

import kotlin.math.atan2

/**
 * Where the phone is mounted. This decides which plane of the device frame the
 * lean angle is measured in.
 */
enum class MountPlane {
    /**
     * Phone is roughly vertical with the screen facing the rider
     * (handlebar, windshield or RAM mount). The screen normal points along the
     * bike's forward axis, so lean is rotation inside the device X/Y plane.
     */
    SCREEN_TO_RIDER,

    /**
     * Phone lies flat, screen up (tank bag, flat dash mount). Lean is rotation
     * around the device Y axis, measured inside the device X/Z plane.
     */
    SCREEN_UP;

    companion object {
        fun fromName(name: String?): MountPlane =
            entries.firstOrNull { it.name == name } ?: SCREEN_TO_RIDER
    }
}

/**
 * All angle maths for Toi. Every function is pure so the behaviour is easy to
 * reason about (and to test).
 *
 * Input is the "up" unit vector of the world expressed in device coordinates,
 * i.e. what SensorManager calls the gravity vector. Flat on a table with the
 * screen up it reads (0, 0, 1).
 */
object LeanMath {

    private const val RAD_TO_DEG = 57.29577951308232

    /**
     * Angle of the world-up vector inside the lean plane, in degrees.
     * Positive means the bike is leaning to the right.
     */
    fun rawAngleDeg(g: FloatArray, plane: MountPlane): Float {
        val gx = g[0].toDouble()
        val gy = g[1].toDouble()
        val gz = g[2].toDouble()
        val rad = when (plane) {
            MountPlane.SCREEN_TO_RIDER -> atan2(-gx, gy)
            MountPlane.SCREEN_UP -> atan2(-gx, gz)
        }
        return (rad * RAD_TO_DEG).toFloat()
    }

    /** Wraps an angle into (-180, 180]. */
    fun normalize(deg: Float): Float {
        var d = deg % 360f
        if (d > 180f) d -= 360f
        if (d <= -180f) d += 360f
        return d
    }

    /** Shortest signed rotation from [reference] to [current], in (-180, 180]. */
    fun signedDelta(current: Float, reference: Float): Float = normalize(current - reference)

    /**
     * Converts the 0..0.95 "smoothing" setting into an exponential filter factor.
     * 0 -> raw sensor, 0.95 -> heavily filtered.
     */
    fun smoothFactor(setting: Float): Float =
        (1f - setting.coerceIn(0f, 0.95f) * 0.97f).coerceAtLeast(0.03f)

    /** Exponential filter that walks along the shortest path around the circle. */
    fun stepped(previous: Float, target: Float, factor: Float): Float =
        normalize(previous + signedDelta(target, previous) * factor)
}
