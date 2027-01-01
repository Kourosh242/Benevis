package io.github.kourosh242.benevis.update

import java.io.IOException

/**
 * Asks GitHub whether a newer official release exists. Nothing is downloaded or installed by the
 * app: the user gets the release page in the browser. Network use stays in this package.
 */
object UpdateChecker {

    /**
     * The release list (newest first, drafts excluded by GitHub for anonymous callers). It is used
     * instead of /releases/latest because /latest skips pre-releases and a single page is enough here.
     */
    private const val RELEASES_URL =
        "https://api.github.com/repos/${UpdatePolicy.REPO_OWNER}/${UpdatePolicy.REPO_NAME}/releases?per_page=30"

    private const val MAX_RELEASES_BYTES = 2 * 1024 * 1024

    sealed class Result {
        /** The installed version is the newest official release. */
        data class UpToDate(val version: Version) : Result()
        data class Available(val candidate: UpdatePolicy.Candidate) : Result()
    }

    /** Looks for a newer official release. Blocking: call from a background thread. */
    fun check(installedVersionName: String): Result {
        val candidate = UpdatePolicy.pickLatest(fetchReleases())
            ?: throw UpdateException(UpdateException.Code.NO_RELEASE)
        return if (UpdatePolicy.isNewer(candidate, installedVersionName)) {
            Result.Available(candidate)
        } else {
            Result.UpToDate(candidate.version)
        }
    }

    private fun fetchReleases(): List<UpdatePolicy.RemoteRelease> {
        val conn = try {
            SafeHttp.get(RELEASES_URL, "application/vnd.github+json")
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
}

/** A failure the user can understand. [code] selects the message; the cause is for the log only. */
class UpdateException(val code: UpdateException.Code, cause: Throwable? = null) : Exception(code.name, cause) {
    enum class Code {
        NETWORK,
        BAD_RESPONSE,
        NO_RELEASE,
    }
}
