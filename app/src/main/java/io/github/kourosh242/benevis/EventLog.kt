package io.github.kourosh242.benevis

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * In-memory, bounded event log shown on the Diagnostics screen.
 *
 * IMPORTANT: never log audio samples or recognized text here. Only
 * lifecycle / state events (timestamps, sizes, durations, error kinds).
 */
object EventLog {
    private const val MAX_ENTRIES = 300
    private val entries = ArrayDeque<String>()
    private val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.US)

    @Synchronized
    fun add(message: String) {
        val stamp = timeFormat.format(Date())
        entries.addLast("[$stamp] $message")
        while (entries.size > MAX_ENTRIES) entries.removeFirst()
    }

    @Synchronized
    fun snapshot(): String = entries.joinToString("\n")

    @Synchronized
    fun clear() = entries.clear()
}
