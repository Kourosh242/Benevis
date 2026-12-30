package io.github.kourosh242.benevis

import org.junit.Assert.assertEquals
import org.junit.Test

class UiLogicTest {

    @Test
    fun convertsOnlyDigits() {
        assertEquals("۰:۰۷ / v۰.۰.۱", toPersianDigits("0:07 / v0.0.1"))
    }

    @Test
    fun levelHistoryReadsNewestFirstAndForgetsOld() {
        val h = LevelHistory(3)
        assertEquals(0f, h[0], 0f)
        listOf(0.1f, 0.2f, 0.3f, 0.4f).forEach(h::push)
        assertEquals(listOf(0.4f, 0.3f, 0.2f, 0f), (0..3).map { h[it] })
        h.push(7f) // clipped to the valid range
        assertEquals(1f, h[0], 0f)
        h.clear()
        assertEquals(0f, h[0], 0f)
        assertEquals(0, h.total)
    }
}
