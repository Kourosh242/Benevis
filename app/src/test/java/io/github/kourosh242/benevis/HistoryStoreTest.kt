package io.github.kourosh242.benevis

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class HistoryStoreTest {

    @get:Rule
    val folder = TemporaryFolder()

    private fun store(max: Int = 100) = HistoryStore(File(folder.root, "history.tsv"), max)

    @Test
    fun keepsNewestFirstAcrossInstances() {
        store().add("اول", 1000)
        store().add("دوم", 2000)
        assertEquals(listOf("دوم", "اول"), store().all().map { it.text })
    }

    @Test
    fun keepsLineBreaksTabsAndBackslashes() {
        val text = "a\tb\nc\\n d\r"
        store().add(text, 1)
        assertEquals(text, store().all().single().text)
    }

    @Test
    fun dropsTheOldestBeyondTheLimit() {
        for (i in 1..5) store(max = 3).add("t$i", i.toLong())
        assertEquals(listOf("t5", "t4", "t3"), store().all().map { it.text })
    }

    @Test
    fun idsStayUniqueSoDeleteRemovesOneEntry() {
        store().add("x", 5)
        store().add("y", 5)
        store().remove(store().all().first().id)
        assertEquals(listOf("x"), store().all().map { it.text })
    }

    @Test
    fun ignoresBlankTextAndDamagedLinesAndClears() {
        store().add("   ", 1)
        assertEquals(emptyList<HistoryEntry>(), store().all())
        File(folder.root, "history.tsv").writeText("junk\n7\tok\n")
        assertEquals(listOf("ok"), store().all().map { it.text })
        store().clear()
        assertEquals(emptyList<HistoryEntry>(), store().all())
    }
}
