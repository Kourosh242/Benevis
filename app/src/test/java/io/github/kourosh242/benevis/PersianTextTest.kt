package io.github.kourosh242.benevis

import org.junit.Assert.assertEquals
import org.junit.Test

class PersianTextTest {

    @Test
    fun arabicLettersBecomePersianLetters() {
        assertEquals("کتاب", PersianText.normalize("كتاب"))
        assertEquals("مدرسه", PersianText.normalize("مدرسة"))
        assertEquals("نی", PersianText.normalize("ني"))
    }

    @Test
    fun tatweelAndDiacriticsAreRemoved() {
        assertEquals("سلام", PersianText.normalize("ســـلام"))
        assertEquals("کتاب", PersianText.normalize("كِتَابٌ"))
    }

    @Test
    fun arabicIndicDigitsBecomePersianDigits() {
        assertEquals("۱۲۳", PersianText.normalize("١٢٣"))
        assertEquals("۱۲۳", PersianText.normalize("۱۲۳"))
    }

    @Test
    fun zwnjBetweenLettersIsKept() {
        val word = "می\u200cروم"
        assertEquals(word, PersianText.normalize(word))
    }

    @Test
    fun zwnjAtEdgesOrBeforeSpaceIsRemoved() {
        assertEquals("سلام", PersianText.normalize("\u200cسلام\u200c"))
        assertEquals("سلام دنیا", PersianText.normalize("سلام\u200c دنیا"))
        assertEquals("سلام دنیا", PersianText.normalize("سلام\u200c\u200c\u200c دنیا"))
    }

    @Test
    fun spacesBeforePunctuationAreRemoved() {
        assertEquals("سلام!", PersianText.normalize("سلام !"))
        assertEquals("سلام، دنیا", PersianText.normalize("سلام ،دنیا"))
        assertEquals("چطوری؟ خوبم", PersianText.normalize("چطوری ؟خوبم"))
    }

    @Test
    fun spaceFollowsSentenceMarkBeforeLetter() {
        assertEquals("سلام؛ دنیا", PersianText.normalize("سلام؛دنیا"))
        assertEquals("a. ب", PersianText.normalize("a.ب"))
    }

    @Test
    fun decimalPointsAreNotSpaced() {
        assertEquals("۳.۵", PersianText.normalize("۳.۵"))
        assertEquals("۳.۵", PersianText.normalize("٣.٥"))
        assertEquals("3.5 ۱۲", PersianText.normalize("3.5 ۱۲"))
    }

    @Test
    fun runsOfSpacesCollapseAndEdgesAreTrimmed() {
        assertEquals("سلام دنیا", PersianText.normalize("   سلام    دنیا  "))
    }

    @Test
    fun emptyAndPunctuationOnlyInputs() {
        assertEquals("", PersianText.normalize(""))
        assertEquals("", PersianText.normalize("   "))
        assertEquals("؟", PersianText.normalize(" ؟ "))
    }

    @Test
    fun normalizeIsIdempotent() {
        val samples = listOf(
            "كتاب ،ني  ؟ ١٢",
            "سلام؟خوبی؟آره.ببین",
            "\u200cمی\u200c\u200cروم ـ ـ ـ",
            "a.ب  c !d",
            "",
        )
        for (s in samples) {
            val once = PersianText.normalize(s)
            assertEquals("not idempotent for: $s", once, PersianText.normalize(once))
        }
    }
}
