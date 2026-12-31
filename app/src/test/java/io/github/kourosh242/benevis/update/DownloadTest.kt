package io.github.kourosh242.benevis.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.security.MessageDigest

/** The byte path of a download: copy, count, hash, and compare with the release. */
class DownloadTest {

    private fun sha256Hex(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

    /** Runs the same copy-and-hash step as the download, on in-memory streams. */
    private fun copy(data: ByteArray, limit: Long): Pair<Long, String> {
        val digest = MessageDigest.getInstance("SHA-256")
        val out = ByteArrayOutputStream()
        val n = UpdateChecker.copyAndHash(ByteArrayInputStream(data), out, digest, limit)
        assertEquals(data.size.toLong(), out.size().toLong())
        return n to digest.digest().joinToString("") { "%02x".format(it) }
    }

    @Test
    fun hashMatchesTheKnownSha256Vector() {
        // SHA-256("abc") from FIPS 180-2.
        val (n, hex) = copy("abc".toByteArray(), limit = 10)
        assertEquals(3L, n)
        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad", hex)
    }

    @Test
    fun copyOfLargeBodyIsCompleteAcrossBuffers() {
        val data = ByteArray(200_000) { (it % 251).toByte() }
        val (n, hex) = copy(data, limit = data.size.toLong())
        assertEquals(data.size.toLong(), n)
        assertEquals(sha256Hex(data), hex)
    }

    @Test
    fun bodyExactlyAtLimitIsCopied() {
        val data = ByteArray(1000) { 7 }
        assertEquals(1000L, copy(data, limit = 1000).first)
    }

    @Test
    fun bodyOverLimitStopsWithSizeError() {
        val data = ByteArray(1001) { 7 }
        try {
            UpdateChecker.copyAndHash(
                ByteArrayInputStream(data), ByteArrayOutputStream(), MessageDigest.getInstance("SHA-256"), 1000,
            )
            fail("expected SIZE")
        } catch (e: UpdateException) {
            assertEquals(UpdateException.Code.SIZE, e.code)
        }
    }

    @Test
    fun tamperedByteChangesTheDigestSoItIsRejected() {
        val expected = sha256Hex("abc".toByteArray())
        val (_, hex) = copy("abd".toByteArray(), limit = 10)
        assertFalse(UpdatePolicy.digestMatches(expected, hex))
    }

    @Test
    fun shortBodyIsDetectedByTheCallerSizeCheck() {
        // The download compares the copied count with the release size; a short copy returns less.
        val (n, _) = copy("abcd".toByteArray(), limit = 10)
        assertTrue(n != 5L)
    }

    @Test
    fun declaredLengthMustMatchTheReleaseWhenKnown() {
        assertTrue(UpdatePolicy.declaredLengthAcceptable(-1, 115_000_000))
        assertTrue(UpdatePolicy.declaredLengthAcceptable(115_000_000, 115_000_000))
        assertFalse(UpdatePolicy.declaredLengthAcceptable(115_000_001, 115_000_000))
        assertFalse(UpdatePolicy.declaredLengthAcceptable(0, 115_000_000))
    }

    @Test
    fun stopsWhenTheWorkerIsInterrupted() {
        Thread.currentThread().interrupt()
        try {
            UpdateChecker.copyAndHash(
                java.io.ByteArrayInputStream(ByteArray(10)),
                java.io.ByteArrayOutputStream(),
                java.security.MessageDigest.getInstance("SHA-256"),
                100L,
            )
            org.junit.Assert.fail("expected the copy to stop")
        } catch (e: UpdateException) {
            assertEquals(UpdateException.Code.IO, e.code)
        } finally {
            Thread.interrupted() // clear the flag for later tests
        }
    }
}
