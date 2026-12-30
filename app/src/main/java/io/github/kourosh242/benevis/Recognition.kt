package io.github.kourosh242.benevis

import android.content.Context
import android.os.SystemClock
import io.github.kourosh242.benevis.speech.EngineHolder
import io.github.kourosh242.benevis.speech.SherpaRizehEngine
import java.util.concurrent.Executors

/**
 * Process-wide speech runtime: one engine holder, lazy loading, and the timing
 * numbers shown in Diagnostics. Loading and decoding never run on the main thread.
 */
object Recognition {

    @Volatile
    private var holder: EngineHolder? = null

    private val loader = Executors.newSingleThreadExecutor { r ->
        Thread(r, "benevis-load").apply { isDaemon = true }
    }

    /** Milliseconds the last model load took, or -1 if no load has finished. */
    @Volatile
    var lastLoadMs: Long = -1L
        private set

    /** Milliseconds the last segment decode took, or -1 if none. */
    @Volatile
    var lastDecodeMs: Long = -1L
        private set

    @Synchronized
    fun init(context: Context): EngineHolder {
        holder?.let { return it }
        val app = context.applicationContext
        val created = EngineHolder(
            factory = {
                val start = SystemClock.elapsedRealtime()
                val engine = SherpaRizehEngine.load(app.assets, Settings(app).threadCount)
                lastLoadMs = SystemClock.elapsedRealtime() - start
                EventLog.add("model loaded in $lastLoadMs ms")
                engine
            },
            idleTimeoutMs = { Settings(app).idleTimeoutSeconds * 1000L },
        )
        holder = created
        return created
    }

    /** Runs [block] on the loading thread. */
    fun background(block: () -> Unit) {
        loader.execute(block)
    }

    /** Loads the model in the background so the first dictation starts quickly. */
    fun prepareInBackground(context: Context) {
        val h = init(context)
        background {
            try {
                h.acquire()
                h.giveBack()
            } catch (t: Throwable) {
                EventLog.add("model preload failed: ${t.javaClass.simpleName}")
            }
        }
    }

    fun recordDecodeMs(ms: Long) {
        lastDecodeMs = ms
    }

    /** Releases the model if no dictation holds it. Called on memory pressure. */
    fun releaseIfIdle() {
        // Off the main thread: the holder lock is held for seconds while a model loads.
        background { holder?.releaseIfIdle() }
    }
}
