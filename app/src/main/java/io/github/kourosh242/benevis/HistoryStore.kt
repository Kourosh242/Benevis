package io.github.kourosh242.benevis

import java.io.File

/** One dictation. [id] is its time in milliseconds, unique within the store. */
data class HistoryEntry(val id: Long, val text: String)

/**
 * Past dictations, newest first, one per line in a private file. Free of Android types
 * so it can be tested on the JVM. Callers use it from the main thread only.
 */
class HistoryStore(private val file: File, private val maxEntries: Int = 100) {

    fun all(): List<HistoryEntry> {
        if (!file.exists()) return emptyList()
        return file.readText().split('\n').mapNotNull { line ->
            val tab = line.indexOf('\t')
            val id = if (tab > 0) line.substring(0, tab).toLongOrNull() else null
            id?.let { HistoryEntry(it, unescape(line.substring(tab + 1))) }
        }
    }

    fun add(text: String, now: Long) {
        if (text.isBlank()) return
        val old = all()
        val id = maxOf(now, (old.maxOfOrNull { it.id } ?: 0L) + 1)
        write((listOf(HistoryEntry(id, text)) + old).take(maxEntries))
    }

    fun remove(id: Long) = write(all().filterNot { it.id == id })

    fun clear() = write(emptyList())

    /** Writes a temporary file first, so a crash never leaves half a history. */
    private fun write(entries: List<HistoryEntry>) {
        val tmp = File(file.path + ".tmp")
        tmp.writeText(entries.joinToString("") { "${it.id}\t${escape(it.text)}\n" })
        if (!tmp.renameTo(file)) {
            tmp.copyTo(file, overwrite = true)
            tmp.delete()
        }
    }

    private fun escape(s: String) = s.replace("\\", "\\\\").replace("\n", "\\n").replace("\r", "\\r")

    private fun unescape(s: String): String {
        val out = StringBuilder(s.length)
        var i = 0
        while (i < s.length) {
            val c = s[i++]
            if (c != '\\' || i >= s.length) {
                out.append(c)
                continue
            }
            out.append(
                when (val next = s[i++]) {
                    'n' -> '\n'
                    'r' -> '\r'
                    else -> next
                },
            )
        }
        return out.toString()
    }
}
