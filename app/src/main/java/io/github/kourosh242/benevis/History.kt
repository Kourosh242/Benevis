package io.github.kourosh242.benevis

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.text.format.DateUtils
import android.view.View
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import java.io.File
import java.io.IOException

/** The app's history of dictations. Kept on the phone and left out of cloud backups. */
object History {

    /** Set by the screen in front, to redraw when a dictation arrives. Main thread. */
    var onChanged: (() -> Unit)? = null

    fun store(context: Context) = HistoryStore(File(context.noBackupFilesDir, "history.tsv"))

    /** Saves a finished dictation. A storage error must never stop the insertion. */
    fun record(context: Context, text: String) {
        if (!Settings(context).historyEnabled) return
        try {
            store(context).add(text, System.currentTimeMillis())
        } catch (e: IOException) {
            EventLog.add("history: could not save")
            return
        }
        onChanged?.invoke()
    }
}

/** Fills [container] with one row per entry. Rows get a delete button when [onDelete] is set. */
fun Activity.showHistory(
    container: LinearLayout,
    entries: List<HistoryEntry>,
    onDelete: ((HistoryEntry) -> Unit)? = null,
) {
    container.removeAllViews()
    for (entry in entries) {
        val row = layoutInflater.inflate(R.layout.row_history, container, false)
        row.findViewById<TextView>(R.id.historyText).apply {
            text = entry.text
            // The short list on the main screen only previews long dictations.
            if (onDelete == null) maxLines = 3
        }
        row.findViewById<TextView>(R.id.historyTime).text = DateUtils.getRelativeTimeSpanString(
            entry.id, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS,
        )
        row.findViewById<ImageButton>(R.id.copyButton).setOnClickListener {
            getSystemService(ClipboardManager::class.java)
                .setPrimaryClip(ClipData.newPlainText("benevis", entry.text))
            // Android 13 and later confirm a copy by themselves.
            if (Build.VERSION.SDK_INT < 33) {
                Toast.makeText(this, R.string.history_copied, Toast.LENGTH_SHORT).show()
            }
        }
        row.findViewById<ImageButton>(R.id.deleteButton).apply {
            visibility = if (onDelete == null) View.GONE else View.VISIBLE
            setOnClickListener { onDelete?.invoke(entry) }
        }
        container.addView(row)
    }
}
