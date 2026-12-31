package io.github.kourosh242.benevis

/**
 * Cleans recognizer output for Persian text. Pure and deterministic; applied once per decoded
 * segment, so [normalize] must be idempotent (normalize(normalize(x)) == normalize(x)).
 *
 * What it does:
 * - Arabic letters that the keyboard does not produce (ي ك ة) become their Persian forms (ی ک ه).
 * - Tatweel (ـ) and Arabic diacritics are removed.
 * - Arabic-Indic digits become Persian digits.
 * - Zero-width non-joiners (ZWNJ) that do not separate two letters are removed; repeated ones are merged.
 * - Spaces before punctuation are removed; one space follows a Persian or Latin sentence mark when a letter follows.
 * - Runs of spaces collapse to one; leading and trailing spaces are removed.
 *
 * What it does not do: numbers are not converted (the model outputs words), and nothing is
 * added to or removed from the words themselves.
 */
object PersianText {

    private val ARABIC_TO_PERSIAN = mapOf(
        '\u064A' to '\u06CC', // ي -> ی
        '\u0643' to '\u06A9', // ك -> ک
        '\u0629' to '\u0647', // ة -> ه
    )

    private const val TATWEEL = '\u0640'
    /** Arabic harakat, tanween, sukun, superscript alef and the other combining marks in the Arabic block. */
    private fun isArabicDiacritic(c: Char): Boolean =
        c in '\u064B'..'\u065F' || c == '\u0670'

    fun normalize(text: String): String {
        if (text.isEmpty()) return text

        // 1. Letter and digit forms, removal of tatweel and diacritics.
        val mapped = StringBuilder(text.length)
        for (c in text) {
            when {
                c == TATWEEL || isArabicDiacritic(c) -> Unit
                c in '\u0660'..'\u0669' -> mapped.append('\u06F0' + (c - '\u0660'))
                ARABIC_TO_PERSIAN.containsKey(c) -> mapped.append(ARABIC_TO_PERSIAN.getValue(c))
                else -> mapped.append(c)
            }
        }
        var s = mapped.toString()

        // 2. ZWNJ: merge repeats, then drop those that do not sit between two characters.
        s = Regex("\u200C{2,}").replace(s, "\u200C")
        s = Regex("(^|\\s)\u200C+").replace(s, "$1")
        s = Regex("\u200C+(\\s|$)").replace(s, "$1")
        s = Regex("\u200C+(?=\\p{P})").replace(s, "")

        // 3. Spaces: collapse runs, no space before punctuation, one space after a sentence mark.
        s = s.replace(Regex("[ \\t\\u00A0]+"), " ")
        s = s.replace(Regex(" +([،؛؟!.,:;?])"), "$1")
        s = s.replace(Regex("([،؛؟!?])(?=[\\p{L}])"), "$1 ")
        // Only before a letter: "۳.۵" (decimal) and "3.5" keep their dot.
        s = s.replace(Regex("\\.(?=[\\u0621-\\u06D3])"), ". ")

        return s.trim()
    }
}
