package io.github.kourosh242.benevis

import android.content.Context
import androidx.appcompat.app.AlertDialog
import java.io.File

/**
 * The user's explicit agreement to Benevis using the accessibility API (prominent disclosure and
 * consent, as Google Play requires of apps that are not accessibility tools). Kept out of backups,
 * so a new phone asks again.
 */
object AccessibilityConsent {

    private fun marker(context: Context) = File(context.noBackupFilesDir, "accessibility_consent")

    fun isGiven(context: Context): Boolean = marker(context).exists()

    /** Shows the disclosure. Only the accept button records consent; back and outside taps do nothing. */
    fun ask(context: Context, onAccepted: () -> Unit) {
        AlertDialog.Builder(context)
            .setTitle(R.string.consent_title)
            .setMessage(R.string.consent_body)
            .setCancelable(false)
            .setPositiveButton(R.string.consent_accept) { _, _ ->
                marker(context).createNewFile()
                onAccepted()
            }
            .setNegativeButton(R.string.consent_decline, null)
            .show()
    }
}
