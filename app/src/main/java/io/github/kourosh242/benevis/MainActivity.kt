package io.github.kourosh242.benevis

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : BaseActivity() {

    private val themeButtons by lazy {
        listOf(
            findViewById<ImageButton>(R.id.themeDark) to AppTheme.DARK,
            findViewById<ImageButton>(R.id.themeLight) to AppTheme.LIGHT,
            findViewById<ImageButton>(R.id.themeSystem) to AppTheme.SYSTEM,
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        findViewById<View>(R.id.generalRow).setOnClickListener {
            startActivity(Intent(this, GeneralSettingsActivity::class.java))
        }
        findViewById<Button>(R.id.allHistoryButton).setOnClickListener {
            startActivity(Intent(this, HistoryActivity::class.java))
        }
        val settings = Settings(this)
        for ((button, mode) in themeButtons) {
            button.setOnClickListener {
                if (settings.themeMode != mode) {
                    settings.themeMode = mode
                    // Applying the mode recreates this activity, which redraws the switch.
                    AppTheme.apply(mode)
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        MicForegroundService.startIfSelected(this)
        updateThemeSwitch()
        updateServiceStatus()
        History.onChanged = ::showRecent
        showRecent()
    }

    override fun onPause() {
        History.onChanged = null
        super.onPause()
    }

    private fun updateThemeSwitch() {
        val current = Settings(this).themeMode
        for ((button, mode) in themeButtons) button.isSelected = mode == current
    }

    private fun showRecent() {
        val entries = History.store(this).all()
        showHistory(findViewById<LinearLayout>(R.id.historyList), entries.take(3))
        findViewById<View>(R.id.historyEmpty).visibility = if (entries.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun updateServiceStatus() {
        val serviceOn = BenevisAccessibilityService.isEnabled(this)
        val consent = AccessibilityConsent.isGiven(this)
        val enabled = serviceOn && consent
        findViewById<TextView>(R.id.serviceStatus).setText(
            when {
                enabled -> R.string.general_service_on
                serviceOn -> R.string.general_consent_needed
                else -> R.string.general_service_off
            },
        )
        findViewById<View>(R.id.serviceDot).setBackgroundResource(
            if (enabled) R.drawable.bg_dot_on else R.drawable.bg_dot_off,
        )
    }
}
