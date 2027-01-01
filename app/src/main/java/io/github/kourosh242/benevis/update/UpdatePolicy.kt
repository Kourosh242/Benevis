package io.github.kourosh242.benevis.update

/**
 * Pure rules for the update check. No Android types, so every rule is tested on the JVM.
 *
 * Only official releases count: a release must be published (not a draft or pre-release) and its
 * tag must be a plain version such as v1.0.1. Preview builds (tags like preview-abc1234) are ignored.
 */
object UpdatePolicy {

    const val REPO_OWNER = "Kourosh242"
    const val REPO_NAME = "Benevis"

    /** Host of the release list request. */
    const val API_HOST = "api.github.com"

    fun isAllowedApiUrl(url: String): Boolean =
        url.startsWith("https://$API_HOST/") && hostOf(url) == API_HOST

    private fun hostOf(url: String): String? {
        val rest = url.substringAfter("://", missingDelimiterValue = "")
        if (rest.isEmpty()) return null
        val authority = rest.substringBefore('/').substringBefore('?').substringBefore('#')
        val host = authority.substringAfterLast('@').substringBefore(':')
        return host.lowercase().ifEmpty { null }
    }

    /** One release as GitHub reports it, reduced to the fields the check needs. */
    data class RemoteRelease(val tag: String, val draft: Boolean, val prerelease: Boolean)

    /** The newest official release. */
    data class Candidate(val tag: String, val version: Version) {
        /** Built from this repository's fixed address and a validated tag, never from a server URL. */
        val pageUrl: String
            get() = "https://github.com/$REPO_OWNER/$REPO_NAME/releases/tag/$tag"
    }

    fun pickLatest(releases: List<RemoteRelease>): Candidate? =
        releases
            .asSequence()
            .filter { !it.draft && !it.prerelease }
            .mapNotNull { release ->
                val tag = release.tag.trim()
                Version.parse(tag)?.let { Candidate(tag, it) }
            }
            .maxByOrNull { it.version }

    /** True only when the candidate is strictly newer than the installed version name. */
    fun isNewer(candidate: Candidate, installedVersionName: String): Boolean {
        val installed = Version.parse(installedVersionName) ?: return false
        return candidate.version > installed
    }
}

/** A plain version x.y.z. A leading "v" is accepted, so tag v0.0.2 reads as 0.0.2. */
data class Version(val major: Int, val minor: Int, val patch: Int) : Comparable<Version> {

    override fun compareTo(other: Version): Int =
        compareValuesBy(this, other, Version::major, Version::minor, Version::patch)

    override fun toString(): String = "$major.$minor.$patch"

    companion object {
        private val PATTERN = Regex("v?(0|[1-9][0-9]{0,4})\\.(0|[1-9][0-9]{0,4})\\.(0|[1-9][0-9]{0,4})")

        fun parse(text: String): Version? {
            val m = PATTERN.matchEntire(text.trim()) ?: return null
            return Version(m.groupValues[1].toInt(), m.groupValues[2].toInt(), m.groupValues[3].toInt())
        }
    }
}
