package io.github.kourosh242.benevis.speech

/**
 * Speech engine behind a narrow interface. The app talks only to this interface,
 * so another model (for example Shenava Koochik) can be added later without
 * touching the bubble, recording, or insertion code.
 */
interface SpeechEngine {
    /** Short human-readable identifier, shown in Diagnostics. */
    val name: String

    /** Decodes one speech segment of 16 kHz mono float samples in [-1, 1]. Runs on the ASR thread. */
    fun decode(samples: FloatArray): String

    /** Creates a voice-activity detector for one recording. Use it on the recording thread only. */
    fun newSegmenter(): SegmentDetector

    fun release()
}

/** Splits a continuous stream into speech segments. Not thread-safe. */
interface SegmentDetector {
    /** Feeds samples and returns the speech segments that are now complete. */
    fun accept(samples: FloatArray): List<FloatArray>

    /** Ends the stream and returns the remaining segments. */
    fun flush(): List<FloatArray>

    fun release()
}

const val SAMPLE_RATE_HZ = 16000

/** Calls [block] with consecutive pieces of at most [window] samples, losing none. */
fun forEachWindow(samples: FloatArray, window: Int, block: (FloatArray) -> Unit) {
    for (from in samples.indices step window) {
        block(samples.copyOfRange(from, minOf(from + window, samples.size)))
    }
}
