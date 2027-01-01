package io.github.kourosh242.benevis

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import io.github.kourosh242.benevis.update.UpdateChecker
import io.github.kourosh242.benevis.update.UpdateException
import io.github.kourosh242.benevis.update.UpdatePolicy
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

/**
 * Manual update check. The only screen that uses the internet: it runs only when the user taps.
 * A newer release is opened in the browser; the app never downloads or installs code itself.
 */
class UpdateActivity : BaseActivity() {

    override val headerTitle = R.string.general_update

    // Network work runs off the UI thread; results come back through runOnUiThread.
    private val worker: ExecutorService = Executors.newSingleThreadExecutor()
    private lateinit var updateButton: Button
    private lateinit var updateStatus: TextView
    private var availableUpdate: UpdatePolicy.Candidate? = null
    private var installedVersion: String = ""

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
        updateStatus.text = getString(R.string.update_status_idle, localDigits(installedVersion))
        updateButton.setOnClickListener {
            val candidate = availableUpdate
            if (candidate == null) checkForUpdate() else openReleasePage(candidate)
        }
    }

    override fun onDestroy() {
        worker.shutdownNow()
        super.onDestroy()
    }

    private fun checkForUpdate() {
        updateButton.isEnabled = false
        updateStatus.setText(R.string.update_checking)
        val version = installedVersion
        worker.execute {
            val outcome: Any = try {
                UpdateChecker.check(version)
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
                updateButton.setText(R.string.update_open_page)
            }
            is UpdateChecker.Result.UpToDate -> {
                updateStatus.text = getString(R.string.update_status_uptodate, localDigits(installedVersion))
                updateButton.setText(R.string.update_check)
            }
            is UpdateException -> {
                updateStatus.setText(
                    if (outcome.code == UpdateException.Code.NO_RELEASE) {
                        R.string.update_err_no_release
                    } else {
                        R.string.update_err_network
                    },
                )
                updateButton.setText(R.string.update_check)
            }
        }
    }

    private fun openReleasePage(candidate: UpdatePolicy.Candidate) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(candidate.pageUrl)))
        } catch (e: ActivityNotFoundException) {
            updateStatus.setText(R.string.update_err_no_browser)
        }
    }
}
