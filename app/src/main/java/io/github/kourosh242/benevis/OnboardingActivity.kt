package io.github.kourosh242.benevis

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.view.View
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.TextView
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

class OnboardingActivity : BaseActivity() {

    override val headerTitle = R.string.onboarding_title

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_onboarding)

        findViewById<Button>(R.id.step1Button).setOnClickListener {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.RECORD_AUDIO),
                REQ_MIC,
            )
        }
        findViewById<Button>(R.id.step2Button).setOnClickListener {
            if (AccessibilityConsent.isGiven(this)) {
                openAccessibilitySettings()
            } else {
                AccessibilityConsent.ask(this) {
                    updateStatuses()
                    if (!BenevisAccessibilityService.isEnabled(this)) openAccessibilitySettings()
                }
            }
        }
        findViewById<Button>(R.id.step3Button).setOnClickListener {
            // Restricted settings are only reachable from the app's own details page.
            startActivity(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName"))
            )
        }
        findViewById<Button>(R.id.step4Button).setOnClickListener {
            try {
                startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
            } catch (e: Exception) {
                startActivity(
                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName"))
                )
            }
        }
        findViewById<Button>(R.id.doneButton).setOnClickListener { finish() }

        // Steps that do not apply to this phone are not shown.
        findViewById<View>(R.id.card3).visibility = if (Build.VERSION.SDK_INT >= 33) View.VISIBLE else View.GONE
        findViewById<View>(R.id.card4).visibility =
            if (Build.MANUFACTURER.equals("samsung", ignoreCase = true)) View.VISIBLE else View.GONE

        updateStatuses()
    }

    override fun onResume() {
        super.onResume()
        updateStatuses()
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray,
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode != REQ_MIC) return
        updateStatuses()
        // Denied for good: Android shows no dialog any more, so open the app's settings.
        if (grantResults.firstOrNull() == PackageManager.PERMISSION_DENIED &&
            !ActivityCompat.shouldShowRequestPermissionRationale(this, Manifest.permission.RECORD_AUDIO)
        ) {
            startActivity(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName"))
            )
        }
    }

    private fun openAccessibilitySettings() {
        startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
    }

    private fun updateStatuses() {
        val micGranted = ContextCompat.checkSelfPermission(
            this, Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        val a11yEnabled = BenevisAccessibilityService.isEnabled(this) && AccessibilityConsent.isGiven(this)
        showStep(R.id.step1Status, R.id.step1Dot, micGranted)
        showStep(R.id.step2Status, R.id.step2Dot, a11yEnabled)

        // Exactly one primary button: the next thing to do.
        findViewById<Button>(R.id.step1Button).emphasize(!micGranted)
        findViewById<Button>(R.id.step2Button).emphasize(micGranted && !a11yEnabled)
        findViewById<Button>(R.id.doneButton).emphasize(micGranted && a11yEnabled)
        val done = listOf(micGranted, a11yEnabled).count { it }
        findViewById<TextView>(R.id.progressText).text =
            getString(R.string.onboarding_progress, localDigits(done.toString()), localDigits("2"))
    }

    private fun showStep(statusId: Int, dotId: Int, done: Boolean) {
        findViewById<TextView>(statusId)
            .setText(if (done) R.string.onboarding_granted else R.string.onboarding_pending)
        findViewById<View>(dotId).setBackgroundResource(if (done) R.drawable.bg_dot_on else R.drawable.bg_dot_off)
    }

    companion object {
        private const val REQ_MIC = 1001
    }
}
