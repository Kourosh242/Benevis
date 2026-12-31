package io.github.kourosh242.benevis.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdatePolicyTest {

    private val base = "https://github.com/Kourosh242/Benevis/releases/download/"

    private fun asset(name: String, size: Long = 100, url: String = base + "v9/" + name) =
        UpdatePolicy.RemoteAsset(name, url, size)

    private fun release(
        tag: String,
        variant: String = UpdatePolicy.VARIANT_UNIVERSAL,
        draft: Boolean = false,
        prerelease: Boolean = false,
    ) = UpdatePolicy.RemoteRelease(
        tag = tag,
        draft = draft,
        prerelease = prerelease,
        assets = listOf(
            asset(UpdatePolicy.apkName(variant), size = 115_000_000),
            asset(UpdatePolicy.checksumName(variant), size = 90),
        ),
    )

    // ---- variant detection (drives the ABI match) ----

    @Test
    fun universalApkHasBothLibFolders() {
        val names = listOf("lib/arm64-v8a/libsherpa.so", "lib/armeabi-v7a/libsherpa.so", "classes.dex")
        assertEquals(UpdatePolicy.VARIANT_UNIVERSAL, UpdatePolicy.variantOf(names))
    }

    @Test
    fun singleAbiApksAreDetected() {
        assertEquals(UpdatePolicy.VARIANT_ARM64, UpdatePolicy.variantOf(listOf("lib/arm64-v8a/a.so")))
        assertEquals(UpdatePolicy.VARIANT_ARM32, UpdatePolicy.variantOf(listOf("lib/armeabi-v7a/a.so")))
    }

    @Test
    fun apkWithoutNativeLibsHasNoVariant() {
        assertNull(UpdatePolicy.variantOf(listOf("classes.dex", "assets/models/x")))
    }

    @Test
    fun libraryNameOutsideAbiFolderDoesNotCount() {
        assertNull(UpdatePolicy.variantOf(listOf("assets/lib/arm64-v8a/x.so")))
    }

    // ---- asset names must match CI ----

    @Test
    fun assetNamesMatchTheWorkflow() {
        assertEquals("benevis-release-universal.apk", UpdatePolicy.apkName("universal"))
        assertEquals("benevis-release-arm64-v8a.apk.sha256", UpdatePolicy.checksumName("arm64-v8a"))
    }

    // ---- checksum file ----

    private val digest = "a".repeat(64)

    @Test
    fun parsesSha256sumFormat() {
        assertEquals(digest, UpdatePolicy.parseChecksum("$digest  benevis-release-universal.apk\n", "benevis-release-universal.apk"))
    }

    @Test
    fun parsesBareDigestAndUppercase() {
        assertEquals(digest, UpdatePolicy.parseChecksum(digest.uppercase(), "x.apk"))
    }

    @Test
    fun rejectsChecksumForAnotherFile() {
        assertNull(UpdatePolicy.parseChecksum("$digest  other.apk", "benevis-release-universal.apk"))
    }

    @Test
    fun rejectsMalformedChecksum() {
        assertNull(UpdatePolicy.parseChecksum("abc123", "x.apk"))
        assertNull(UpdatePolicy.parseChecksum("g".repeat(64), "x.apk"))
        assertNull(UpdatePolicy.parseChecksum("", "x.apk"))
    }

    // ---- versions ----

    @Test
    fun versionParsingAcceptsPlainAndVPrefixed() {
        assertEquals(Version(0, 0, 2), Version.parse("v0.0.2"))
        assertEquals(Version(1, 10, 3), Version.parse("1.10.3"))
    }

    @Test
    fun versionParsingRejectsOtherTags() {
        for (tag in listOf("preview-abc1234", "v1.2", "1.2.3-beta", "v01.2.3", "", "release-1.0.0")) {
            assertNull(tag, Version.parse(tag))
        }
    }

    @Test
    fun versionsCompareNumerically() {
        assertTrue(Version.parse("0.0.10")!! > Version.parse("0.0.9")!!)
        assertTrue(Version.parse("1.0.0")!! > Version.parse("0.99.99")!!)
    }

    // ---- choosing the release ----

    @Test
    fun picksHighestOfficialVersion() {
        val releases = listOf(
            release("v0.0.1"),
            release("v0.0.3"),
            release("v0.0.2"),
        )
        assertEquals("v0.0.3", UpdatePolicy.pickLatest(releases, UpdatePolicy.VARIANT_UNIVERSAL)?.tag)
    }

    @Test
    fun ignoresDraftsPrereleasesAndPreviewTags() {
        val releases = listOf(
            release("v0.0.5", draft = true),
            release("v0.0.4", prerelease = true),
            release("preview-abc1234"),
            release("v0.0.2"),
        )
        assertEquals("v0.0.2", UpdatePolicy.pickLatest(releases, UpdatePolicy.VARIANT_UNIVERSAL)?.tag)
    }

    @Test
    fun matchesTheVariantExactly() {
        val releases = listOf(release("v0.0.2", variant = UpdatePolicy.VARIANT_ARM64))
        assertNull(UpdatePolicy.pickLatest(releases, UpdatePolicy.VARIANT_UNIVERSAL))
        assertEquals("v0.0.2", UpdatePolicy.pickLatest(releases, UpdatePolicy.VARIANT_ARM64)?.tag)
        assertNull(UpdatePolicy.pickLatest(releases, UpdatePolicy.VARIANT_ARM32))
    }

    @Test
    fun unknownVariantPicksNothing() {
        assertNull(UpdatePolicy.pickLatest(listOf(release("v0.0.2")), "x86_64"))
    }

    @Test
    fun releaseWithoutChecksumIsSkipped() {
        val noSum = UpdatePolicy.RemoteRelease(
            "v0.0.9", false, false,
            listOf(asset(UpdatePolicy.apkName("universal"), size = 1000)),
        )
        val releases = listOf(noSum, release("v0.0.2"))
        assertEquals("v0.0.2", UpdatePolicy.pickLatest(releases, UpdatePolicy.VARIANT_UNIVERSAL)?.tag)
    }

    @Test
    fun untrustedDownloadHostIsSkipped() {
        val evil = UpdatePolicy.RemoteRelease(
            "v0.0.9", false, false,
            listOf(
                asset(UpdatePolicy.apkName("universal"), size = 1000, url = "https://evil.example/x.apk"),
                asset(UpdatePolicy.checksumName("universal"), size = 90, url = base + "x.sha256"),
            ),
        )
        assertNull(UpdatePolicy.pickLatest(listOf(evil), UpdatePolicy.VARIANT_UNIVERSAL))
    }

    @Test
    fun implausibleSizeIsSkipped() {
        val huge = release("v0.0.9").let {
            it.copy(assets = listOf(asset(UpdatePolicy.apkName("universal"), size = UpdatePolicy.MAX_APK_BYTES + 1), it.assets[1]))
        }
        assertNull(UpdatePolicy.pickLatest(listOf(huge), UpdatePolicy.VARIANT_UNIVERSAL))
    }

    @Test
    fun onlyStrictlyNewerVersionsAreOffered() {
        val candidate = UpdatePolicy.pickLatest(listOf(release("v0.0.2")), UpdatePolicy.VARIANT_UNIVERSAL)!!
        assertTrue(UpdatePolicy.isNewer(candidate, "0.0.1"))
        assertFalse(UpdatePolicy.isNewer(candidate, "0.0.2"))
        assertFalse(UpdatePolicy.isNewer(candidate, "0.0.3"))
        assertFalse(UpdatePolicy.isNewer(candidate, "garbage"))
    }

    // ---- URLs: only GitHub, only https ----

    @Test
    fun releaseDownloadMustBeOnThisRepository() {
        assertTrue(UpdatePolicy.isTrustedReleaseUrl(base + "v0.0.2/a.apk"))
        assertFalse(UpdatePolicy.isTrustedReleaseUrl("https://github.com/Someone/Benevis/releases/download/v1/a.apk"))
        assertFalse(UpdatePolicy.isTrustedReleaseUrl("http://github.com/Kourosh242/Benevis/releases/download/v1/a.apk"))
    }

    @Test
    fun redirectsMustStayOnGithubHttps() {
        assertTrue(UpdatePolicy.isAllowedRedirect("https://objects.githubusercontent.com/abc/a.apk?X=1"))
        assertTrue(UpdatePolicy.isAllowedRedirect("https://release-assets.githubusercontent.com/x"))
        assertFalse(UpdatePolicy.isAllowedRedirect("http://objects.githubusercontent.com/abc"))
        assertFalse(UpdatePolicy.isAllowedRedirect("https://github.com.evil.example/abc"))
        assertFalse(UpdatePolicy.isAllowedRedirect("https://evil.example/?h=github.com"))
        assertFalse(UpdatePolicy.isAllowedRedirect("https://user@evil.example@github.com.x/"))
        assertFalse(UpdatePolicy.isAllowedRedirect("not a url"))
    }

    @Test
    fun apiUrlMustBeGithubApi() {
        assertTrue(UpdatePolicy.isAllowedApiUrl("https://api.github.com/repos/Kourosh242/Benevis/releases"))
        assertFalse(UpdatePolicy.isAllowedApiUrl("https://api.github.com.evil.example/x"))
        assertFalse(UpdatePolicy.isAllowedApiUrl("http://api.github.com/x"))
    }
}
