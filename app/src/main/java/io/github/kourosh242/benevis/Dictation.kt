package io.github.kourosh242.benevis

import android.Manifest
import android.content.pm.PackageManager
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityNodeInfo
import io.github.kourosh242.benevis.speech.AudioRelay
import io.github.kourosh242.benevis.speech.DictationResult
import io.github.kourosh242.benevis.speech.DictationSession
import io.github.kourosh242.benevis.speech.EngineHolder
import io.github.kourosh242.benevis.speech.SegmentDetector
import io.github.kourosh242.benevis.speech.SpeechEngine

/** Identifies a text field well enough to tell whether focus moved. */
data class FieldId(
    val windowId: Int,
    val viewId: String?,
    val className: String?,
    /** Node hash: separates fields that share an id and class (web forms, lists). */
    val nodeHash: Int,
) {
    companion object {
        fun of(node: AccessibilityNodeInfo?): FieldId? =
            node?.let { FieldId(it.windowId, it.viewIdResourceName, it.className?.toString(), it.hashCode()) }
    }
}

/**
 * One dictation, from the bubble's mic tap to insertion or cancel.
 *
 * Main thread only, except for the callbacks it hands to audio and decode threads, which
 * post back to the main thread. Phases: IDLE → LOADING → RECORDING → PROCESSING → IDLE.
 *
 * The microphone opens on the tap itself. The model may still be loading then, so the audio
 * goes into an [AudioRelay] and reaches the recognizer as soon as it is ready.
 */
class DictationController(
    private val service: BenevisAccessibilityService,
    private val listener: Listener,
) {
    interface Listener {
        fun onState(state: BubbleController.State, message: String?)
        fun onLevel(level: Float)
    }

    private val main = Handler(Looper.getMainLooper())
    private val settings = Settings(service)

    private val sm = DictationStateMachine()
    private var target: FieldId? = null
    private var holder: EngineHolder? = null
    private var holderHeld = false
    private var segmenter: SegmentDetector? = null
    private var session: DictationSession? = null
    private var recorder: AudioRecorder? = null
    private var usingPathB = false
    private var micLost = false
    private var relay: AudioRelay? = null
    /** The microphone has stopped after a tick: no more audio can arrive. */
    private var captureStopped = false
    /** All audio held by the relay has reached the session. */
    private var connected = false

    val busy: Boolean
        get() = sm.busy

    /** Starts a dictation into [focused]. Recording begins at once, also while the model loads. */
    fun start(focused: AccessibilityNodeInfo?) {
        if (sm.busy) return
        if (TextInserter.isPassword(focused)) {
            listener.onState(BubbleController.State.ERROR, service.getString(R.string.bubble_error_password))
            return
        }
        if (service.checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            listener.onState(BubbleController.State.ERROR, service.getString(R.string.bubble_error_mic_permission))
            return
        }
        usingPathB = settings.recordingPath == 1
        if (usingPathB && !MicForegroundService.isRunning) {
            listener.onState(BubbleController.State.ERROR, service.getString(R.string.bubble_error_path_b))
            return
        }
        val h = Recognition.init(service)
        val gen = sm.beginLoading() ?: return
        target = FieldId.of(focused)
        holder = h
        micLost = false
        captureStopped = false
        connected = false

        val audio = AudioRelay()
        relay = audio
        if (!startCapture(gen, audio)) {
            abort(R.string.bubble_error_mic)
            return
        }
        sm.recordingStarted(gen)
        listener.onState(BubbleController.State.RECORDING, service.getString(R.string.bubble_recording))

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

    /** Opens the microphone and sends its audio to [audio]. False if it could not be opened. */
    private fun startCapture(gen: Int, audio: AudioRelay): Boolean {
        if (usingPathB) {
            val sink = object : AudioSink {
                override fun onSamples(samples: FloatArray) {
                    audio.feed(samples)
                }

                override fun onLevel(level: Float) {
                    main.post { if (gen == sm.generation) listener.onLevel(level) }
                }

                override fun onBlocked() {
                    main.post { onMicLost(gen) }
                }
            }
            return MicForegroundService.attachSink(sink)
        }
        val rec = AudioRecorder()
        rec.onSamples = { samples -> audio.feed(samples) }
        rec.onLevel = { level -> main.post { if (gen == sm.generation) listener.onLevel(level) } }
        rec.onAllZero = { main.post { onMicLost(gen) } }
        return try {
            rec.start()
            recorder = rec
            true
        } catch (e: Exception) {
            false
        }
    }

    /** True while the dictation with this generation has neither ended nor been cancelled. */
    private fun isCurrent(gen: Int) = gen == sm.generation && sm.busy

    private class Prepared(val engine: SpeechEngine?, val segmenter: SegmentDetector?, val error: Throwable?)

    private fun onPrepared(gen: Int, p: Prepared) {
        if (!isCurrent(gen)) {
            // Cancelled while loading: give back what was acquired.
            p.segmenter?.release()
            if (p.engine != null) holder?.giveBack()
            return
        }
        val engine = p.engine
        val seg = p.segmenter
        if (engine == null || seg == null) {
            if (engine != null) holder?.giveBack()
            abort(R.string.bubble_error_model)
            return
        }
        holderHeld = true
        segmenter = seg
        val sess = DictationSession(
            segmenter = seg,
            decoder = { samples -> engine.decode(samples) },
            onDone = { result -> main.post { onDone(gen, result) } },
        )
        session = sess
        val audio = relay ?: return
        // Off the main thread: the audio recorded during the load goes through the VAD here.
        Recognition.background {
            audio.connect(sess::feed)
            main.post {
                if (isCurrent(gen)) {
                    connected = true
                    finishIfReady()
                }
            }
        }
        // Ticked before the model was ready: the message changes from loading to writing.
        if (sm.phase == DictationPhase.PROCESSING) {
            listener.onState(BubbleController.State.PROCESSING, service.getString(R.string.bubble_processing))
        }
    }

    /** A call or another app took the microphone, or it failed. */
    private fun onMicLost(gen: Int) {
        // Only a recording can lose its microphone; a late callback must not stop the decoding.
        if (gen != sm.generation || sm.phase != DictationPhase.RECORDING) return
        // Finish even mid-sentence, so speech not yet cut into a segment is kept.
        // An empty result is then reported as a microphone error.
        micLost = true
        tick()
    }

    /** Tick pressed: stop capture and insert once everything is decoded. */
    fun tick() {
        if (!sm.tick()) return
        val gen = sm.generation
        // Finish only after the microphone has stopped, so the last words are included.
        stopCapture {
            main.post {
                if (isCurrent(gen)) {
                    captureStopped = true
                    finishIfReady()
                }
            }
        }
        val message = if (session == null) R.string.bubble_loading else R.string.bubble_processing
        listener.onState(BubbleController.State.PROCESSING, service.getString(message))
    }

    /** Ends the session once the microphone has stopped and the model has all the audio. */
    private fun finishIfReady() {
        if (!captureStopped || !connected) return
        captureStopped = false
        val sess = session ?: return
        Recognition.background { sess.finish() }
    }

    /** Cancel from the user, or the field disappeared. Discards everything, including late results. */
    fun cancel() {
        if (!sm.busy) return
        teardown()
        listener.onState(BubbleController.State.IDLE, service.getString(R.string.bubble_cancelled))
    }

    /** Stops with an error message shown on the bubble. */
    fun abort(messageRes: Int) {
        teardown()
        listener.onState(BubbleController.State.ERROR, service.getString(messageRes))
    }

    /** Password field got focus: never record there. */
    fun onPasswordFocus() {
        if (sm.busy) abort(R.string.bubble_error_password)
    }

    private fun onDone(gen: Int, result: DictationResult) {
        if (!sm.finished(gen)) return
        val sess = session
        releaseResources(sess)
        when (result) {
            is DictationResult.Failed -> {
                listener.onState(BubbleController.State.ERROR, service.getString(R.string.bubble_error_recognition))
            }
            is DictationResult.Text -> {
                if (result.value.isEmpty()) {
                    val message = if (micLost) R.string.bubble_error_mic else R.string.bubble_error_silent
                    listener.onState(BubbleController.State.ERROR, service.getString(message))
                } else {
                    // Saved first: whatever happens to the insertion, the words are kept.
                    History.record(service, result.value)
                    deliver(result.value)
                }
            }
        }
    }

    /** Inserts into the same field if focus has not moved; otherwise copies to the clipboard. */
    private fun deliver(text: String) {
        val now = service.focusedInput()
        try {
            deliverTo(now, text)
        } finally {
            now.releaseCompat()
        }
    }

    private fun deliverTo(now: AccessibilityNodeInfo?, text: String) {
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
            // With no field known at the start, nothing "moved": just say it was copied.
            val message = if (target == null) R.string.bubble_copied else R.string.insert_focus_moved
            listener.onState(BubbleController.State.ERROR, service.getString(message))
        }
    }

    /** Stops the microphone; [onStopped] runs once no more audio can arrive. */
    private fun stopCapture(onStopped: () -> Unit = {}) {
        val rec = recorder
        recorder = null
        when {
            usingPathB -> MicForegroundService.attachSink(null, onStopped)
            rec != null -> rec.stop(onStopped)
            else -> onStopped()
        }
    }

    /** Stops capture and discards the session. Phase is set to IDLE by the caller. */
    private fun teardown() {
        sm.reset()
        relay?.close()
        relay = null
        stopCapture()
        val sess = session
        session = null
        sess?.cancel()
        // A decode may still be running; the engine is released only after it stops.
        val seg = segmenter
        segmenter = null
        seg?.release()
        val wasHeld = holderHeld
        holderHeld = false
        val h = holder
        if (sess != null || wasHeld) {
            // Own thread: waiting must not delay the next model load, and the engine
            // must not be released while a native decode is still running.
            Thread({
                while (sess != null && !sess.awaitStopped(DECODE_STOP_POLL_MS)) {
                }
                if (wasHeld) h?.giveBack()
            }, "benevis-teardown").start()
        }
    }

    private fun releaseResources(sess: DictationSession?) {
        sess?.close()
        segmenter?.release()
        segmenter = null
        session = null
        relay = null
        if (holderHeld) {
            holderHeld = false
            holder?.giveBack()
        }
    }

    companion object {
        private const val DECODE_STOP_POLL_MS = 15_000L
    }
}
