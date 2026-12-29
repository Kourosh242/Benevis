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
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

class SettingsActivity : AppCompatActivity() {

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
        threadsValue.text = settings.threadCount.toString()
        threadsSeek.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                val value = progress + 1
                threadsValue.text = value.toString()
                if (fromUser) settings.threadCount = value
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) = Unit
            override fun onStopTrackingTouch(seekBar: SeekBar?) = Unit
        })

        val idleSeek = findViewById<SeekBar>(R.id.idleSeek)
        val idleValue = findViewById<TextView>(R.id.idleValue)
        // SeekBar maps 0..10 -> 10..120 seconds in 10s steps.
        idleSeek.progress = ((settings.idleTimeoutSeconds - 10) / 10).coerceIn(0, 10)
        idleValue.text = settings.idleTimeoutSeconds.toString()
        idleSeek.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                val value = 10 + progress * 10
                idleValue.text = value.toString()
                if (fromUser) settings.idleTimeoutSeconds = value
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) = Unit
            override fun onStopTrackingTouch(seekBar: SeekBar?) = Unit
        })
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
        if (Build.VERSION.SDK_INT >= 33 && !hasPermission(Manifest.permission.POST_NOTIFICATIONS)) {
            requestPermissions(Manifest.permission.POST_NOTIFICATIONS)
            return
        }
        settings.recordingPath = 1
        ContextCompat.startForegroundService(this, Intent(this, MicForegroundService::class.java))
        EventLog.add("recording path = 1 (foreground service started from settings)")
    }

    private fun selectPathA() {
        settings.recordingPath = 0
        stopService(Intent(this, MicForegroundService::class.java))
        EventLog.add("recording path = 0")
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
        if (requestCode == REQ_PERMISSION) {
            EventLog.add("settings: permission result received; choose path B again if granted")
        }
    }

    companion object {
        private const val REQ_PERMISSION = 2001
    }
}
