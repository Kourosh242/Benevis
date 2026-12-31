package io.github.kourosh242.benevis

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Path A capture: records directly from the calling component.
 * 16 kHz, mono, PCM16, converted to float in [-1, 1]. Never writes to disk.
 *
 * Detects blocked / silent capture (all-zero buffers) so the caller can show
 * an error instead of returning empty text.
 */
class AudioRecorder {

    private var record: AudioRecord? = null
    private val running = AtomicBoolean(false)
    private var thread: Thread? = null

    /** Called on the capture thread for each chunk of float samples. */
    var onSamples: ((FloatArray) -> Unit)? = null

    /** Called with the current peak level in [0, 1] for UI meters. */
    var onLevel: ((Float) -> Unit)? = null

    /** Called when about 3 s of all-zero audio arrive, or when reading fails. */
    var onAllZero: (() -> Unit)? = null

    @SuppressLint("MissingPermission")
    fun start() {
        val minBuffer = AudioRecord.getMinBufferSize(
            SAMPLE_RATE,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
        )
        val bufferSize = maxOf(minBuffer, SAMPLE_RATE * 2) // >= 1s of audio
        val rec = AudioRecord(
            MediaRecorder.AudioSource.MIC,
            SAMPLE_RATE,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
            bufferSize,
        )
        if (rec.state != AudioRecord.STATE_INITIALIZED) {
            rec.release()
            throw IllegalStateException("AudioRecord not initialized")
        }
        try {
            rec.startRecording()
            check(rec.recordingState == AudioRecord.RECORDSTATE_RECORDING) { "AudioRecord did not start" }
        } catch (e: IllegalStateException) {
            rec.release()
            throw e
        }
        record = rec
        running.set(true)
        thread = Thread({ captureLoop(rec) }, "benevis-audio").apply {
            isDaemon = true
            start()
        }
        EventLog.add("audio: capture started (path A)")
    }

    private fun captureLoop(rec: AudioRecord) {
        val shortBuf = ShortArray(BUFFER_SAMPLES)
        var silentChunks = 0
        while (running.get()) {
            val read = rec.read(shortBuf, 0, shortBuf.size)
            if (read < 0) {
                // A dead or revoked recorder keeps failing: stop instead of spinning.
                EventLog.add("audio: read error $read")
                onAllZero?.invoke()
                break
            }
            if (read == 0) continue
            val samples = FloatArray(read)
            var peak = 0f
            var allZero = true
            for (i in 0 until read) {
                val v = shortBuf[i]
                if (v != 0.toShort()) allZero = false
                val f = v / 32768f
                samples[i] = f
                val a = kotlin.math.abs(f)
                if (a > peak) peak = a
            }
            if (allZero) {
                silentChunks++
                if (silentChunks == SILENT_THRESHOLD) {
                    EventLog.add("audio: silent/all-zero capture detected")
                    onAllZero?.invoke()
                }
            } else {
                silentChunks = 0
            }
            onLevel?.invoke(peak)
            onSamples?.invoke(samples)
        }
        try {
            rec.stop()
        } catch (e: Exception) {
            // ignore
        }
        rec.release()
        EventLog.add("audio: capture stopped")
    }

    /**
     * Ends capture. The capture thread finishes its last buffer first, so no tail audio is lost.
     * The wait runs on a helper thread, never on the caller's (main) thread, and [onStopped]
     * runs after the capture thread has ended. Without [onStopped] the call blocks instead.
     */
    fun stop(onStopped: (() -> Unit)? = null) {
        running.set(false)
        val t = thread
        thread = null
        record = null
        if (onStopped == null) {
            t?.join(2000)
            return
        }
        Thread({
            t?.join(2000)
            onStopped()
        }, "benevis-audio-stop").apply {
            isDaemon = true
            start()
        }
    }

    companion object {
        const val SAMPLE_RATE = 16000
        private const val BUFFER_SAMPLES = 1600 // 100 ms
        private const val SILENT_THRESHOLD = 30 // ~3 s of silence
    }
}
