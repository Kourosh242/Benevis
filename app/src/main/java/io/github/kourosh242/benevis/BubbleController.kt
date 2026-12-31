package io.github.kourosh242.benevis

import android.annotation.SuppressLint
import android.graphics.PixelFormat
import android.view.HapticFeedbackConstants
import android.os.SystemClock
import android.content.res.Configuration
import android.os.Handler
import android.os.Looper
import android.view.ContextThemeWrapper
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import kotlin.math.abs

/**
 * Floating bubble. Uses TYPE_ACCESSIBILITY_OVERLAY, which needs no
 * SYSTEM_ALERT_WINDOW permission. Non-focusable, so the keyboard keeps focus.
 *
 * Visible while the keyboard is open, while a dictation is busy (loading,
 * recording, processing: so it stays after the keyboard closes), or in Diagnostics test mode.
 * Hidden on password fields.
 */
class BubbleController(private val service: BenevisAccessibilityService) {

    enum class State { IDLE, RECORDING, PROCESSING, ERROR }

    private val wm = service.getSystemService(WindowManager::class.java)
    private val handler = Handler(Looper.getMainLooper())
    private val settings = Settings(service)

    private val root: View = LayoutInflater.from(ContextThemeWrapper(service, R.style.Theme_Benevis))
        .inflate(R.layout.view_bubble, null)
    private val micButton: ImageButton = root.findViewById(R.id.micButton)
    private val tickButton: ImageButton = root.findViewById(R.id.tickButton)
    private val cancelButton: ImageButton = root.findViewById(R.id.cancelButton)
    private val pill: View = root.findViewById(R.id.pill)
    private val levelInk: InkStrokeView = root.findViewById(R.id.levelInk)
    private val dots: View = root.findViewById(R.id.dots)
    private val timerText: TextView = root.findViewById(R.id.timerText)
    private val errorText: TextView = root.findViewById(R.id.errorText)

    // Absolute LEFT: x is a screen coordinate, also in the Persian (RTL) layout.
    @SuppressLint("RtlHardcoded")
    private val params = WindowManager.LayoutParams(
        WindowManager.LayoutParams.WRAP_CONTENT,
        WindowManager.LayoutParams.WRAP_CONTENT,
        WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
        // No FLAG_LAYOUT_NO_LIMITS: the system keeps the bubble on screen when it widens.
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
        PixelFormat.TRANSLUCENT,
    ).apply {
        gravity = Gravity.TOP or Gravity.LEFT
        x = if (settings.bubbleX == Int.MIN_VALUE) 0 else settings.bubbleX
        y = if (settings.bubbleY == Int.MIN_VALUE) 400 else settings.bubbleY
    }

    private val dictation = DictationController(service, object : DictationController.Listener {
        override fun onState(state: State, message: String?) {
            setState(state, message)
            refreshVisibility()
            // The keyboard may be closed by now; the user still has to see where the text went.
            if (!shown && state == State.ERROR && message != null) {
                Toast.makeText(service, message, Toast.LENGTH_LONG).show()
            }
        }

        override fun onLevel(level: Float) {
            levelInk.push(level)
        }
    })

    private var shown = false
    private var recordingSince = 0L

    /** Night flag the views were inflated with; the service rebuilds the bubble when it changes. */
    val nightMode: Int = service.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
    val busy: Boolean get() = dictation.busy

    private val timerRunnable = object : Runnable {
        override fun run() {
            val seconds = (SystemClock.elapsedRealtime() - recordingSince) / 1000
            timerText.text = service.localDigits("%d:%02d".format(java.util.Locale.US, seconds / 60, seconds % 60))
            handler.postDelayed(this, 500)
        }
    }
    private var currentState = State.IDLE
    private var currentMessage: String? = null
    private var keyboardVisible = false
    private var passwordField = false
    private var testMode = false
    private var pendingTestSentence: String? = null
    private val hideTestRunnable = Runnable { leaveTestMode() }
    private val clearMessageRunnable = Runnable { setState(currentState) }

    init {
        setupDrag()
        tickButton.setOnClickListener { haptic(it); onTick() }
        cancelButton.setOnClickListener { haptic(it); onCancel() }
        setState(State.IDLE)
    }

    fun onWindowsChanged(keyboard: Boolean, password: Boolean) {
        keyboardVisible = keyboard
        passwordField = password
        if (password) dictation.onPasswordFocus()
        refreshVisibility()
    }

    fun onInterrupted() {
        // The system interrupted feedback; an active dictation keeps going.
        EventLog.add("service: interrupted")
    }

    /** Keeps the bubble inside the screen after rotation or a size change. */
    fun onScreenChanged() {
        val metrics = service.resources.displayMetrics
        val maxX = (metrics.widthPixels - root.width).coerceAtLeast(0)
        val maxY = (metrics.heightPixels - root.height).coerceAtLeast(0)
        params.x = params.x.coerceIn(0, maxX)
        params.y = params.y.coerceIn(0, maxY)
        if (shown) wm.updateViewLayout(root, params)
        settings.bubbleX = params.x
        settings.bubbleY = params.y
        EventLog.add("bubble: position saved inside the screen")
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
        setState(State.IDLE, null)
        EventLog.add("test insert: armed; press tick in a text field")
    }

    fun destroy() {
        handler.removeCallbacksAndMessages(null)
        dictation.cancel()
        removeView()
    }

    private fun leaveTestMode() {
        testMode = false
        pendingTestSentence = null
        if (!dictation.busy) setState(currentState, currentMessage)
        refreshVisibility()
        EventLog.add("bubble: test mode off")
    }

    private fun onMicTapped() {
        if (dictation.busy) return
        haptic(micButton)
        val focused = service.focusedInput()
        dictation.start(focused)
        focused.releaseCompat()
    }

    private fun onTick() {
        val sentence = pendingTestSentence
        if (sentence != null && !dictation.busy) {
            insertTestSentence(sentence)
            return
        }
        dictation.tick()
    }

    private fun onCancel() {
        EventLog.add("bubble: cancel")
        leaveTestMode()
        dictation.cancel()
    }

    private fun insertTestSentence(sentence: String) {
        val target = service.focusedInput()
        try {
            if (TextInserter.isPassword(target)) {
                setState(State.ERROR, service.getString(R.string.insert_failed))
                return
            }
            when (TextInserter.insert(service, target, sentence)) {
                TextInserter.Result.INSERTED -> setState(State.IDLE, service.getString(R.string.bubble_inserted))
                TextInserter.Result.COPIED_TO_CLIPBOARD -> setState(State.ERROR, service.getString(R.string.bubble_copied))
                TextInserter.Result.FAILED -> setState(State.ERROR, service.getString(R.string.insert_failed))
            }
        } finally {
            target.releaseCompat()
        }
        leaveTestMode() // keeps the message, hides tick and cancel
    }

    private fun setState(newState: State, message: String? = null) {
        val started = newState == State.RECORDING && currentState != State.RECORDING
        currentState = newState
        currentMessage = message
        val recording = newState == State.RECORDING
        val processing = newState == State.PROCESSING
        fun show(view: View, visible: Boolean) {
            view.visibility = if (visible) View.VISIBLE else View.GONE
        }
        show(micButton, !recording && !processing)
        show(levelInk, recording)
        show(timerText, recording)
        show(dots, processing)
        show(tickButton, recording || (testMode && !processing))
        show(cancelButton, recording || processing || testMode)
        // Idle is a single ink circle; everything else sits on a paper pill.
        if (recording || processing || testMode) {
            pill.setBackgroundResource(R.drawable.bg_pill)
        } else {
            pill.background = null
        }

        if (started) {
            levelInk.clear()
            recordingSince = SystemClock.elapsedRealtime()
            handler.removeCallbacks(timerRunnable)
            timerRunnable.run()
            // The stroke and timer replace the text; screen readers still hear it.
            if (message != null) root.announceForAccessibility(message)
        }
        if (!recording) handler.removeCallbacks(timerRunnable)

        val visibleMessage = if (recording) null else message
        if (visibleMessage.isNullOrEmpty()) {
            errorText.visibility = View.GONE
        } else {
            errorText.text = visibleMessage
            errorText.setTextColor(service.getColor(if (newState == State.ERROR) R.color.danger else R.color.ink))
            errorText.visibility = View.VISIBLE
        }
        errorText.accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
        root.contentDescription = service.getString(R.string.bubble_content_desc)

        handler.removeCallbacks(clearMessageRunnable)
        if (!visibleMessage.isNullOrEmpty() && !processing) {
            handler.postDelayed(clearMessageRunnable, MESSAGE_MS)
        }
    }

    private fun haptic(view: View) {
        view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
    }

    private fun refreshVisibility() {
        val want = (keyboardVisible || testMode || dictation.busy) && !passwordField
        if (want && !shown) {
            addView()
            Recognition.prepareInBackground(service)
        }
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
        val drag = View.OnTouchListener { view, ev ->
            when (ev.action) {
                MotionEvent.ACTION_DOWN -> {
                    downX = ev.rawX
                    downY = ev.rawY
                    val screen = service.resources.displayMetrics
                    startX = params.x.coerceIn(0, (screen.widthPixels - root.width).coerceAtLeast(0))
                    startY = params.y.coerceIn(0, (screen.heightPixels - root.height).coerceAtLeast(0))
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
                        val width = service.resources.displayMetrics.widthPixels
                        params.x = if (params.x + root.width / 2 < width / 2) 0 else width - root.width
                        onScreenChanged()
                    } else if (view === micButton) {
                        view.performClick()
                    }
                }
            }
            true
        }
        for (view in listOf(micButton, pill, errorText)) view.setOnTouchListener(drag)
        micButton.setOnClickListener { onMicTapped() }
    }

    companion object {
        private const val TEST_MODE_MS = 60_000L
        private const val MESSAGE_MS = 4_000L
        private const val TOUCH_SLOP = 12f
    }
}
