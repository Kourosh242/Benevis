package io.github.kourosh242.benevis

import android.app.ActivityManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

/**
 * Diagnostics screen. Must work WITHOUT loading the speech model:
 * device/ABI/RAM info, bubble test, microphone level (paths A and B),
 * fixed-sentence insertion, and the event log.
 */
class DiagnosticsActivity : AppCompatActivity() {

    private lateinit var logView: EditText
    private lateinit var micLevelBar: ProgressBar

    override fun onResume() {
        super.onResume()
        showModelTimes()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_diagnostics)

        logView = findViewById(R.id.logView)
        micLevelBar = findViewById(R.id.micLevelBar)

        showDeviceInfo()

        findViewById<Button>(R.id.testBubbleButton).setOnClickListener {
            EventLog.add("diagnostics: bubble test requested")
            BenevisAccessibilityService.requestBubbleTest(this)
            refreshLog()
        }

        findViewById<Button>(R.id.pathAButton).setOnClickListener {
            EventLog.add("diagnostics: mic level via path A")
            startMicLevelTest(pathB = false)
        }
        findViewById<Button>(R.id.pathBButton).setOnClickListener {
            EventLog.add("diagnostics: mic level via path B")
            startMicLevelTest(pathB = true)
        }

        findViewById<Button>(R.id.insertTestButton).setOnClickListener {
            EventLog.add("diagnostics: insert fixed test sentence")
            val sentence = getString(R.string.diagnostics_test_sentence)
            // This screen has focus, so the sentence is armed on the bubble and
            // inserted when tick is pressed in the app in front (e.g. a notes app).
            val ok = BenevisAccessibilityService.armTestInsert(this, sentence)
            if (!ok) {
                Toast.makeText(this, R.string.main_status_off, Toast.LENGTH_SHORT).show()
            }
            refreshLog()
        }

        findViewById<Button>(R.id.copyLogButton).setOnClickListener {
            val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText("benevis-log", EventLog.snapshot()))
            Toast.makeText(this, R.string.diagnostics_log_copied, Toast.LENGTH_SHORT).show()
        }

        refreshLog()
    }

    private fun showDeviceInfo() {
        findViewById<TextView>(R.id.deviceInfo).text =
            getString(R.string.diagnostics_device) + ": " +
                "${Build.MANUFACTURER} ${Build.MODEL} (Android ${Build.VERSION.SDK_INT})"

        val abis = Build.SUPPORTED_ABIS.joinToString(", ")
        findViewById<TextView>(R.id.abiInfo).text =
            getString(R.string.diagnostics_abi) + ": " + abis

        val am = getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        am.getMemoryInfo(memInfo)
        val totalMb = memInfo.totalMem / (1024 * 1024)
        findViewById<TextView>(R.id.ramInfo).text =
            getString(R.string.diagnostics_ram) + ": " + totalMb + " MB"

        showModelTimes()
    }

    private fun showModelTimes() {
        val load = Recognition.lastLoadMs
        val decode = Recognition.lastDecodeMs
        findViewById<TextView>(R.id.modelLoadInfo).text =
            getString(R.string.diagnostics_model_load) + ": " +
                (if (load < 0) getString(R.string.diagnostics_not_loaded) else getString(R.string.diagnostics_ms, load))
        findViewById<TextView>(R.id.decodeInfo).text =
            getString(R.string.diagnostics_decode) + ": " +
                (if (decode < 0) getString(R.string.diagnostics_not_loaded) else getString(R.string.diagnostics_ms, decode))
    }

    private fun startMicLevelTest(pathB: Boolean) {
        // The actual capture runs in MicLevelTester; here we just start it and
        // poll the level. Kept model-free on purpose.
        MicLevelTester.start(this, pathB) { level ->
            runOnUiThread { micLevelBar.progress = (level * 100).toInt() }
        }
        refreshLog()
    }

    private fun refreshLog() {
        logView.setText(EventLog.snapshot())
    }
}
