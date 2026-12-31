package io.github.kourosh242.benevis.speech

import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.RejectedExecutionException

/** Outcome of a dictation that was not cancelled. */
sealed class DictationResult {
    /** Joined text in segment order. Empty when no speech was recognized. */
    data class Text(val value: String) : DictationResult()

    /** At least one segment could not be decoded. Partial text is never inserted. */
    object Failed : DictationResult()
}

/**
 * One dictation: audio chunks go in, segments are decoded one after another on a
 * single background thread, and the joined text comes out once, after [finish].
 *
 * Threading: [feed] and [finish] may come from different background threads; they are serialized.
 * [finish] must come after the last [feed].
 * [cancel] may be called from any thread. Callbacks run on the ASR thread.
 * Cancel discards everything, including results that arrive later.
 */
class DictationSession(
    private val segmenter: SegmentDetector,
    private val decoder: (FloatArray) -> String,
    private val onDone: (DictationResult) -> Unit,
    private val executor: ExecutorService = newAsrExecutor(),
) {
    private val lock = Any()
    // Serializes feed/finish/cancel so the segmenter is never used during flush or release.
    private val feedLock = Any()
    private val parts = ArrayList<String?>() // index = segment sequence number
    private var pending = 0
    private var failed = false
    private var finishing = false
    private var delivered = false
    private var cancelled = false

    /** Number of segments not yet decoded (for tests). */
    val pendingSegments: Int get() = synchronized(lock) { pending }

    /** True once at least one speech segment has been found. */
    val hasSpeech: Boolean get() = synchronized(lock) { parts.isNotEmpty() }

    fun feed(samples: FloatArray) {
        synchronized(feedLock) {
            if (synchronized(lock) { cancelled || finishing }) return
            for (segment in segmenter.accept(samples)) submit(segment)
        }
    }

    fun finish() {
        synchronized(feedLock) {
            synchronized(lock) {
                if (cancelled || finishing) return
                finishing = true
            }
            for (segment in segmenter.flush()) submit(segment)
        }
        val result = synchronized(lock) { takeDeliveryLocked() }
        result?.let(onDone)
    }

    /** Discards everything. Queued segments are dropped; a decode already running finishes but its result is ignored. */
    fun cancel() {
        synchronized(feedLock) {
            synchronized(lock) {
                if (cancelled) return
                cancelled = true
                parts.clear()
                pending = 0
            }
        }
        executor.shutdownNow()
    }

    /** Waits until the decode thread has stopped (after [cancel]). Returns false on timeout. */
    fun awaitStopped(timeoutMs: Long): Boolean = executor.awaitTermination(timeoutMs, java.util.concurrent.TimeUnit.MILLISECONDS)

    /** Releases the decode thread after a normal finish. */
    fun close() {
        executor.shutdown()
    }

    private fun submit(samples: FloatArray) {
        val seq: Int
        synchronized(lock) {
            if (cancelled) return
            seq = parts.size
            parts.add(null)
            pending++
        }
        try {
            executor.execute { decodeOne(seq, samples) }
        } catch (e: RejectedExecutionException) {
            // Cancelled concurrently; the result would be discarded anyway.
        }
    }

    private fun decodeOne(seq: Int, samples: FloatArray) {
        val text: String? = try {
            decoder(samples)
        } catch (e: Throwable) {
            null
        }
        val result = synchronized(lock) {
            if (cancelled) return
            if (text == null) failed = true else parts[seq] = text
            pending--
            takeDeliveryLocked()
        }
        result?.let(onDone)
    }

    /** Must be called with [lock] held. Returns the result exactly once, when no work is left. */
    private fun takeDeliveryLocked(): DictationResult? {
        if (!finishing || pending > 0 || delivered || cancelled) return null
        delivered = true
        return if (failed) DictationResult.Failed else DictationResult.Text(joinSegmentTexts(parts))
    }

    companion object {
        fun newAsrExecutor(): ExecutorService =
            Executors.newSingleThreadExecutor { r -> Thread(r, "benevis-asr").apply { isDaemon = true } }
    }
}

/** Joins segment texts in order, skipping empty ones, with single spaces. */
fun joinSegmentTexts(parts: List<String?>): String =
    parts.asSequence()
        .filterNotNull()
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .joinToString(" ")

/** Adds silence before and after a segment so the model sees word edges. */
fun padWithSilence(samples: FloatArray, padSamples: Int = SAMPLE_RATE_HZ * 3 / 10): FloatArray {
    val out = FloatArray(samples.size + 2 * padSamples)
    samples.copyInto(out, destinationOffset = padSamples)
    return out
}
