package io.github.kourosh242.benevis.speech

import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DictationSessionTest {

    /** Each fed chunk becomes one segment; flush returns the chunks held back. */
    private class FakeSegmenter(private val holdBack: Int = 0) : SegmentDetector {
        private val held = ArrayList<FloatArray>()
        override fun accept(samples: FloatArray): List<FloatArray> {
            held.add(samples)
            val out = ArrayList<FloatArray>()
            while (held.size > holdBack) out.add(held.removeAt(0))
            return out
        }
        override fun flush(): List<FloatArray> {
            val out = ArrayList(held)
            held.clear()
            return out
        }
        override fun release() {}
    }

    private fun chunk(id: Int) = floatArrayOf(id.toFloat())

    @Test
    fun joinsSegmentsInOrderEvenWhenDecodesFinishOutOfOrder() {
        val done = CountDownLatch(1)
        var result: DictationResult? = null
        val session = DictationSession(
            segmenter = FakeSegmenter(),
            decoder = { s ->
                // The first segment is slow, so later ones finish earlier.
                if (s[0] == 0f) Thread.sleep(50)
                "w${s[0].toInt()}"
            },
            onDone = { result = it; done.countDown() },
        )
        session.feed(chunk(0)); session.feed(chunk(1)); session.feed(chunk(2))
        session.finish()
        assertTrue(done.await(5, TimeUnit.SECONDS))
        assertEquals(DictationResult.Text("w0 w1 w2"), result)
    }

    @Test
    fun flushDeliversHeldBackSegmentsOnce() {
        val done = CountDownLatch(1)
        var calls = 0
        val session = DictationSession(
            segmenter = FakeSegmenter(holdBack = 2),
            decoder = { "x" },
            onDone = { calls++; done.countDown() },
        )
        session.feed(chunk(0)); session.feed(chunk(1)); session.feed(chunk(2))
        session.finish()
        session.finish() // second call is ignored
        assertTrue(done.await(5, TimeUnit.SECONDS))
        Thread.sleep(50)
        assertEquals(1, calls)
    }

    @Test
    fun decodeFailureMarksWholeDictationFailed() {
        val done = CountDownLatch(1)
        var result: DictationResult? = null
        val session = DictationSession(
            segmenter = FakeSegmenter(),
            decoder = { s -> if (s[0] == 1f) throw IllegalStateException("boom") else "ok" },
            onDone = { result = it; done.countDown() },
        )
        session.feed(chunk(0)); session.feed(chunk(1)); session.feed(chunk(2))
        session.finish()
        assertTrue(done.await(5, TimeUnit.SECONDS))
        assertEquals(DictationResult.Failed, result)
    }

    @Test
    fun cancelDiscardsLateResults() {
        val gate = CountDownLatch(1)
        val started = CountDownLatch(1)
        var calls = 0
        val session = DictationSession(
            segmenter = FakeSegmenter(),
            decoder = { started.countDown(); gate.await(5, TimeUnit.SECONDS); "late" },
            onDone = { calls++ },
        )
        session.feed(chunk(0))
        assertTrue(started.await(5, TimeUnit.SECONDS))
        session.cancel()
        gate.countDown()
        session.feed(chunk(1)) // ignored after cancel
        session.finish()       // ignored after cancel
        Thread.sleep(100)
        assertEquals(0, calls)
    }

    @Test
    fun emptyDictationDeliversEmptyText() {
        val done = CountDownLatch(1)
        var result: DictationResult? = null
        val session = DictationSession(
            segmenter = FakeSegmenter(),
            decoder = { "" },
            onDone = { result = it; done.countDown() },
            executor = Executors.newSingleThreadExecutor(),
        )
        session.finish()
        assertTrue(done.await(5, TimeUnit.SECONDS))
        assertEquals(DictationResult.Text(""), result)
    }

    @Test
    fun joinSkipsEmptyAndTrimsParts() {
        assertEquals("الف ب", joinSegmentTexts(listOf(" الف ", null, "", "  ", "ب ")))
    }

    @Test
    fun padAddsSilenceOnBothEnds() {
        val out = padWithSilence(floatArrayOf(0.5f, 0.25f), padSamples = 3)
        assertEquals(8, out.size)
        assertEquals(0f, out[0], 0f)
        assertEquals(0.5f, out[3], 0f)
        assertEquals(0.25f, out[4], 0f)
        assertEquals(0f, out[7], 0f)
    }
}
