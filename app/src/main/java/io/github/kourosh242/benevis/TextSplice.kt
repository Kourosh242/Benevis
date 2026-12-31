package io.github.kourosh242.benevis

/**
 * Pure text logic for inserting dictated text into existing content.
 * Kept free of Android types so it can be unit-tested on the JVM.
 */
object TextSplice {

    data class Result(val text: String, val cursor: Int)

    /**
     * Replaces the selection [selStart, selEnd) with [insertion]. A collapsed selection is
     * the cursor. Adds one space before the insertion if the text before it does not end
     * with whitespace, and one after it if the text after it starts with a letter or digit.
     * The returned cursor sits just after the inserted words.
     */
    fun splice(existing: String, selStart: Int, selEnd: Int, insertion: String): Result {
        if (insertion.isEmpty()) {
            val c = selStart.coerceIn(0, existing.length)
            return Result(existing, c)
        }
        val anchor = selStart.coerceIn(0, existing.length)
        // A backward selection reports its end before its start; a negative end means none.
        val focus = if (selEnd < 0) anchor else selEnd.coerceIn(0, existing.length)
        val start = minOf(anchor, focus)
        val end = maxOf(anchor, focus)
        val before = existing.substring(0, start)
        val after = existing.substring(end)
        val lead = leading(before)
        val text = before + pad(before, after, insertion) + after
        return Result(text, before.length + lead.length + insertion.length)
    }

    /** [insertion] with the spaces needed to separate it from its neighbours. */
    fun pad(before: CharSequence, after: CharSequence, insertion: String): String {
        val trail = if (after.isNotEmpty() && after.first().isLetterOrDigit()) " " else ""
        return leading(before) + insertion + trail
    }

    private fun leading(before: CharSequence): String =
        if (before.isNotEmpty() && !before.last().isWhitespace()) " " else ""
}
