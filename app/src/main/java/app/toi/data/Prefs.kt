package app.toi.data

import android.content.Context
import app.toi.model.AppSettings
import app.toi.sensor.MountPlane

class Prefs(context: Context) {

    private val sp = context.applicationContext
        .getSharedPreferences("toi_settings", Context.MODE_PRIVATE)

    fun load(): AppSettings = AppSettings(
        plane = MountPlane.fromName(sp.getString(KEY_PLANE, null)),
        invertSign = sp.getBoolean(KEY_INVERT, false),
        smoothing = sp.getFloat(KEY_SMOOTHING, 0.75f),
        autoZero = sp.getBoolean(KEY_AUTO_ZERO, true),
        keepScreenOn = sp.getBoolean(KEY_KEEP_AWAKE, true)
    )

    fun save(settings: AppSettings) {
        sp.edit()
            .putString(KEY_PLANE, settings.plane.name)
            .putBoolean(KEY_INVERT, settings.invertSign)
            .putFloat(KEY_SMOOTHING, settings.smoothing)
            .putBoolean(KEY_AUTO_ZERO, settings.autoZero)
            .putBoolean(KEY_KEEP_AWAKE, settings.keepScreenOn)
            .apply()
    }

    private companion object {
        const val KEY_PLANE = "plane"
        const val KEY_INVERT = "invert"
        const val KEY_SMOOTHING = "smoothing"
        const val KEY_AUTO_ZERO = "auto_zero"
        const val KEY_KEEP_AWAKE = "keep_awake"
    }
}
