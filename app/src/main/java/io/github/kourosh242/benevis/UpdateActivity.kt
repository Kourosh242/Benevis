package io.github.kourosh242.benevis

import android.content.pm.ApplicationInfo
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import io.github.kourosh242.benevis.update.UpdateChecker
import io.github.kourosh242.benevis.update.UpdateException
import io.github.kourosh242.benevis.update.UpdateInstaller
import io.github.kourosh242.benevis.update.UpdatePolicy
import java.io.File
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

/**
 * Manual update check. The only screen that uses the internet: it runs only when the user taps.
 * Downloads are verified (SHA-256, package, version, signature, ABI) before the system installer opens.
 */
class UpdateActivity : BaseActivity() {

    override val headerTitle = R.string.general_update

    // Network work runs off the UI thread; results come back through runOnUiThread.
    private val worker: ExecutorService = Executors.newSingleThreadExecutor()
    private lateinit var updateButton: Button
    private lateinit var updateStatus: TextView
    private var availableUpdate: UpdatePolicy.Candidate? = null
    private var installedVersion: String = ""
    /** A verified APK waiting for the user to allow installs from Benevis. */
    private var waitingForInstallPermission: File? = null
    private var inForeground = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_update)
        updateButton = findViewById(R.id.updateButton)
        updateStatus = findViewById(R.id.updateStatus)
        updateButton.emphasize(true)
        installedVersion = try {
            packageManager.getPackageInfo(packageName, 0).versionName ?: ""
        } catch (e: android.content.pm.PackageManager.NameNotFoundException) {
            ""
        }
        showIdleStatus()
    }

    override fun onResume() {
        super.onResume()
        inForeground = true
        // A download that ended in the background, or a return from the "allow installs" page.
        val waiting = waitingForInstallPermission ?: return
        if (waiting.exists()) {
            onVerified(waiting)
        } else {
            // A newer check replaced the file; the user starts again from the button.
            waitingForInstallPermission = null
            showIdleStatus()
        }
    }

    override fun onPause() {
        inForeground = false
        super.onPause()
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
                val result = UpdateChecker.check(variant, version)
                // A test build has another package name and key: refuse before a long download.
                val debuggable = app.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0
                if (debuggable && result is UpdateChecker.Result.Available) {
                    throw UpdateException(UpdateException.Code.DEBUG_BUILD)
                }
                result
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
            }
            is UpdateChecker.Result.UpToDate -> {
                availableUpdate = null
                updateStatus.text = getString(R.string.update_status_uptodate, localDigits(installedVersion))
                updateButton.text = getString(R.string.update_check)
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
        // Android blocks starting the installer from the background: wait for onResume.
        if (!inForeground) {
            waitingForInstallPermission = apk
            return
        }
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
            UpdateException.Code.DEBUG_BUILD -> R.string.update_err_debug_build
        }
        updateStatus.setText(message)
        // Back to a fresh check: the next tap must not reuse a failed download.
        availableUpdate = null
        updateButton.text = getString(R.string.update_check)
        updateButton.isEnabled = true
    }
}
