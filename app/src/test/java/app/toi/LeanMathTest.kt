package app.toi

import app.toi.sensor.LeanMath
import app.toi.sensor.MountPlane
import org.junit.Assert.assertEquals
import org.junit.Test

class LeanMathTest {

    private val upright = floatArrayOf(0f, 1f, 0f)

    @Test
    fun uprightMountIsZero() {
        assertEquals(0f, LeanMath.rawAngleDeg(upright, MountPlane.SCREEN_TO_RIDER), 0.01f)
    }

    @Test
    fun leaningRightIsPositiveWhenScreenFacesRider() {
        // Right lean tips the device +X axis downwards, so gravity has gx < 0.
        val g = floatArrayOf(-0.5f, 0.866f, 0f)
        assertEquals(30f, LeanMath.rawAngleDeg(g, MountPlane.SCREEN_TO_RIDER), 0.05f)
    }

    @Test
    fun leaningLeftIsNegativeWhenScreenFacesRider() {
        val g = floatArrayOf(0.5f, 0.866f, 0f)
        assertEquals(-30f, LeanMath.rawAngleDeg(g, MountPlane.SCREEN_TO_RIDER), 0.05f)
    }

    @Test
    fun flatMountUsesScreenUpAxis() {
        assertEquals(0f, LeanMath.rawAngleDeg(floatArrayOf(0f, 0f, 1f), MountPlane.SCREEN_UP), 0.01f)
        val g = floatArrayOf(-0.5f, 0f, 0.866f)
        assertEquals(30f, LeanMath.rawAngleDeg(g, MountPlane.SCREEN_UP), 0.05f)
    }

    @Test
    fun normalizeWrapsAroundTheCircle() {
        assertEquals(-170f, LeanMath.normalize(190f), 0.01f)
        assertEquals(170f, LeanMath.normalize(-190f), 0.01f)
        assertEquals(180f, LeanMath.normalize(180f), 0.01f)
        assertEquals(-10f, LeanMath.normalize(350f), 0.01f)
    }

    @Test
    fun signedDeltaTakesTheShortWay() {
        assertEquals(10f, LeanMath.signedDelta(-175f, 175f), 0.01f)
        assertEquals(-10f, LeanMath.signedDelta(175f, -175f), 0.01f)
    }

    @Test
    fun smoothingCrossesTheWrapPointWithoutSpinning() {
        // 170° -> -170° must pass through 180°, not sweep 340° backwards.
        val result = LeanMath.stepped(170f, -170f, 0.5f)
        assertEquals(180f, result, 0.01f)
    }

    @Test
    fun smoothFactorStaysInRange() {
        assertEquals(1f, LeanMath.smoothFactor(0f), 0.0001f)
        assertEquals(0.0785f, LeanMath.smoothFactor(10f), 0.0001f)
        assertEquals(0.2725f, LeanMath.smoothFactor(0.75f), 0.0001f)
    }
}
