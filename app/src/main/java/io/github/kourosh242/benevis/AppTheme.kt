package io.github.kourosh242.benevis

import android.content.Context
import android.content.res.Configuration
import androidx.appcompat.app.AppCompatDelegate

/** The in-app light, dark or system choice. The palette itself lives in values and values-night. */
object AppTheme {
    const val SYSTEM = "system"
    const val LIGHT = "light"
    const val DARK = "dark"

    /** The night bits the saved choice asks for, for windows AppCompat does not manage. */
    fun nightFlags(context: Context): Int =
        when (Settings(context).themeMode) {
            LIGHT -> Configuration.UI_MODE_NIGHT_NO
            DARK -> Configuration.UI_MODE_NIGHT_YES
            else -> context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        }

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
