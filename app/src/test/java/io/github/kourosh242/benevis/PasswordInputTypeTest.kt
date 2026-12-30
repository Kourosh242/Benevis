package io.github.kourosh242.benevis

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Values of android.text.InputType: class in the low nibble, variation above it. */
class PasswordInputTypeTest {

    @Test
    fun `password variations are detected`() {
        for (type in intArrayOf(0x81, 0x91, 0xe1, 0x12)) {
            assertTrue("0x%x".format(type), TextInserter.isPasswordInputType(type))
        }
    }

    @Test
    fun `ordinary fields are not passwords`() {
        // text, URI, email, subject, long message, web edit text, web email, multiline, number
        for (type in intArrayOf(0x1, 0x11, 0x21, 0x31, 0x51, 0xa1, 0xd1, 0x20001, 0x2)) {
            assertFalse("0x%x".format(type), TextInserter.isPasswordInputType(type))
        }
    }
}
