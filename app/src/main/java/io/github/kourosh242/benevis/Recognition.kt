package io.github.kourosh242.benevis

import android.content.Context
import io.github.kourosh242.benevis.speech.EngineHolder
import io.github.kourosh242.benevis.speech.SherpaRizehEngine
import java.util.concurrent.Executors

/**
 * Process-wide speech runtime: one engine holder and lazy loading.
 * Loading and decoding never run on the main thread.
 */
object Recognition {

    @Volatile
    private var holder: EngineHolder? = null

    /** One thread for loads, pins and dictation work, so their order is kept. */
    private val loader = Executors.newSingleThreadExecutor { r ->
        Thread(r, "benevis-load").apply { isDaemon = true }
    }

    /** Only touched on the loader thread. True while the bubble keeps the model loaded. */
    private var pinned = false

    @Synchronized
    fun init(context: Context): EngineHolder {
        holder?.let { return it }
        val app = context.applicationContext
        val created = EngineHolder(
            factory = {
                SherpaRizehEngine.load(app.assets, Settings(app).threadCount)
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

    /**
     * Keeps the model loaded while the bubble is shown, so a tap starts recording at once.
     * Turning it off lets the idle timer release the model. Calls are applied in order.
     */
    fun keepLoaded(context: Context, on: Boolean) {
        val h = init(context)
        background {
            try {
                if (on && !pinned) {
                    pinned = true
                    h.acquire() // holds one reference until released below
                } else if (!on && pinned) {
                    pinned = false
                    h.giveBack()
                }
            } catch (t: Throwable) {
                // The model did not load. The next dictation reports it.
                pinned = false
            }
        }
    }

    /** Releases the model if no dictation holds it. Called on memory pressure. */
    fun releaseIfIdle() {
        // Off the main thread: the holder lock is held for seconds while a model loads.
        background { holder?.releaseIfIdle() }
    }
}
