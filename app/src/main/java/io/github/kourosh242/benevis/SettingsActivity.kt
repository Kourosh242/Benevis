package io.github.kourosh242.benevis

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.RadioGroup
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

class SettingsActivity : BaseActivity() {

    override val headerTitle = R.string.settings_title

    private lateinit var settings: Settings
    private lateinit var pathGroup: RadioGroup


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)
        settings = Settings(this)

        pathGroup = findViewById(R.id.recordingPathGroup)
        pathGroup.check(
            if (settings.recordingPath == 1) R.id.pathB else R.id.pathA
        )
        pathGroup.setOnCheckedChangeListener { _, checkedId ->
            if (checkedId == R.id.pathB) selectPathB() else selectPathA()
        }

        val threadsSeek = findViewById<SeekBar>(R.id.threadsSeek)
        val threadsValue = findViewById<TextView>(R.id.threadsValue)
        threadsSeek.progress = (settings.threadCount - 1).coerceIn(0, 6)
        threadsValue.text = localDigits(settings.threadCount.toString())
        threadsSeek.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                val value = progress + 1
                threadsValue.text = localDigits(value.toString())
                if (fromUser) settings.threadCount = value
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) = Unit
            override fun onStopTrackingTouch(seekBar: SeekBar?) {
                // A loaded model keeps its old thread count until it is released.
                Recognition.releaseIfIdle()
            }
        })

        val idleSeek = findViewById<SeekBar>(R.id.idleSeek)
        val idleValue = findViewById<TextView>(R.id.idleValue)
        // SeekBar maps 0..11 -> 10..120 seconds in 10s steps.
        idleSeek.progress = ((settings.idleTimeoutSeconds - 10) / 10).coerceIn(0, 11)
        idleValue.text = localDigits(settings.idleTimeoutSeconds.toString())
        idleSeek.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                val value = 10 + progress * 10
                idleValue.text = localDigits(value.toString())
                if (fromUser) settings.idleTimeoutSeconds = value
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) = Unit
            override fun onStopTrackingTouch(seekBar: SeekBar?) = Unit
        })
    }

    override fun onResume() {
        super.onResume()
        MicForegroundService.startIfSelected(this)
    }

    /**
     * Path B needs a foreground service started while this screen is visible, so the
     * service is started here, not from the bubble.
     */
    private fun selectPathB() {
        if (!hasPermission(Manifest.permission.RECORD_AUDIO)) {
            requestPermissions(Manifest.permission.RECORD_AUDIO)
            return
        }
        settings.recordingPath = 1
        ContextCompat.startForegroundService(this, Intent(this, MicForegroundService::class.java))
        // Optional: the service runs without it, only its notification stays hidden.
        if (Build.VERSION.SDK_INT >= 33 && !hasPermission(Manifest.permission.POST_NOTIFICATIONS)) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.POST_NOTIFICATIONS), REQ_PERMISSION)
        }
    }

    private fun selectPathA() {
        settings.recordingPath = 0
        stopService(Intent(this, MicForegroundService::class.java))
    }

    private fun hasPermission(permission: String): Boolean =
        ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED

    private fun requestPermissions(permission: String) {
        // Keep path A selected until the permission is granted; the user then picks path B again.
        pathGroup.check(R.id.pathA)
        ActivityCompat.requestPermissions(this, arrayOf(permission), REQ_PERMISSION)
        Toast.makeText(this, R.string.settings_path_b_permission, Toast.LENGTH_LONG).show()
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray,
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        // Denied for good: Android shows no dialog any more, so open the app's settings.
        if (requestCode == REQ_PERMISSION &&
            permissions.firstOrNull() == Manifest.permission.RECORD_AUDIO &&
            grantResults.firstOrNull() == PackageManager.PERMISSION_DENIED &&
            !ActivityCompat.shouldShowRequestPermissionRationale(this, Manifest.permission.RECORD_AUDIO)
        ) {
            startActivity(
                Intent(
                    android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    android.net.Uri.parse("package:$packageName"),
                ),
            )
        }
    }

    companion object {
        private const val REQ_PERMISSION = 2001
    }
}
