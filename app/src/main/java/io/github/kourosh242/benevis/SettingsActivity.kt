package io.github.kourosh242.benevis

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Button
import android.widget.RadioGroup
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import io.github.kourosh242.benevis.update.UpdateChecker
import io.github.kourosh242.benevis.update.UpdateException
import io.github.kourosh242.benevis.update.UpdateInstaller
import io.github.kourosh242.benevis.update.UpdatePolicy
import java.io.File
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

class SettingsActivity : BaseActivity() {

    override val headerTitle = R.string.settings_title

    private lateinit var settings: Settings
    private lateinit var pathGroup: RadioGroup

    // Update check runs off the UI thread; results come back through runOnUiThread.
    private val worker: ExecutorService = Executors.newSingleThreadExecutor()
    private lateinit var updateButton: Button
    private lateinit var updateStatus: TextView
    private var availableUpdate: UpdatePolicy.Candidate? = null
    private var installedVersion: String = ""
    /** A verified APK waiting for the user to allow installs from Benevis. */
    private var waitingForInstallPermission: File? = null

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

        updateButton = findViewById(R.id.updateButton)
        updateStatus = findViewById(R.id.updateStatus)
        updateButton.emphasize(true)
        installedVersion = try {
            packageManager.getPackageInfo(packageName, 0).versionName ?: ""
        } catch (e: android.content.pm.PackageManager.NameNotFoundException) {
            ""
        }
        showIdleStatus()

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
        // The user may come back from the "allow installs" page with permission granted.
        val waiting = waitingForInstallPermission
        if (waiting != null) {
            if (!waiting.exists()) {
                // A newer check replaced the file; the user starts again from the button.
                waitingForInstallPermission = null
                showIdleStatus()
            } else if (UpdateInstaller.canInstall(this)) {
                startInstaller(waiting)
            }
        }
        // Path B stays selected across restarts but its service does not survive them.
        if (settings.recordingPath == 1 && !MicForegroundService.isRunning &&
            hasPermission(Manifest.permission.RECORD_AUDIO)
        ) {
            ContextCompat.startForegroundService(this, Intent(this, MicForegroundService::class.java))
        }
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
        EventLog.add("recording path = 1 (foreground service started from settings)")
        // Optional: the service runs without it, only its notification stays hidden.
        if (Build.VERSION.SDK_INT >= 33 && !hasPermission(Manifest.permission.POST_NOTIFICATIONS)) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.POST_NOTIFICATIONS), REQ_PERMISSION)
        }
    }

    private fun selectPathA() {
        settings.recordingPath = 0
        stopService(Intent(this, MicForegroundService::class.java))
        EventLog.add("recording path = 0")
    }

    override fun onDestroy() {
        worker.shutdownNow()
        super.onDestroy()
    }

    private fun showIdleStatus() {
        updateStatus.text = getString(R.string.update_status_idle, localDigits(installedVersion))
        updateButton.text = getString(R.string.update_check)
        updateButton.isEnabled = true
        updateButton.setOnClickListener { onUpdateClicked() }
    }

    private fun onUpdateClicked() {
        val candidate = availableUpdate
        if (candidate == null) checkForUpdate() else downloadAndInstall(candidate)
    }

    private fun checkForUpdate() {
        updateButton.isEnabled = false
        updateStatus.setText(R.string.update_checking)
        val app = applicationContext
        val version = installedVersion
        worker.execute {
            val outcome: Any = try {
                val variant = UpdateInstaller.installedVariant(app)
                    ?: throw UpdateException(UpdateException.Code.VARIANT)
                UpdateChecker.check(variant, version)
            } catch (e: UpdateException) {
                e
            } catch (e: Exception) {
                UpdateException(UpdateException.Code.NETWORK, e)
            }
            runOnUiThread { if (!isDestroyed) showCheckResult(outcome) }
        }
    }

    private fun showCheckResult(outcome: Any) {
        updateButton.isEnabled = true
        when (outcome) {
            is UpdateChecker.Result.Available -> {
                availableUpdate = outcome.candidate
                updateStatus.text = getString(
                    R.string.update_status_available,
                    localDigits(outcome.candidate.version.toString()),
                )
                updateButton.text = getString(R.string.update_install)
                EventLog.add("update: version ${outcome.candidate.version} available")
            }
            is UpdateChecker.Result.UpToDate -> {
                availableUpdate = null
                updateStatus.text = getString(R.string.update_status_uptodate, localDigits(installedVersion))
                updateButton.text = getString(R.string.update_check)
                EventLog.add("update: up to date")
            }
            is UpdateException -> {
                availableUpdate = null
                showError(outcome)
            }
        }
    }

    private fun downloadAndInstall(candidate: UpdatePolicy.Candidate) {
        updateButton.isEnabled = false
        updateStatus.setText(R.string.update_status_downloading)
        val app = applicationContext
        worker.execute {
            val outcome: Any = try {
                val variant = UpdateInstaller.installedVariant(app)
                    ?: throw UpdateException(UpdateException.Code.VARIANT)
                val dir = UpdateInstaller.updatesDir(app)
                UpdateInstaller.clearDownloads(app)
                val apk = UpdateChecker.download(candidate, dir)
                try {
                    UpdateInstaller.verify(app, apk, variant)
                } catch (e: UpdateException) {
                    apk.delete()
                    throw e
                }
                apk
            } catch (e: UpdateException) {
                e
            } catch (e: Exception) {
                UpdateException(UpdateException.Code.IO, e)
            }
            runOnUiThread {
                if (!isDestroyed) {
                    if (outcome is File) onVerified(outcome) else showError(outcome as UpdateException)
                }
            }
        }
    }

    private fun onVerified(apk: File) {
        EventLog.add("update: APK verified, starting installer")
        if (UpdateInstaller.canInstall(this)) {
            startInstaller(apk)
        } else {
            waitingForInstallPermission = apk
            updateStatus.setText(R.string.update_status_permission)
            updateButton.text = getString(R.string.update_allow_install)
            updateButton.isEnabled = true
            updateButton.setOnClickListener {
                startActivity(UpdateInstaller.permissionIntent(this))
            }
        }
    }

    private fun startInstaller(apk: File) {
        waitingForInstallPermission = null
        availableUpdate = null
        showIdleStatus()
        updateStatus.setText(R.string.update_status_installer)
        startActivity(UpdateInstaller.installIntent(this, apk))
    }

    private fun showError(e: UpdateException) {
        EventLog.add("update: failed (${e.code})")
        val message = when (e.code) {
            UpdateException.Code.NETWORK, UpdateException.Code.BAD_RESPONSE -> R.string.update_err_network
            UpdateException.Code.NO_RELEASE -> R.string.update_err_no_release
            UpdateException.Code.CHECKSUM -> R.string.update_err_checksum
            UpdateException.Code.SIZE -> R.string.update_err_size
            UpdateException.Code.NOT_THIS_APP -> R.string.update_err_not_this_app
            UpdateException.Code.VERSION -> R.string.update_err_version
            UpdateException.Code.SIGNATURE -> R.string.update_err_signature
            UpdateException.Code.VARIANT -> R.string.update_err_variant
            UpdateException.Code.IO -> R.string.update_err_generic
        }
        updateStatus.setText(message)
        // Back to a fresh check: the next tap must not reuse a failed download.
        availableUpdate = null
        updateButton.text = getString(R.string.update_check)
        updateButton.isEnabled = true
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
