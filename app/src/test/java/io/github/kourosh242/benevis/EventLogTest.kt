package io.github.kourosh242.benevis

import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class EventLogTest {

    @Before
    fun setUp() = EventLog.clear()

    @Test
    fun keepsMessagesInOrder() {
        EventLog.add("first")
        EventLog.add("second")
        val lines = EventLog.snapshot().lines()
        assertTrue(lines[0].endsWith("first"))
        assertTrue(lines[1].endsWith("second"))
    }

    @Test
    fun isBoundedToMaxEntries() {
        repeat(1000) { EventLog.add("line $it") }
        assertTrue(EventLog.snapshot().lines().size <= 300)
        assertTrue(EventLog.snapshot().contains("line 999"))
    }
}
