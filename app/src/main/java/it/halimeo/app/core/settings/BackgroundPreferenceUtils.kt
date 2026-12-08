package it.halimeo.app.core.settings

internal fun readBackgroundBrightness(prefs: android.content.SharedPreferences): Float {
    if (prefs.contains("background_brightness_percent")) {
        return prefs.getFloat("background_brightness_percent", 50f).coerceIn(0f, 100f)
    }
    val legacy = prefs.getFloat("background_brightness", 0f)
    return when {
        legacy < 0f -> 0f
        legacy == 0f -> 50f
        legacy == 1f -> 100f
        legacy in 0f..1f -> legacy * 100f
        else -> legacy.coerceIn(0f, 100f)
    }
}
