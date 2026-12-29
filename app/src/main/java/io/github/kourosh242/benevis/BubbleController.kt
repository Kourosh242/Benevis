package io.github.kourosh242.benevis

import android.graphics.PixelFormat
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.ImageButton
import android.widget.TextView
import kotlin.math.abs

/**
 * Floating bubble. Uses TYPE_ACCESSIBILITY_OVERLAY, which needs no
 * SYSTEM_ALERT_WINDOW permission. Non-focusable, so the keyboard keeps focus.
 *
 * Stage 1 scope: idle/error display, drag + remembered position, keyboard-driven
 * visibility, and a test mode that inserts a pre-armed sentence on tick.
 * Recording and recognition are wired in a later stage.
 */
class BubbleController(private val service: BenevisAccessibilityService) {

    enum class State { IDLE, RECORDING, PROCESSING, ERROR }

    private val wm = service.getSystemService(WindowManager::class.java)
    private val handler = Handler(Looper.getMainLooper())
    private val settings = Settings(service)

    private val root: View = LayoutInflater.from(service).inflate(R.layout.view_bubble, null)
    private val micButton: ImageButton = root.findViewById(R.id.micButton)
    private val tickButton: ImageButton = root.findViewById(R.id.tickButton)
    private val cancelButton: ImageButton = root.findViewById(R.id.cancelButton)
    private val errorText: TextView = root.findViewById(R.id.errorText)

    private val params = WindowManager.LayoutParams(
        WindowManager.LayoutParams.WRAP_CONTENT,
        WindowManager.LayoutParams.WRAP_CONTENT,
        WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
        PixelFormat.TRANSLUCENT,
    ).apply {
        gravity = Gravity.TOP or Gravity.START
        x = if (settings.bubbleX == Int.MIN_VALUE) 0 else settings.bubbleX
        y = if (settings.bubbleY == Int.MIN_VALUE) 400 else settings.bubbleY
    }

    private var shown = false
    private var keyboardVisible = false
    private var passwordField = false
    private var testMode = false
    private var pendingTestSentence: String? = null
    private var state = State.IDLE
    private val hideTestRunnable = Runnable { leaveTestMode() }

    init {
        setupDrag()
        tickButton.setOnClickListener { onTick() }
        cancelButton.setOnClickListener { onCancel() }
        micButton.setOnClickListener {
            // Recording pipeline arrives in stage 3; say so honestly.
            setState(State.ERROR, service.getString(R.string.bubble_error_model))
            EventLog.add("bubble: mic tapped (recording not implemented yet)")
        }
        setState(State.IDLE)
    }

    fun onWindowsChanged(keyboard: Boolean, password: Boolean) {
        keyboardVisible = keyboard
        passwordField = password
        refreshVisibility()
    }

    fun onInterrupted() {
        EventLog.add("service: interrupted")
    }

    fun showTestMode() {
        testMode = true
        handler.removeCallbacks(hideTestRunnable)
        handler.postDelayed(hideTestRunnable, TEST_MODE_MS)
        setState(State.IDLE)
        refreshVisibility()
        EventLog.add("bubble: test mode on")
    }

    fun armTestSentence(sentence: String) {
        pendingTestSentence = sentence
        showTestMode()
        setState(State.IDLE, "")
        EventLog.add("test insert: armed; press tick in a text field")
    }

    fun destroy() {
        handler.removeCallbacksAndMessages(null)
        removeView()
    }

    private fun leaveTestMode() {
        testMode = false
        pendingTestSentence = null
        refreshVisibility()
        EventLog.add("bubble: test mode off")
    }

    private fun onTick() {
        val sentence = pendingTestSentence
        if (sentence == null) {
            // Real tick (flush + insert) is wired in stage 3.
            EventLog.add("bubble: tick with nothing armed")
            return
        }
        val target = service.focusedInput()
        if (TextInserter.isPassword(target)) {
            setState(State.ERROR, service.getString(R.string.insert_failed))
            return
        }
        when (TextInserter.insert(service, target, sentence)) {
            TextInserter.Result.INSERTED -> {
                setState(State.IDLE, service.getString(R.string.bubble_inserted))
            }
            TextInserter.Result.COPIED_TO_CLIPBOARD -> {
                setState(State.ERROR, service.getString(R.string.bubble_copied))
            }
            TextInserter.Result.FAILED -> {
                setState(State.ERROR, service.getString(R.string.insert_failed))
            }
        }
        leaveTestMode()
    }

    private fun onCancel() {
        EventLog.add("bubble: cancel")
        leaveTestMode()
        setState(State.IDLE, service.getString(R.string.bubble_cancelled))
    }

    private fun setState(newState: State, message: String? = null) {
        state = newState
        val recording = newState == State.RECORDING
        micButton.visibility = if (recording) View.GONE else View.VISIBLE
        tickButton.visibility = if (recording || testMode) View.VISIBLE else View.GONE
        cancelButton.visibility = if (recording || testMode) View.VISIBLE else View.GONE
        if (message.isNullOrEmpty()) {
            errorText.visibility = View.GONE
        } else {
            errorText.text = message
            errorText.visibility = View.VISIBLE
        }
        root.contentDescription = service.getString(R.string.bubble_content_desc)
    }

    private fun refreshVisibility() {
        val want = (keyboardVisible || testMode) && !passwordField
        if (want && !shown) addView()
        if (!want && shown) removeView()
    }

    private fun addView() {
        wm.addView(root, params)
        shown = true
        EventLog.add("bubble: shown")
    }

    private fun removeView() {
        if (!shown) return
        try {
            wm.removeView(root)
        } catch (e: IllegalArgumentException) {
            // already removed
        }
        shown = false
        EventLog.add("bubble: hidden")
    }

    private fun setupDrag() {
        var downX = 0f
        var downY = 0f
        var startX = 0
        var startY = 0
        var dragging = false
        micButton.setOnTouchListener { _, ev ->
            when (ev.action) {
                MotionEvent.ACTION_DOWN -> {
                    downX = ev.rawX
                    downY = ev.rawY
                    startX = params.x
                    startY = params.y
                    dragging = false
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = ev.rawX - downX
                    val dy = ev.rawY - downY
                    if (dragging || abs(dx) > TOUCH_SLOP || abs(dy) > TOUCH_SLOP) {
                        dragging = true
                        params.x = startX + dx.toInt()
                        params.y = startY + dy.toInt()
                        if (shown) wm.updateViewLayout(root, params)
                    }
                }
                MotionEvent.ACTION_UP -> {
                    if (dragging) {
                        settings.bubbleX = params.x
                        settings.bubbleY = params.y
                    } else {
                        micButton.performClick()
                    }
                }
            }
            true
        }
    }

    companion object {
        private const val TEST_MODE_MS = 60_000L
        private const val TOUCH_SLOP = 12f
    }
}
