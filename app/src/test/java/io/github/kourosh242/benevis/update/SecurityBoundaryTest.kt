package io.github.kourosh242.benevis.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.IOException

/**
 * Security boundaries of the update path: what may replace the installed app, what digest counts
 * as a match, how much a response may contain, and which URLs may be requested.
 */
class SecurityBoundaryTest {

    private val cert = "3082abcd"
    private val otherCert = "deadbeef"
    private val variant = UpdatePolicy.VARIANT_ARM64

    private fun installed(versionCode: Long = 5, certs: List<String> = listOf(cert)) =
        UpdatePolicy.ApkFacts("io.github.kourosh242.benevis", versionCode, certs, variant)

    private fun downloaded(
        pkg: String = "io.github.kourosh242.benevis",
        versionCode: Long = 6,
        certs: List<String> = listOf(cert),
        variant: String? = this.variant,
    ) = UpdatePolicy.ApkFacts(pkg, versionCode, certs, variant)

    // ---- what may replace the installed app ----

    @Test
    fun validNewerSameSignedSameVariantIsAccepted() {
        assertNull(UpdatePolicy.rejectReason(installed(), downloaded(), variant))
    }

    @Test
    fun wrongPackageNameIsRefused() {
        assertEquals(
            UpdateException.Code.NOT_THIS_APP,
            UpdatePolicy.rejectReason(installed(), downloaded(pkg = "io.evil.app"), variant),
        )
    }

    @Test
    fun sameVersionCodeIsRefused() {
        assertEquals(UpdateException.Code.VERSION, UpdatePolicy.rejectReason(installed(), downloaded(versionCode = 5), variant))
    }

    @Test
    fun olderVersionCodeRollbackIsRefused() {
        assertEquals(UpdateException.Code.VERSION, UpdatePolicy.rejectReason(installed(), downloaded(versionCode = 4), variant))
    }

    @Test
    fun differentSigningCertificateIsRefused() {
        assertEquals(
            UpdateException.Code.SIGNATURE,
            UpdatePolicy.rejectReason(installed(), downloaded(certs = listOf(otherCert)), variant),
        )
    }

    @Test
    fun unsignedOrNoCertificateIsRefusedEvenIfBothEmpty() {
        assertEquals(
            UpdateException.Code.SIGNATURE,
            UpdatePolicy.rejectReason(installed(certs = emptyList()), downloaded(certs = emptyList()), variant),
        )
    }

    @Test
    fun extraCertificateInSignerSetIsRefused() {
        assertEquals(
            UpdateException.Code.SIGNATURE,
            UpdatePolicy.rejectReason(installed(), downloaded(certs = listOf(cert, otherCert)), variant),
        )
    }

    @Test
    fun wrongVariantIsRefused() {
        assertEquals(
            UpdateException.Code.VARIANT,
            UpdatePolicy.rejectReason(installed(), downloaded(variant = UpdatePolicy.VARIANT_UNIVERSAL), variant),
        )
    }

    @Test
    fun apkWithoutNativeLibrariesIsRefusedForAnyVariant() {
        assertEquals(
            UpdateException.Code.VARIANT,
            UpdatePolicy.rejectReason(installed(), downloaded(variant = null), variant),
        )
    }

    @Test
    fun checksFailInTheOrderOfTrust() {
        // A different package wins over a rollback, so the message names the real problem first.
        assertEquals(
            UpdateException.Code.NOT_THIS_APP,
            UpdatePolicy.rejectReason(installed(), downloaded(pkg = "x.y", versionCode = 1), variant),
        )
    }

    // ---- SHA-256 comparison ----

    private val digest = "a".repeat(64)

    @Test
    fun matchingDigestIsAccepted() {
        assertTrue(UpdatePolicy.digestMatches(digest, digest))
    }

    @Test
    fun digestComparisonIgnoresCase() {
        assertTrue(UpdatePolicy.digestMatches(digest.uppercase(), digest))
    }

    @Test
    fun tamperedDigestIsRejected() {
        val tampered = "a".repeat(63) + "b"
        assertFalse(UpdatePolicy.digestMatches(digest, tampered))
    }

    @Test
    fun truncatedOrMissingExpectedDigestIsRejected() {
        assertFalse(UpdatePolicy.digestMatches(null, digest))
        assertFalse(UpdatePolicy.digestMatches("", digest))
        assertFalse(UpdatePolicy.digestMatches("a".repeat(32), digest))
    }

    @Test
    fun checksumFileForAnotherApkOrMalformedDigestIsNotTrusted() {
        assertNull(UpdatePolicy.parseChecksum(digest + "  benevis-release-arm64-v8a.apk", "benevis-release-universal.apk"))
        assertNull(UpdatePolicy.parseChecksum("g".repeat(64), "benevis-release-universal.apk"))
        assertNull(UpdatePolicy.parseChecksum("a".repeat(63), "benevis-release-universal.apk"))
        assertNull(UpdatePolicy.parseChecksum("", "benevis-release-universal.apk"))
    }

    // ---- response size ----

    @Test
    fun bodyExactlyAtLimitIsAccepted() {
        val text = "a".repeat(10)
        assertEquals(text, SafeHttp.readLimited(ByteArrayInputStream(text.toByteArray()), 10))
    }

    @Test
    fun bodyOneByteOverLimitIsRefused() {
        try {
            SafeHttp.readLimited(ByteArrayInputStream("a".repeat(11).toByteArray()), 10)
            fail("expected IOException")
        } catch (e: IOException) {
            assertTrue(e.message!!.contains("larger than 10"))
        }
    }

    @Test
    fun emptyBodyIsEmptyText() {
        assertEquals("", SafeHttp.readLimited(ByteArrayInputStream(ByteArray(0)), 10))
    }

    @Test
    fun limitCountsBytesNotCharacters() {
        // Persian letters take two bytes each in UTF-8: five letters are ten bytes.
        val persian = "بنویس" // 5 letters
        val bytes = persian.toByteArray(Charsets.UTF_8)
        assertEquals(10, bytes.size)
        assertEquals(persian, SafeHttp.readLimited(ByteArrayInputStream(bytes), 10))
        try {
            SafeHttp.readLimited(ByteArrayInputStream(bytes), 9)
            fail("expected IOException")
        } catch (e: IOException) {
            // expected
        }
    }

    // ---- URLs that may be requested ----

    @Test
    fun redirectToLookalikeHostsIsRefused() {
        assertFalse(UpdatePolicy.isAllowedRedirect("https://github.com@evil.example/a.apk"))
        assertFalse(UpdatePolicy.isAllowedRedirect("https://objects.githubusercontent.com.evil.example/a"))
        assertFalse(UpdatePolicy.isAllowedRedirect("https://evil.example:443/github.com"))
        assertFalse(UpdatePolicy.isAllowedRedirect("ftp://objects.githubusercontent.com/a"))
    }

    @Test
    fun redirectWithPortOnGithubIsAccepted() {
        assertTrue(UpdatePolicy.isAllowedRedirect("https://github.com:443/Kourosh242/Benevis/releases/x"))
    }

    @Test
    fun apiUrlWithCredentialsOrOtherHostIsRefused() {
        assertFalse(UpdatePolicy.isAllowedApiUrl("https://evil.example@api.github.com/repos"))
        assertFalse(UpdatePolicy.isAllowedApiUrl("https://api.github.com@evil.example/repos"))
    }
}
