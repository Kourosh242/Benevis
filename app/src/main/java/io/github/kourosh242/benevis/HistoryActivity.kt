package io.github.kourosh242.benevis

import android.app.AlertDialog
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.Switch

/** All saved dictations: copy, delete one, delete all, or stop saving. */
class HistoryActivity : BaseActivity() {

    override val headerTitle = R.string.history_title

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_history)
        val settings = Settings(this)

        findViewById<Switch>(R.id.historySwitch).apply {
            isChecked = settings.historyEnabled
            setOnCheckedChangeListener { _, checked -> settings.historyEnabled = checked }
        }
        findViewById<Button>(R.id.clearButton).setOnClickListener {
            AlertDialog.Builder(this)
                .setMessage(R.string.history_clear_confirm)
                .setPositiveButton(R.string.history_clear) { _, _ ->
                    History.store(this).clear()
                    render()
                }
                .setNegativeButton(R.string.cancel, null)
                .show()
        }
    }

    override fun onResume() {
        super.onResume()
        History.onChanged = ::render
        render()
    }

    override fun onPause() {
        History.onChanged = null
        super.onPause()
    }

    private fun render() {
        val entries = History.store(this).all()
        showHistory(findViewById<LinearLayout>(R.id.historyList), entries) { entry ->
            History.store(this).remove(entry.id)
            render()
        }
        findViewById<View>(R.id.historyEmpty).visibility = if (entries.isEmpty()) View.VISIBLE else View.GONE
        findViewById<View>(R.id.clearButton).visibility = if (entries.isEmpty()) View.GONE else View.VISIBLE
    }
}
