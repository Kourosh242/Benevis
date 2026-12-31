package io.github.kourosh242.benevis.speech

import java.util.concurrent.Executors
import java.util.concurrent.ScheduledExecutorService
import java.util.concurrent.ScheduledFuture
import java.util.concurrent.TimeUnit

/**
 * Loads the engine on first use and releases it after an idle timeout, or on memory pressure,
 * but never while a dictation holds it.
 */
class EngineHolder(
    private val factory: () -> SpeechEngine,
    private val idleTimeoutMs: () -> Long,
) {
    private val scheduler: ScheduledExecutorService = Executors.newSingleThreadScheduledExecutor { r ->
        Thread(r, "benevis-engine-idle").apply { isDaemon = true }
    }
    private var engine: SpeechEngine? = null
    private var holders = 0
    private var idleTask: ScheduledFuture<*>? = null

    /**
     * Returns the engine and marks it in use. Pair every call with [giveBack].
     * The first call loads the model. The load runs outside the lock, so [giveBack]
     * and [releaseIfIdle] never wait for it.
     */
    fun acquire(): SpeechEngine {
        synchronized(this) {
            cancelIdleLocked()
            holders++
            engine?.let { return it }
        }
        val created = try {
            factory()
        } catch (t: Throwable) {
            synchronized(this) { if (holders > 0) holders-- }
            throw t
        }
        synchronized(this) {
            val existing = engine
            if (existing != null) {
                // Another caller loaded it first; keep one engine.
                created.release()
                return existing
            }
            engine = created
            return created
        }
    }

    @Synchronized
    fun giveBack() {
        if (holders > 0) holders--
        if (holders == 0) scheduleIdleLocked()
    }

    /** Releases the engine now if nothing holds it. Call on memory pressure. */
    @Synchronized
    fun releaseIfIdle() {
        if (holders == 0) releaseLocked()
    }

    @Synchronized
    fun shutdown() {
        cancelIdleLocked()
        releaseLocked()
        scheduler.shutdownNow()
    }

    private fun scheduleIdleLocked() {
        cancelIdleLocked()
        idleTask = scheduler.schedule(Runnable { releaseIfIdle() }, idleTimeoutMs(), TimeUnit.MILLISECONDS)
    }

    private fun cancelIdleLocked() {
        idleTask?.cancel(false)
        idleTask = null
    }

    private fun releaseLocked() {
        engine?.release()
        engine = null
    }
}
