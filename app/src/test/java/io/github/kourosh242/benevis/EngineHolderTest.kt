package io.github.kourosh242.benevis

import io.github.kourosh242.benevis.speech.SegmentDetector
import io.github.kourosh242.benevis.speech.SpeechEngine
import io.github.kourosh242.benevis.speech.EngineHolder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.atomic.AtomicInteger

class EngineHolderTest {

    private class FakeEngine(val id: Int) : SpeechEngine {
        override val name = "fake-$id"
        var released = false
        override fun decode(samples: FloatArray): String = ""
        override fun newSegmenter(): SegmentDetector = throw UnsupportedOperationException()
        override fun release() {
            released = true
        }
    }

    @Test
    fun loadsOnceAndReusesWhileHeld() {
        val loads = AtomicInteger()
        val holder = EngineHolder({ FakeEngine(loads.incrementAndGet()) }, idleTimeoutMs = { 60_000L })
        val a = holder.acquire()
        val b = holder.acquire()
        assertSame(a, b)
        assertEquals(1, loads.get())
        holder.giveBack()
        holder.giveBack()
        holder.shutdown()
    }

    @Test
    fun releaseIfIdleDoesNotFreeAHeldEngine() {
        val holder = EngineHolder({ FakeEngine(1) }, idleTimeoutMs = { 60_000L })
        val e = holder.acquire() as FakeEngine
        holder.releaseIfIdle()
        assertFalse(e.released)
        holder.giveBack()
        holder.releaseIfIdle()
        assertTrue(e.released)
        holder.shutdown()
    }

    @Test
    fun idleTimeoutReleasesAfterGiveBack() {
        val holder = EngineHolder({ FakeEngine(1) }, idleTimeoutMs = { 30L })
        val e = holder.acquire() as FakeEngine
        holder.giveBack()
        Thread.sleep(400)
        assertTrue("engine should be released after the idle timeout", e.released)
        holder.shutdown()
    }

    @Test
    fun acquireAfterIdleReleaseLoadsAgain() {
        val loads = AtomicInteger()
        val holder = EngineHolder({ FakeEngine(loads.incrementAndGet()) }, idleTimeoutMs = { 60_000L })
        holder.acquire()
        holder.giveBack()
        holder.releaseIfIdle()
        holder.acquire()
        assertEquals(2, loads.get())
        holder.giveBack()
        holder.shutdown()
    }

    @Test
    fun failedLoadDoesNotLeaveAHolder() {
        var fail = true
        val holder = EngineHolder({
            if (fail) throw IllegalStateException("missing model")
            FakeEngine(2)
        }, idleTimeoutMs = { 60_000L })
        try {
            holder.acquire()
            throw AssertionError("expected failure")
        } catch (e: IllegalStateException) {
            // expected
        }
        fail = false
        // A failed load must not count as a holder: a later load works and can be released.
        val e = holder.acquire() as FakeEngine
        holder.giveBack()
        holder.releaseIfIdle()
        assertTrue(e.released)
        holder.shutdown()
    }

    @Test
    fun idleTimeoutIsReadWhenScheduling() {
        var timeout = 60_000L
        val holder = EngineHolder({ FakeEngine(1) }, idleTimeoutMs = { timeout })
        val e = holder.acquire() as FakeEngine
        timeout = 20L // changed in settings while held
        holder.giveBack()
        Thread.sleep(300)
        assertTrue(e.released)
        holder.shutdown()
    }

    @Test
    fun engineSurvivesUntilTheLastHolderGivesBack() {
        val holder = EngineHolder({ FakeEngine(1) }, idleTimeoutMs = { 60_000L })
        val e = holder.acquire() as FakeEngine
        holder.acquire()
        holder.giveBack()
        holder.releaseIfIdle()
        assertFalse(e.released)
        holder.giveBack()
        holder.releaseIfIdle()
        assertTrue(e.released)
        holder.shutdown()
    }
}
