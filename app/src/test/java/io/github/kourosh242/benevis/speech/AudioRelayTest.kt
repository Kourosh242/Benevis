package io.github.kourosh242.benevis.speech

import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AudioRelayTest {

    private fun chunk(n: Int) = floatArrayOf(n.toFloat())

    private val seen = ArrayList<Int>()
    private val sink: (FloatArray) -> Unit = { seen.add(it[0].toInt()) }

    @Test
    fun audioRecordedBeforeTheModelIsReadyIsReplayedInOrder() {
        val relay = AudioRelay()
        relay.feed(chunk(1))
        relay.feed(chunk(2))
        assertEquals(emptyList<Int>(), seen)
        relay.connect(sink)
        relay.feed(chunk(3))
        assertEquals(listOf(1, 2, 3), seen)
    }

    @Test
    fun cancelDropsHeldAndLaterAudio() {
        val relay = AudioRelay()
        relay.feed(chunk(1))
        relay.close()
        relay.connect(sink)
        relay.feed(chunk(2))
        assertEquals(emptyList<Int>(), seen)
    }

    @Test
    fun audioArrivingDuringTheReplayStaysInOrder() {
        val relay = AudioRelay()
        relay.feed(chunk(1))
        relay.feed(chunk(2))
        val replaying = CountDownLatch(1)
        val capture = Thread {
            replaying.await()
            relay.feed(chunk(3))
        }
        capture.start()
        relay.connect {
            replaying.countDown()
            sink(it)
        }
        capture.join(TimeUnit.SECONDS.toMillis(5))
        assertTrue(!capture.isAlive)
        assertEquals(listOf(1, 2, 3), seen)
    }
}
