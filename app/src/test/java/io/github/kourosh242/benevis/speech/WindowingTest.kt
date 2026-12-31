package io.github.kourosh242.benevis.speech

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test

class WindowingTest {

    private fun split(size: Int): List<FloatArray> {
        val out = ArrayList<FloatArray>()
        forEachWindow(FloatArray(size) { it.toFloat() }, 512) { out.add(it) }
        return out
    }

    @Test
    fun keepsEverySampleInOrderAndNeverExceedsTheWindow() {
        val parts = split(1600) // one capture chunk
        assertEquals(listOf(512, 512, 512, 64), parts.map { it.size })
        val joined = parts.flatMap { it.asList() }.toFloatArray()
        assertArrayEquals(FloatArray(1600) { it.toFloat() }, joined, 0f)
    }

    @Test
    fun handlesEmptyShortAndExactInput() {
        assertEquals(emptyList<Int>(), split(0).map { it.size })
        assertEquals(listOf(10), split(10).map { it.size })
        assertEquals(listOf(512), split(512).map { it.size })
    }
}
