package io.github.kourosh242.benevis

import android.accessibilityservice.AccessibilityService
import android.os.Handler
import android.os.Looper
import android.content.res.Configuration
import android.content.ComponentName
import android.content.Context
import android.provider.Settings
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityWindowInfo

/**
 * Main component. Draws the bubble as TYPE_ACCESSIBILITY_OVERLAY (no
 * SYSTEM_ALERT_WINDOW) and shows it only while the keyboard (input-method
 * window) is open, or while a dictation is busy.
 */
class BenevisAccessibilityService : AccessibilityService() {

    private var bubble: BubbleController? = null
    private val handler = Handler(Looper.getMainLooper())
    private val refreshRunnable = Runnable { refreshVisibility() }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        Recognition.init(this)
        bubble = BubbleController(this)
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        val current = bubble ?: return
        if (!current.busy && current.nightMode != AppTheme.nightFlags(this)) {
            refreshVisibility()
        } else {
            current.onScreenChanged()
        }
    }

    /** Colors are resolved at inflation: rebuild the bubble for a new light or dark theme. */
    private fun rebuildBubbleIfThemeChanged() {
        val current = bubble ?: return
        if (current.busy || current.nightMode == AppTheme.nightFlags(this)) return
        current.destroy()
        bubble = BubbleController(this)
    }

    override fun onLowMemory() {
        super.onLowMemory()
        Recognition.releaseIfIdle()
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        // UI_HIDDEN only means an app screen closed; it is not memory pressure.
        if (level >= TRIM_MEMORY_RUNNING_LOW && level != TRIM_MEMORY_UI_HIDDEN) Recognition.releaseIfIdle()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (bubble == null) return
        // Content changes arrive many times a second while typing. Check once things settle.
        if (event?.eventType == AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED) {
            // Not postponed again: a screen that keeps changing must not starve the check.
            if (!handler.hasCallbacks(refreshRunnable)) {
                handler.postDelayed(refreshRunnable, CONTENT_DEBOUNCE_MS)
            }
        } else {
            handler.removeCallbacks(refreshRunnable)
            refreshVisibility()
        }
    }

    /** Hide on password fields; otherwise follow keyboard visibility. */
    private fun refreshVisibility() {
        rebuildBubbleIfThemeChanged()
        val controller = bubble ?: return
        // Without the in-app consent, no screen content is read and no bubble is shown.
        if (!AccessibilityConsent.isGiven(this)) return
        val focused = focusedInput()
        val isPassword = TextInserter.isPassword(focused)
        focused.releaseCompat()
        controller.onWindowsChanged(keyboardOpen(), isPassword)
    }

    override fun onInterrupt() {
        // The system interrupted feedback. An active dictation keeps going.
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        bubble?.destroy()
        bubble = null
        Recognition.releaseIfIdle()
        if (instance === this) instance = null
        super.onDestroy()
    }

    /** True when an input-method (keyboard) window is on screen. */
    fun keyboardOpen(): Boolean {
        val list = windows ?: return false
        return try {
            list.any { it.type == AccessibilityWindowInfo.TYPE_INPUT_METHOD }
        } finally {
            list.releaseWindowsCompat()
        }
    }

    /**
     * The node with input focus, searched in all windows: after the bubble is touched
     * the "active" window is not necessarily the app being typed into.
     */
    fun focusedInput(): AccessibilityNodeInfo? {
        findFocus(AccessibilityNodeInfo.FOCUS_INPUT)?.let { return it }
        val root = rootInActiveWindow ?: return null
        return try {
            root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT)
        } finally {
            root.releaseCompat()
        }
    }

    companion object {
        private const val CONTENT_DEBOUNCE_MS = 150L

        @Volatile
        var instance: BenevisAccessibilityService? = null
            private set

        /** True if the user has enabled this service in system settings. */
        fun isEnabled(context: Context): Boolean {
            val enabled = Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
            ) ?: return false
            val target = ComponentName(context, BenevisAccessibilityService::class.java)
                .flattenToString()
            return enabled.split(':').any { it.equals(target, ignoreCase = true) }
        }
    }
}
