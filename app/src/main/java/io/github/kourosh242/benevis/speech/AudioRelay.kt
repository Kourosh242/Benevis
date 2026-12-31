package io.github.kourosh242.benevis.speech

/**
 * Sits between the microphone and the recognizer, so recording can start before the model is
 * ready. Audio is held in memory until [connect], then replayed in order, and later audio goes
 * straight through. Nothing is written to disk.
 */
class AudioRelay {
    private val lock = Any()
    private val held = ArrayList<FloatArray>()
    private var target: ((FloatArray) -> Unit)? = null

    @Volatile
    private var closed = false

    /** Called on the capture thread. */
    fun feed(samples: FloatArray) {
        synchronized(lock) {
            if (closed) return
            val sink = target
            if (sink != null) sink(samples) else held.add(samples)
        }
    }

    /**
     * Replays the held audio into [sink] and sends all later audio there. Call off the main
     * thread: the replay can take a while.
     */
    fun connect(sink: (FloatArray) -> Unit) {
        synchronized(lock) {
            for (chunk in held) {
                if (closed) break
                sink(chunk)
            }
            held.clear()
            target = sink
        }
    }

    /** Drops everything from now on. Never blocks, so the main thread can call it. */
    fun close() {
        closed = true
    }
}
