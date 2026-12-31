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
 * window) is open, or while a Diagnostics test is armed.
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
        EventLog.add("service: connected")
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        val current = bubble ?: return
        val night = newConfig.uiMode and Configuration.UI_MODE_NIGHT_MASK
        if (night != current.nightMode && !current.busy) {
            // Colors are resolved at inflation: rebuild for the new light or dark theme.
            current.destroy()
            bubble = BubbleController(this).also {
                val focused = focusedInput()
                it.onWindowsChanged(keyboardOpen(), TextInserter.isPassword(focused))
                focused.releaseCompat()
            }
        } else {
            current.onScreenChanged()
        }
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
        handler.removeCallbacks(refreshRunnable)
        if (event?.eventType == AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED) {
            handler.postDelayed(refreshRunnable, CONTENT_DEBOUNCE_MS)
        } else {
            refreshVisibility()
        }
    }

    /** Hide on password fields; otherwise follow keyboard visibility. */
    private fun refreshVisibility() {
        val controller = bubble ?: return
        val focused = focusedInput()
        val isPassword = TextInserter.isPassword(focused)
        focused.releaseCompat()
        controller.onWindowsChanged(keyboardOpen(), isPassword)
    }

    override fun onInterrupt() {
        bubble?.onInterrupted()
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        bubble?.destroy()
        bubble = null
        Recognition.releaseIfIdle()
        if (instance === this) instance = null
        EventLog.add("service: destroyed")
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

    internal fun bubbleController(): BubbleController? = bubble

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

        /** Shows the bubble in test mode (for the Diagnostics screen). */
        fun requestBubbleTest(context: Context): Boolean {
            val s = instance
            if (s == null) {
                EventLog.add("bubble test: service not running")
                return false
            }
            s.bubbleController()?.showTestMode()
            return true
        }

        /**
         * Arms the fixed test sentence. The bubble's tick button then inserts it
         * into whatever field is focused in the app in front of the user.
         */
        fun armTestInsert(context: Context, sentence: String): Boolean {
            val s = instance
            if (s == null) {
                EventLog.add("test insert: service not running")
                return false
            }
            s.bubbleController()?.armTestSentence(sentence)
            return true
        }
    }
}
