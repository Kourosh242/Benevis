package io.github.kourosh242.benevis.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.IOException

/** Security boundaries of the update check: response size and which URLs may be requested. */
class SecurityBoundaryTest {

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
    fun apiUrlWithCredentialsOrOtherHostIsRefused() {
        assertFalse(UpdatePolicy.isAllowedApiUrl("https://evil.example@api.github.com/repos"))
        assertFalse(UpdatePolicy.isAllowedApiUrl("https://api.github.com@evil.example/repos"))
    }
}
