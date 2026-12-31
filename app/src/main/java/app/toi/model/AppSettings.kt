package app.toi.model

import app.toi.sensor.MountPlane

/** User preferences. Small enough to live in SharedPreferences. */
data class AppSettings(
    val plane: MountPlane = MountPlane.SCREEN_TO_RIDER,
    /** Flip the sign if the phone is mounted screen-out (facing forward). */
    val invertSign: Boolean = false,
    /** 0 = raw and twitchy, 0.95 = very smooth. */
    val smoothing: Float = 0.75f,
    /** Re-zero automatically whenever the sensor starts. */
    val autoZero: Boolean = true,
    /** Keeps the display awake while the app is open. */
    val keepScreenOn: Boolean = true
)
