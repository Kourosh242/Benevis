package io.github.kourosh242.benevis.update

import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.security.MessageDigest

/** Reads the public GitHub release list and downloads the matching APK. Network use stays in this package. */
object UpdateChecker {

    /**
     * The release list (newest first, drafts excluded by GitHub for anonymous callers). It is used
     * instead of /releases/latest because /latest skips pre-releases and a single page is enough here.
     */
    private const val RELEASES_URL =
        "https://api.github.com/repos/${UpdatePolicy.REPO_OWNER}/${UpdatePolicy.REPO_NAME}/releases?per_page=30"

    private const val MAX_RELEASES_BYTES = 2 * 1024 * 1024
    private const val MAX_CHECKSUM_BYTES = UpdatePolicy.MAX_CHECKSUM_BYTES
    private const val BUFFER = 64 * 1024

    sealed class Result {
        /** The installed version is the newest official release for this build. */
        data class UpToDate(val version: Version) : Result()
        data class Available(val candidate: UpdatePolicy.Candidate) : Result()
    }

    /** Looks for a newer official release. Blocking: call from a background thread. */
    fun check(variant: String, installedVersionName: String): Result {
        val releases = fetchReleases()
        val candidate = UpdatePolicy.pickLatest(releases, variant)
            ?: throw UpdateException(UpdateException.Code.NO_RELEASE)
        return if (UpdatePolicy.isNewer(candidate, installedVersionName)) {
            Result.Available(candidate)
        } else {
            Result.UpToDate(candidate.version)
        }
    }

    private fun fetchReleases(): List<UpdatePolicy.RemoteRelease> {
        val conn = try {
            SafeHttp.get(RELEASES_URL, "application/vnd.github+json") { UpdatePolicy.isAllowedApiUrl(it) }
        } catch (e: IOException) {
            throw UpdateException(UpdateException.Code.NETWORK, e)
        }
        try {
            val body = SafeHttp.readText(conn, MAX_RELEASES_BYTES)
            return try {
                GithubReleases.parse(body)
            } catch (e: org.json.JSONException) {
                throw UpdateException(UpdateException.Code.BAD_RESPONSE, e)
            }
        } catch (e: IOException) {
            throw UpdateException(UpdateException.Code.NETWORK, e)
        } finally {
            conn.disconnect()
        }
    }

    /**
     * Downloads the APK and its checksum into [dir]. The file is named after the release asset.
     * It is returned only if its SHA-256 matches the checksum file and its size matches the release.
     */
    fun download(candidate: UpdatePolicy.Candidate, dir: File): File {
        val expected = fetchChecksum(candidate)
        dir.mkdirs()
        // Checked first, so a full disk is not reported as a network failure.
        if (dir.usableSpace < candidate.apk.size) throw UpdateException(UpdateException.Code.IO)
        val target = File(dir, candidate.apk.name)
        val partial = File(dir, candidate.apk.name + ".part")
        partial.delete()

        val digest = MessageDigest.getInstance("SHA-256")
        val limit = minOf(UpdatePolicy.MAX_APK_BYTES, candidate.apk.size)
        var total = 0L
        val conn = try {
            SafeHttp.get(candidate.apk.url, "application/octet-stream") { UpdatePolicy.isTrustedReleaseUrl(it) }
        } catch (e: IOException) {
            throw UpdateException(UpdateException.Code.NETWORK, e)
        }
        try {
            if (!UpdatePolicy.declaredLengthAcceptable(conn.contentLengthLong, candidate.apk.size)) {
                throw UpdateException(UpdateException.Code.SIZE)
            }
            total = conn.inputStream.use { input ->
                partial.outputStream().use { out -> copyAndHash(input, out, digest, limit) }
            }
        } catch (e: IOException) {
            partial.delete()
            throw UpdateException(UpdateException.Code.NETWORK, e)
        } catch (e: UpdateException) {
            partial.delete()
            throw e
        } finally {
            conn.disconnect()
        }

        if (total != candidate.apk.size) {
            partial.delete()
            throw UpdateException(UpdateException.Code.SIZE)
        }
        val actual = digest.digest().joinToString("") { "%02x".format(it) }
        if (!UpdatePolicy.digestMatches(expected, actual)) {
            partial.delete()
            throw UpdateException(UpdateException.Code.CHECKSUM)
        }
        target.delete()
        if (!partial.renameTo(target)) {
            partial.delete()
            throw UpdateException(UpdateException.Code.IO)
        }
        return target
    }

    /**
     * Copies [input] to [out] and feeds every byte to [digest]. Stops with a SIZE error as soon as
     * more than [limit] bytes arrive. Returns the number of bytes copied. Pure, so it can be tested.
     */
    internal fun copyAndHash(input: InputStream, out: OutputStream, digest: MessageDigest, limit: Long): Long {
        val buf = ByteArray(BUFFER)
        var total = 0L
        while (true) {
            // Leaving the update screen interrupts the worker: stop using the network.
            if (Thread.currentThread().isInterrupted) throw UpdateException(UpdateException.Code.IO)
            val n = input.read(buf)
            if (n < 0) break
            total += n
            if (total > limit) throw UpdateException(UpdateException.Code.SIZE)
            digest.update(buf, 0, n)
            out.write(buf, 0, n)
        }
        return total
    }

    private fun fetchChecksum(candidate: UpdatePolicy.Candidate): String {
        val conn = try {
            SafeHttp.get(candidate.checksum.url, "text/plain") { UpdatePolicy.isTrustedReleaseUrl(it) }
        } catch (e: IOException) {
            throw UpdateException(UpdateException.Code.NETWORK, e)
        }
        try {
            val text = SafeHttp.readText(conn, MAX_CHECKSUM_BYTES)
            return UpdatePolicy.parseChecksum(text, candidate.apk.name)
                ?: throw UpdateException(UpdateException.Code.CHECKSUM)
        } catch (e: IOException) {
            throw UpdateException(UpdateException.Code.NETWORK, e)
        } finally {
            conn.disconnect()
        }
    }
}

/** A failure the user can understand. [code] selects the message; the cause is for the log only. */
class UpdateException(val code: UpdateException.Code, cause: Throwable? = null) : Exception(code.name, cause) {
    enum class Code {
        NETWORK,
        BAD_RESPONSE,
        NO_RELEASE,
        CHECKSUM,
        SIZE,
        IO,
        NOT_THIS_APP,
        VERSION,
        SIGNATURE,
        VARIANT,
        DEBUG_BUILD,
    }
}
