package io.github.kourosh242.benevis.speech

import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class EngineHolderTest {

    private class FakeEngine(val id: Int) : SpeechEngine {
        var released = false
        override val name = "fake"
        override fun decode(samples: FloatArray) = ""
        override fun newSegmenter(): SegmentDetector = object : SegmentDetector {
            override fun accept(samples: FloatArray) = emptyList<FloatArray>()
            override fun flush() = emptyList<FloatArray>()
            override fun release() = Unit
        }
        override fun release() { released = true }
    }

    private val loads = AtomicInteger()

    private fun holder(load: () -> SpeechEngine = { FakeEngine(loads.incrementAndGet()) }) =
        EngineHolder(factory = load, idleTimeoutMs = { 60_000L })

    @Test
    fun firstAcquireLoadsAndLaterAcquiresReuseTheEngine() {
        val h = holder()
        val a = h.acquire()
        h.giveBack()
        val b = h.acquire()
        h.giveBack()
        assertSame(a, b)
        assertEquals(1, loads.get())
    }

    @Test
    fun engineStaysWhileHeldAndIsReleasedWhenIdle() {
        val h = holder()
        val e = h.acquire() as FakeEngine
        h.releaseIfIdle()
        assertFalse("held engine must not be released", e.released)
        h.giveBack()
        h.releaseIfIdle()
        assertTrue("idle engine is released on request", e.released)
    }

    @Test
    fun pinnedEngineSurvivesDictationUseAndReleaseRequests() {
        val h = holder()
        val pin = h.acquire() as FakeEngine   // what the bubble does while visible
        val dictation = h.acquire()           // a dictation starts and ends
        h.giveBack()
        h.releaseIfIdle()
        assertFalse(pin.released)
        assertSame(pin, dictation)
        h.giveBack()                          // bubble hides
        h.releaseIfIdle()
        assertTrue(pin.released)
    }

    @Test
    fun slowLoadDoesNotBlockOtherCallers() {
        val started = CountDownLatch(1)
        val finish = CountDownLatch(1)
        val h = holder {
            started.countDown()
            finish.await(10, TimeUnit.SECONDS)
            FakeEngine(1)
        }
        val loader = Thread { h.acquire() }
        loader.start()
        assertTrue(started.await(5, TimeUnit.SECONDS))
        // While the load is still running, another thread must not wait for it.
        val other = Thread { h.giveBack(); h.releaseIfIdle() }
        other.start()
        other.join(2_000)
        assertFalse("giveBack/releaseIfIdle blocked behind the model load", other.isAlive)
        finish.countDown()
        loader.join(5_000)
    }

    @Test
    fun failedLoadIsNotCachedAndCanBeRetried() {
        val attempts = AtomicInteger()
        val h = holder {
            if (attempts.incrementAndGet() == 1) throw IllegalStateException("no model yet")
            FakeEngine(7)
        }
        try {
            h.acquire()
            throw AssertionError("first load should fail")
        } catch (expected: IllegalStateException) {
            // expected
        }
        val e = h.acquire() as FakeEngine
        assertEquals(7, e.id)
        assertEquals(2, attempts.get())
    }
}
