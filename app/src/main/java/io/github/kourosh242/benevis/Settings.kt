package io.github.kourosh242.benevis

import android.content.Context
import android.content.SharedPreferences

/** Thin wrapper over SharedPreferences for Benevis settings. */
class Settings(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /** Recording path: 0 = Path A (service), 1 = Path B (foreground service). */
    var recordingPath: Int
        get() = prefs.getInt(KEY_RECORDING_PATH, 0)
        set(value) = prefs.edit().putInt(KEY_RECORDING_PATH, value).apply()

    /** Number of ONNX Runtime threads (default 2). */
    var threadCount: Int
        get() = prefs.getInt(KEY_THREADS, 2)
        set(value) = prefs.edit().putInt(KEY_THREADS, value).apply()

    /** Seconds of inactivity before the model is released. */
    var idleTimeoutSeconds: Int
        get() = prefs.getInt(KEY_IDLE_TIMEOUT, 60)
        set(value) = prefs.edit().putInt(KEY_IDLE_TIMEOUT, value).apply()

    /** Whether finished dictations are kept in the history. */
    var historyEnabled: Boolean
        get() = prefs.getBoolean(KEY_HISTORY, true)
        set(value) = prefs.edit().putBoolean(KEY_HISTORY, value).apply()

    /** Light, dark or system. See [AppTheme]. */
    var themeMode: String
        get() = prefs.getString(KEY_THEME, AppTheme.SYSTEM) ?: AppTheme.SYSTEM
        set(value) = prefs.edit().putString(KEY_THEME, value).apply()

    /** Bubble position (px), remembered across sessions. */
    var bubbleX: Int
        get() = prefs.getInt(KEY_BUBBLE_X, Int.MIN_VALUE)
        set(value) = prefs.edit().putInt(KEY_BUBBLE_X, value).apply()

    var bubbleY: Int
        get() = prefs.getInt(KEY_BUBBLE_Y, Int.MIN_VALUE)
        set(value) = prefs.edit().putInt(KEY_BUBBLE_Y, value).apply()

    companion object {
        private const val PREFS = "benevis_settings"
        private const val KEY_RECORDING_PATH = "recording_path"
        private const val KEY_THREADS = "threads"
        private const val KEY_IDLE_TIMEOUT = "idle_timeout"
        private const val KEY_HISTORY = "history_enabled"
        private const val KEY_BUBBLE_X = "bubble_x"
        private const val KEY_BUBBLE_Y = "bubble_y"
        private const val KEY_THEME = "theme_mode"
    }
}
