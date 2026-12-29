package io.github.kourosh242.benevis

import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityNodeInfo
import io.github.kourosh242.benevis.speech.DictationResult
import io.github.kourosh242.benevis.speech.DictationSession
import io.github.kourosh242.benevis.speech.EngineHolder
import io.github.kourosh242.benevis.speech.SegmentDetector
import io.github.kourosh242.benevis.speech.SpeechEngine
import android.os.SystemClock

/** Identifies a text field well enough to tell whether focus moved. */
data class FieldId(val windowId: Int, val viewId: String?, val className: String?) {
    companion object {
        fun of(node: AccessibilityNodeInfo?): FieldId? =
            node?.let { FieldId(it.windowId, it.viewIdResourceName, it.className?.toString()) }
    }
}

/**
 * One dictation, from the bubble's mic tap to insertion or cancel.
 *
 * Main thread only, except for the callbacks it hands to audio and decode threads, which
 * post back to the main thread. Phases: IDLE → LOADING → RECORDING → PROCESSING → IDLE.
 */
class DictationController(
    private val service: BenevisAccessibilityService,
    private val listener: Listener,
) {
    interface Listener {
        fun onState(state: BubbleController.State, message: String?)
        fun onLevel(level: Float)
    }

    private enum class Phase { IDLE, LOADING, RECORDING, PROCESSING }

    private val main = Handler(Looper.getMainLooper())
    private val settings = Settings(service)

    private var phase = Phase.IDLE
    private var generation = 0
    private var target: FieldId? = null
    private var holder: EngineHolder? = null
    private var holderHeld = false
    private var segmenter: SegmentDetector? = null
    private var session: DictationSession? = null
    private var recorder: AudioRecorder? = null
    private var usingPathB = false
    private var sink: AudioSink? = null

    val busy: Boolean
        get() = phase != Phase.IDLE

    /** Starts a dictation into [focused]. The model loads first if needed. */
    fun start(focused: AccessibilityNodeInfo?) {
        if (phase != Phase.IDLE) return
        if (TextInserter.isPassword(focused)) {
            listener.onState(BubbleController.State.ERROR, service.getString(R.string.bubble_error_password))
            return
        }
        usingPathB = settings.recordingPath == 1
        if (usingPathB && !MicForegroundService.isRunning) {
            listener.onState(BubbleController.State.ERROR, service.getString(R.string.bubble_error_path_b))
            EventLog.add("dictation: path B not running")
            return
        }
        val h = Recognition.init(service)
        val gen = ++generation
        target = FieldId.of(focused)
        phase = Phase.LOADING
        holder = h
        listener.onState(BubbleController.State.PROCESSING, service.getString(R.string.bubble_loading))
        EventLog.add("dictation: start (path ${if (usingPathB) "B" else "A"})")

        Recognition.background {
            val prepared = try {
                val engine = h.acquire()
                try {
                    Prepared(engine, engine.newSegmenter(), null)
                } catch (t: Throwable) {
                    Prepared(engine, null, t)
                }
            } catch (t: Throwable) {
                Prepared(null, null, t)
            }
            main.post { onPrepared(gen, prepared) }
        }
    }

    private class Prepared(val engine: SpeechEngine?, val segmenter: SegmentDetector?, val error: Throwable?)

    private fun onPrepared(gen: Int, p: Prepared) {
        if (gen != generation || phase != Phase.LOADING) {
            // Cancelled while loading: give back what was acquired.
            p.segmenter?.release()
            if (p.engine != null) holder?.giveBack()
            return
        }
        val engine = p.engine
        val seg = p.segmenter
        if (engine == null || seg == null) {
            EventLog.add("dictation: model not ready (${p.error?.javaClass?.simpleName})")
            if (engine != null) holder?.giveBack()
            abort(R.string.bubble_error_model)
            return
        }
        holderHeld = true
        segmenter = seg
        val sess = DictationSession(
            segmenter = seg,
            decoder = { samples -> decodeTimed(engine, samples) },
            onDone = { result -> main.post { onDone(gen, result) } },
        )
        session = sess

        val started = if (usingPathB) {
            val s = object : AudioSink {
                override fun onSamples(samples: FloatArray) {
                    sess.feed(samples)
                }

                override fun onLevel(level: Float) {
                    main.post { if (gen == generation) listener.onLevel(level) }
                }

                override fun onBlocked() {
                    main.post { if (gen == generation) abort(R.string.bubble_error_mic) }
                }
            }
            sink = s
            MicForegroundService.attachSink(s)
            true
        } else {
            val rec = AudioRecorder()
            rec.onSamples = { samples -> sess.feed(samples) }
            rec.onLevel = { level -> main.post { if (gen == generation) listener.onLevel(level) } }
            rec.onAllZero = { main.post { if (gen == generation) abort(R.string.bubble_error_mic) } }
            try {
                rec.start()
                recorder = rec
                true
            } catch (e: Exception) {
                EventLog.add("dictation: capture failed to start")
                false
            }
        }
        if (!started) {
            abort(R.string.bubble_error_mic)
            return
        }
        phase = Phase.RECORDING
        listener.onState(BubbleController.State.RECORDING, service.getString(R.string.bubble_recording))
        EventLog.add("dictation: recording")
    }

    private fun decodeTimed(engine: SpeechEngine, samples: FloatArray): String {
        val start = SystemClock.elapsedRealtime()
        val text = engine.decode(samples)
        Recognition.recordDecodeMs(SystemClock.elapsedRealtime() - start)
        return text
    }

    /** Mic tapped again, or tick pressed: stop capture and insert once everything is decoded. */
    fun tick() {
        if (phase != Phase.RECORDING) return
        phase = Phase.PROCESSING
        stopCapture()
        listener.onState(BubbleController.State.PROCESSING, service.getString(R.string.bubble_processing))
        EventLog.add("dictation: tick")
        session?.finish()
    }

    /** Cancel from the user, or the field disappeared. Discards everything, including late results. */
    fun cancel() {
        if (phase == Phase.IDLE) return
        EventLog.add("dictation: cancel")
        teardown()
        listener.onState(BubbleController.State.IDLE, service.getString(R.string.bubble_cancelled))
    }

    /** Stops with an error message shown on the bubble. */
    fun abort(messageRes: Int) {
        teardown()
        listener.onState(BubbleController.State.ERROR, service.getString(messageRes))
        EventLog.add("dictation: aborted")
    }

    /** Password field got focus: never record there. */
    fun onPasswordFocus() {
        if (busy) abort(R.string.bubble_error_password)
    }

    private fun onDone(gen: Int, result: DictationResult) {
        if (gen != generation) return
        val sess = session
        releaseResources(sess)
        phase = Phase.IDLE
        when (result) {
            is DictationResult.Failed -> {
                EventLog.add("dictation: decode failed; nothing inserted")
                listener.onState(BubbleController.State.ERROR, service.getString(R.string.bubble_error_recognition))
            }
            is DictationResult.Text -> {
                if (result.value.isEmpty()) {
                    EventLog.add("dictation: no speech recognized")
                    listener.onState(BubbleController.State.ERROR, service.getString(R.string.bubble_error_silent))
                } else {
                    deliver(result.value)
                }
            }
        }
    }

    /** Inserts into the same field if focus has not moved; otherwise copies to the clipboard. */
    private fun deliver(text: String) {
        val now = service.focusedInput()
        val sameField = target != null && FieldId.of(now) == target && !TextInserter.isPassword(now)
        if (sameField) {
            when (TextInserter.insert(service, now, text)) {
                TextInserter.Result.INSERTED ->
                    listener.onState(BubbleController.State.IDLE, service.getString(R.string.bubble_inserted))
                TextInserter.Result.COPIED_TO_CLIPBOARD ->
                    listener.onState(BubbleController.State.ERROR, service.getString(R.string.bubble_copied))
                TextInserter.Result.FAILED ->
                    listener.onState(BubbleController.State.ERROR, service.getString(R.string.insert_failed))
            }
        } else {
            TextInserter.copyToClipboard(service, text)
            EventLog.add("dictation: focus moved; copied to clipboard")
            listener.onState(BubbleController.State.ERROR, service.getString(R.string.insert_focus_moved))
        }
    }

    private fun stopCapture() {
        recorder?.stop()
        recorder = null
        if (usingPathB) {
            MicForegroundService.attachSink(null)
            sink = null
        }
    }

    /** Stops capture and discards the session. Phase is set to IDLE by the caller. */
    private fun teardown() {
        generation++
        stopCapture()
        val sess = session
        session = null
        sess?.cancel()
        phase = Phase.IDLE
        // A decode may still be running; the engine is released only after it stops.
        val seg = segmenter
        segmenter = null
        seg?.release()
        val wasHeld = holderHeld
        holderHeld = false
        val h = holder
        if (sess != null || wasHeld) {
            Recognition.background {
                if (sess != null) sess.awaitStopped(DECODE_STOP_TIMEOUT_MS)
                if (wasHeld) h?.giveBack()
            }
        }
    }

    private fun releaseResources(sess: DictationSession?) {
        sess?.close()
        segmenter?.release()
        segmenter = null
        session = null
        if (holderHeld) {
            holderHeld = false
            holder?.giveBack()
        }
    }

    companion object {
        private const val DECODE_STOP_TIMEOUT_MS = 15_000L
    }
}
