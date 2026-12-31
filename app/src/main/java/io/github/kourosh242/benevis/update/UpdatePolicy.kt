package io.github.kourosh242.benevis.update

/**
 * Pure rules for the in-app update check. No Android types, so every rule is tested on the JVM.
 *
 * Only official releases count: a release must be published (not a draft or pre-release), its tag
 * must be a plain version such as v0.0.2, and it must carry the APK for the same build variant as
 * the installed app, plus its SHA-256 file. Preview builds (tags like preview-abc1234) are ignored.
 */
object UpdatePolicy {

    const val REPO_OWNER = "Kourosh242"
    const val REPO_NAME = "Benevis"

    /** Largest APK the updater will accept. The universal APK is about 115 MB today. */
    const val MAX_APK_BYTES = 200L * 1024 * 1024

    /** Largest SHA-256 file we read. A real one is about 100 bytes. */
    const val MAX_CHECKSUM_BYTES = 1024

    private const val LIB_ARM64 = "lib/arm64-v8a/"
    private const val LIB_ARM32 = "lib/armeabi-v7a/"

    const val VARIANT_UNIVERSAL = "universal"
    const val VARIANT_ARM64 = "arm64-v8a"
    const val VARIANT_ARM32 = "armeabi-v7a"

    /** Prefix of every release asset URL on GitHub for this repository. */
    val RELEASE_DOWNLOAD_PREFIX = "https://github.com/$REPO_OWNER/$REPO_NAME/releases/download/"

    /** Hosts an update download may be sent to (GitHub redirects asset downloads to these). */
    private val DOWNLOAD_HOSTS = setOf(
        "github.com",
        "objects.githubusercontent.com",
        "release-assets.githubusercontent.com",
        "github-releases.githubusercontent.com",
    )

    /** Host of the release list request. */
    const val API_HOST = "api.github.com"

    /**
     * Which build the installed app is: a universal APK carries both native library folders, a
     * per-ABI APK carries one. Returns null if the entries show no native library at all.
     */
    fun variantOf(entryNames: Collection<String>): String? {
        val has64 = entryNames.any { it.startsWith(LIB_ARM64) }
        val has32 = entryNames.any { it.startsWith(LIB_ARM32) }
        return when {
            has64 && has32 -> VARIANT_UNIVERSAL
            has64 -> VARIANT_ARM64
            has32 -> VARIANT_ARM32
            else -> null
        }
    }

    /** The release asset that holds the APK for [variant], e.g. benevis-release-arm64-v8a.apk. */
    fun apkName(variant: String): String = "benevis-release-$variant.apk"

    fun checksumName(variant: String): String = apkName(variant) + ".sha256"

    fun isKnownVariant(variant: String): Boolean =
        variant == VARIANT_UNIVERSAL || variant == VARIANT_ARM64 || variant == VARIANT_ARM32

    /** Only the GitHub release download URLs of this repository are trusted for the first request. */
    fun isTrustedReleaseUrl(url: String): Boolean = url.startsWith(RELEASE_DOWNLOAD_PREFIX)

    /** Allowed redirect target: https and one of the GitHub download hosts. */
    fun isAllowedRedirect(url: String): Boolean {
        val host = hostOf(url) ?: return false
        return url.startsWith("https://") && host in DOWNLOAD_HOSTS
    }

    fun isAllowedApiUrl(url: String): Boolean =
        url.startsWith("https://$API_HOST/") && hostOf(url) == API_HOST

    private fun hostOf(url: String): String? {
        val rest = url.substringAfter("://", missingDelimiterValue = "")
        if (rest.isEmpty()) return null
        val authority = rest.substringBefore('/').substringBefore('?').substringBefore('#')
        val host = authority.substringAfterLast('@').substringBefore(':')
        return host.lowercase().ifEmpty { null }
    }

    /**
     * Reads a checksum file in the format of `sha256sum` ("<hex>  <name>") or a bare hex digest.
     * If a name is present it must be [fileName]. Returns the lowercase digest or null.
     */
    fun parseChecksum(text: String, fileName: String): String? {
        val line = text.lineSequence().map { it.trim() }.firstOrNull { it.isNotEmpty() } ?: return null
        val parts = line.split(Regex("\\s+"), limit = 2)
        val digest = parts[0].lowercase()
        if (!Regex("[0-9a-f]{64}").matches(digest)) return null
        if (parts.size == 2) {
            val name = parts[1].removePrefix("*")
            if (name != fileName) return null
        }
        return digest
    }

    /** One release as GitHub reports it, reduced to the fields the updater needs. */
    data class RemoteAsset(val name: String, val url: String, val size: Long)

    data class RemoteRelease(
        val tag: String,
        val draft: Boolean,
        val prerelease: Boolean,
        val assets: List<RemoteAsset>,
    )

    /** The newest usable official release for [variant], or null. */
    data class Candidate(
        val tag: String,
        val version: Version,
        val apk: RemoteAsset,
        val checksum: RemoteAsset,
    )

    /**
     * Picks the highest version among the releases that are official, have a plain version tag,
     * and carry this variant's APK and checksum with trusted URLs and a sane size.
     */
    fun pickLatest(releases: List<RemoteRelease>, variant: String): Candidate? {
        if (!isKnownVariant(variant)) return null
        val apkFile = apkName(variant)
        val sumFile = checksumName(variant)
        return releases
            .asSequence()
            .filter { !it.draft && !it.prerelease }
            .mapNotNull { release ->
                val version = Version.parse(release.tag) ?: return@mapNotNull null
                val apk = release.assets.firstOrNull { it.name == apkFile } ?: return@mapNotNull null
                val sum = release.assets.firstOrNull { it.name == sumFile } ?: return@mapNotNull null
                if (!isTrustedReleaseUrl(apk.url) || !isTrustedReleaseUrl(sum.url)) return@mapNotNull null
                if (apk.size <= 0 || apk.size > MAX_APK_BYTES) return@mapNotNull null
                Candidate(release.tag, version, apk, sum)
            }
            .maxByOrNull { it.version }
    }

    /**
     * Facts read from an APK, kept free of Android types so the decision can be tested.
     * [certificates] are hex-encoded signing certificates.
     */
    data class ApkFacts(
        val packageName: String,
        val versionCode: Long,
        val certificates: List<String>,
        val variant: String?,
    )

    /**
     * The security decision for a downloaded APK. Returns the reason to refuse it, or null when it
     * may be handed to the system installer. The system installer still asks the user to confirm.
     */
    fun rejectReason(
        installed: ApkFacts,
        downloaded: ApkFacts,
        expectedVariant: String,
    ): UpdateException.Code? {
        if (downloaded.packageName != installed.packageName) return UpdateException.Code.NOT_THIS_APP
        if (downloaded.versionCode <= installed.versionCode) return UpdateException.Code.VERSION
        if (downloaded.certificates.isEmpty() || downloaded.certificates != installed.certificates) {
            return UpdateException.Code.SIGNATURE
        }
        if (downloaded.variant != expectedVariant) return UpdateException.Code.VARIANT
        return null
    }

    /** The server may declare a length; if it does, it must match the release. -1 means unknown. */
    fun declaredLengthAcceptable(declared: Long, expected: Long): Boolean =
        declared < 0 || declared == expected

    /** Compares the expected digest with the computed one. Both are hex; case does not matter. */
    fun digestMatches(expected: String?, actualHex: String): Boolean =
        expected != null && expected.isNotEmpty() && expected.lowercase() == actualHex.lowercase()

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
