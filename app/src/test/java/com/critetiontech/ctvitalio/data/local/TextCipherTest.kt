package com.critetiontech.ctvitalio.data.local

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test
import javax.crypto.spec.SecretKeySpec

class TextCipherTest {

    private fun cipher() = TextCipher(SecretKeySpec(TextCipher.randomKeyBytes(), "AES"))
    private val text = """{"uhId":"UHID1","substanceName":"दूध"}"""

    @Test
    fun `encrypted text reads back and shows nothing of the original`() {
        val cipher = cipher()
        val saved = cipher.encrypt(text)
        assertEquals(text, cipher.decrypt(saved))
        assertFalse(saved.contains("UHID1"))
        assertNotEquals(saved, cipher.encrypt(text))
    }

    @Test
    fun `text saved by an older version is still read`() {
        assertEquals(text, cipher().decrypt(text))
    }

    @Test
    fun `another key or changed data gives null, not garbage`() {
        val cipher = cipher()
        val saved = cipher.encrypt(text)
        assertNull(cipher().decrypt(saved))
        assertNull(cipher.decrypt(saved.dropLast(6) + "AAAAAA"))
        assertNull(cipher.decrypt("enc1:"))
    }
}
