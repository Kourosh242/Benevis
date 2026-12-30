package io.github.kourosh242.benevis

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.Button
import android.widget.TextView
import androidx.core.content.ContextCompat

class MainActivity : BaseActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        findViewById<Button>(R.id.onboardingButton).setOnClickListener {
            startActivity(Intent(this, OnboardingActivity::class.java))
        }
        findViewById<TextView>(R.id.setupRow).setOnClickListener {
            startActivity(Intent(this, OnboardingActivity::class.java))
        }
        findViewById<TextView>(R.id.settingsButton).setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }
        findViewById<TextView>(R.id.diagnosticsButton).setOnClickListener {
            startActivity(Intent(this, DiagnosticsActivity::class.java))
        }
        findViewById<TextView>(R.id.aboutButton).setOnClickListener {
            startActivity(Intent(this, AboutActivity::class.java))
        }
        findViewById<InkStrokeView>(R.id.heroInk).showSample()
        findViewById<Button>(R.id.allHistoryButton).setOnClickListener {
            startActivity(Intent(this, HistoryActivity::class.java))
        }
        updateStatus()
    }

    override fun onResume() {
        super.onResume()
        updateStatus()
        History.onChanged = ::showRecent
        showRecent()
        // Opening the app is enough to bring a selected path B back.
        if (Settings(this).recordingPath == 1 && !MicForegroundService.isRunning &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        ) {
            ContextCompat.startForegroundService(this, Intent(this, MicForegroundService::class.java))
        }
    }

    override fun onPause() {
        History.onChanged = null
        super.onPause()
    }

    private fun showRecent() {
        val entries = History.store(this).all()
        showHistory(findViewById<LinearLayout>(R.id.historyList), entries.take(3))
        findViewById<View>(R.id.historyEmpty).visibility = if (entries.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun updateStatus() {
        val status = findViewById<TextView>(R.id.status)
        val enabled = BenevisAccessibilityService.isEnabled(this)
        status.setText(
            if (enabled) R.string.main_status_on else R.string.main_status_off
        )
        findViewById<ImageView>(R.id.statusDot)
            .setImageResource(if (enabled) R.drawable.ic_nib else R.drawable.ic_nib_off)
        findViewById<View>(R.id.onboardingButton).visibility = if (enabled) View.GONE else View.VISIBLE
        // A page to try dictation on, right here, once the service runs.
        findViewById<View>(R.id.practiceCard).visibility = if (enabled) View.VISIBLE else View.GONE
    }
}
