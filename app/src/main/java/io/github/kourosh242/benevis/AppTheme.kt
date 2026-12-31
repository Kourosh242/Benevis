package io.github.kourosh242.benevis

import androidx.appcompat.app.AppCompatDelegate

/** The in-app light, dark or system choice. The palette itself lives in values and values-night. */
object AppTheme {
    const val SYSTEM = "system"
    const val LIGHT = "light"
    const val DARK = "dark"

    /** Applies [mode] to every activity. AppCompat recreates resumed activities that change. */
    fun apply(mode: String) {
        AppCompatDelegate.setDefaultNightMode(
            when (mode) {
                LIGHT -> AppCompatDelegate.MODE_NIGHT_NO
                DARK -> AppCompatDelegate.MODE_NIGHT_YES
                else -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
            },
        )
    }
}
