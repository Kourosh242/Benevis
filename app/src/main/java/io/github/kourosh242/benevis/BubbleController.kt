package io.github.kourosh242.benevis

import android.annotation.SuppressLint
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.ContextThemeWrapper
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowManager
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import kotlin.math.abs

/**
 * Floating bubble. Uses TYPE_ACCESSIBILITY_OVERLAY, which needs no
 * SYSTEM_ALERT_WINDOW permission. Non-focusable, so the keyboard keeps focus.
 *
 * Visible while the keyboard is open, or while a dictation is busy (so it stays
 * after the keyboard closes). Hidden on password fields.
 *
 * The speech model stays loaded while the bubble is shown, so a tap starts
 * recording at once. The idle timer starts when the bubble hides.
 */
class BubbleController(private val service: BenevisAccessibilityService) {

    enum class State { IDLE, RECORDING, PROCESSING, ERROR }

    private val wm = service.getSystemService(WindowManager::class.java)
    private val handler = Handler(Looper.getMainLooper())
    private val settings = Settings(service)

    /** Night flag the views were inflated with; the service rebuilds the bubble when it changes. */
    val nightMode: Int = AppTheme.nightFlags(service)

    private val themed = ContextThemeWrapper(service, R.style.Theme_Benevis).apply {
        applyOverrideConfiguration(
            Configuration().apply {
                fontScale = 0f // keep the system font size
                uiMode = nightMode
            },
        )
    }

    private val root: View = LayoutInflater.from(themed).inflate(R.layout.view_bubble, null)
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

    private var screenWidth = service.resources.displayMetrics.widthPixels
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
    private val clearMessageRunnable = Runnable { setState(currentState) }

    init {
        root.layoutDirection = service.uiLayoutDirection()
        setupDrag()
        tickButton.setOnClickListener { haptic(it); dictation.tick() }
        cancelButton.setOnClickListener { haptic(it); dictation.cancel() }
        setState(State.IDLE)
    }

    fun onWindowsChanged(keyboard: Boolean, password: Boolean) {
        keyboardVisible = keyboard
        passwordField = password
        if (password) dictation.onPasswordFocus()
        refreshVisibility()
    }

    /** Keeps the bubble inside the screen after rotation or a size change. */
    fun onScreenChanged() {
        val metrics = service.resources.displayMetrics
        val maxX = (metrics.widthPixels - root.width).coerceAtLeast(0)
        val maxY = (metrics.heightPixels - root.height).coerceAtLeast(0)
        if (metrics.widthPixels != screenWidth) {
            // Rotated: stay against the same edge instead of floating mid-screen.
            val onRight = params.x + root.width / 2 >= screenWidth / 2
            screenWidth = metrics.widthPixels
            params.x = if (onRight) maxX else 0
        }
        params.x = params.x.coerceIn(0, maxX)
        params.y = params.y.coerceIn(0, maxY)
        if (shown) wm.updateViewLayout(root, params)
        settings.bubbleX = params.x
        settings.bubbleY = params.y
    }

    fun destroy() {
        handler.removeCallbacksAndMessages(null)
        dictation.cancel()
        removeView()
    }

    private fun onMicTapped() {
        if (dictation.busy) return
        haptic(micButton)
        val focused = service.focusedInput()
        dictation.start(focused)
        focused.releaseCompat()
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
        show(tickButton, recording)
        show(cancelButton, recording || processing)
        // Idle is a single ink circle; everything else sits on a paper pill.
        if (recording || processing) {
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
            errorText.setTextColor(themed.getColor(if (newState == State.ERROR) R.color.danger else R.color.ink))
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
        val want = (keyboardVisible || dictation.busy) && !passwordField
        if (want && !shown) addView()
        if (!want && shown) removeView()
    }

    private fun addView() {
        wm.addView(root, params)
        shown = true
        // Load the model now (in the background) and keep it while the bubble is up.
        Recognition.keepLoaded(service, true)
    }

    private fun removeView() {
        if (!shown) return
        try {
            wm.removeView(root)
        } catch (e: IllegalArgumentException) {
            // already removed
        }
        shown = false
        Recognition.keepLoaded(service, false)
    }

    private fun setupDrag() {
        var downX = 0f
        var downY = 0f
        var startX = 0
        var startY = 0
        var dragging = false
        val slop = ViewConfiguration.get(service).scaledTouchSlop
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
                    if (dragging || abs(dx) > slop || abs(dy) > slop) {
                        dragging = true
                        params.x = startX + dx.toInt()
                        params.y = startY + dy.toInt()
                        if (shown) wm.updateViewLayout(root, params)
                    }
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    if (dragging) {
                        val width = service.resources.displayMetrics.widthPixels
                        params.x = if (params.x + root.width / 2 < width / 2) 0 else width - root.width
                        onScreenChanged()
                    } else if (ev.action == MotionEvent.ACTION_UP && view === micButton) {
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
        private const val MESSAGE_MS = 4_000L
    }
}
