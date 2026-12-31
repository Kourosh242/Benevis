package io.github.kourosh242.benevis

import org.junit.Assert.assertEquals
import org.junit.Test

class TextSpliceTest {

    @Test
    fun appendsAtEndWithSpace() {
        val r = TextSplice.splice("سلام", 4, 4, "دنیا")
        assertEquals("سلام دنیا", r.text)
        assertEquals(r.text.length, r.cursor)
    }

    @Test
    fun emptyFieldHasNoLeadingSpace() {
        val r = TextSplice.splice("", 0, 0, "خوبی")
        assertEquals("خوبی", r.text)
        assertEquals(4, r.cursor)
    }

    @Test
    fun insertsMidTextKeepingWhatFollows() {
        // cursor after "سلام " (index 5); "خوبی" follows the cursor
        val r = TextSplice.splice("سلام خوبی", 5, 5, "بچه ها")
        assertEquals("سلام بچه ها خوبی", r.text)
        assertEquals(5 + "بچه ها".length, r.cursor)
    }

    @Test
    fun replacesSelection() {
        val r = TextSplice.splice("یک دو سه", 2, 5, "چهار")
        assertEquals("یک چهار سه", r.text)
    }

    @Test
    fun replacesABackwardSelection() {
        val r = TextSplice.splice("یک دو سه", 5, 2, "چهار")
        assertEquals("یک چهار سه", r.text)
    }

    @Test
    fun doesNotDoubleSpaceBeforeWhitespace() {
        val r = TextSplice.splice("سلام ", 5, 5, "دنیا")
        assertEquals("سلام دنیا", r.text)
    }

    @Test
    fun clampsOutOfRangeSelection() {
        val r = TextSplice.splice("abc", 99, -4, "d")
        assertEquals("abc d", r.text)
    }

    @Test
    fun emptyInsertionKeepsText() {
        val r = TextSplice.splice("abc", 1, 1, "")
        assertEquals("abc", r.text)
        assertEquals(1, r.cursor)
    }

    @Test
    fun `pads a committed text from its neighbours`() {
        assertEquals(" دو", TextSplice.pad("یک", "", "دو"))
        assertEquals("دو ", TextSplice.pad("یک ", "سه", "دو"))
    }
}
