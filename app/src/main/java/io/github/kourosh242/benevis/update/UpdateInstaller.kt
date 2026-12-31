package io.github.kourosh242.benevis.update

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import java.io.File
import java.util.zip.ZipFile

/**
 * Checks a downloaded APK against the installed app, then hands it to the system installer.
 * The system installer still asks the user to confirm; this code never installs silently.
 */
object UpdateInstaller {

    private const val AUTHORITY_SUFFIX = ".updates"

    /** Folder for downloaded APKs. Under cacheDir, so it is exposed only through [FileProvider]. */
    fun updatesDir(context: Context): File = File(context.cacheDir, "updates")

    /** Deletes older downloads. Called before each check, so at most one APK is kept. */
    fun clearDownloads(context: Context) {
        updatesDir(context).listFiles()?.forEach { it.delete() }
    }

    /**
     * Throws [UpdateException] unless [apk] is the same app, a newer version, signed with the same
     * certificate, and built for the same ABI variant as the installed app.
     */
    @Suppress("DEPRECATION")
    fun verify(context: Context, apk: File, expectedVariant: String) {
        val pm = context.packageManager
        val installed = pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
        // Some Android versions (10 and 13 among them) read an APK file's certificates only when
        // the old GET_SIGNATURES flag is set too. Without it every update is refused.
        val archive = pm.getPackageArchiveInfo(
            apk.absolutePath,
            PackageManager.GET_SIGNING_CERTIFICATES or PackageManager.GET_SIGNATURES,
        )
            ?: throw UpdateException(UpdateException.Code.BAD_RESPONSE)

        val reason = UpdatePolicy.rejectReason(
            installed = facts(installed, variant = null),
            downloaded = facts(archive, UpdatePolicy.variantOf(zipEntries(apk))),
            expectedVariant = expectedVariant,
        )
        if (reason != null) throw UpdateException(reason)
    }

    /** The ABI variant of the installed app, read from its own APK. Null if unknown. */
    fun installedVariant(context: Context): String? =
        try {
            ZipFile(context.applicationInfo.sourceDir).use { zip ->
                UpdatePolicy.variantOf(zip.entries().asSequence().map { it.name }.toList())
            }
        } catch (e: java.io.IOException) {
            null
        }

    /** Whether the user has allowed this app to install packages (Android 8+). */
    fun canInstall(context: Context): Boolean = context.packageManager.canRequestPackageInstalls()

    /** Settings page where the user allows Benevis to install APKs. */
    fun permissionIntent(context: Context): Intent =
        Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}"))

    /** Intent that opens the system installer for the verified [apk]. */
    fun installIntent(context: Context, apk: File): Intent {
        val uri = FileProvider.getUriForFile(context, context.packageName + AUTHORITY_SUFFIX, apk)
        return Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, "application/vnd.android.package-archive")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    @Suppress("DEPRECATION")
    private fun facts(info: PackageInfo, variant: String?): UpdatePolicy.ApkFacts {
        val signers = info.signingInfo?.apkContentsSigners.orEmpty()
        return UpdatePolicy.ApkFacts(
            packageName = info.packageName,
            versionCode = info.longVersionCode,
            certificates = signers.map { s -> s.toByteArray().joinToString("") { "%02x".format(it) } },
            variant = variant,
        )
    }

    private fun zipEntries(apk: File): List<String> =
        ZipFile(apk).use { zip -> zip.entries().asSequence().map { it.name }.toList() }
}
