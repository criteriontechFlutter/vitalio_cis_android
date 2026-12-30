package com.critetiontech.ctvitalio.data.local

import android.content.Context
import android.content.SharedPreferences
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Encryption with the phone's real Keystore, on preferences of its own. */
@RunWith(AndroidJUnit4::class)
class SecureStoreTest {

    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext
    private val name = "secure_store_test"
    private val raw: SharedPreferences = context.getSharedPreferences(name, Context.MODE_PRIVATE)

    @After
    fun tearDown() { raw.edit().clear().commit() }

    @Test
    fun plainDataFromAnOlderVersionIsEncryptedAndStillReads() {
        raw.edit().clear().putString("patient", "UHID1").putStringSet("muted", setOf("a", "b")).putBoolean("dark", true).commit()

        val prefs = SecureStore.prefs(context, name)

        assertEquals("UHID1", prefs.getString("patient", null))
        assertEquals(setOf("a", "b"), prefs.getStringSet("muted", null))
        assertTrue(prefs.getBoolean("dark", false))
        assertTrue(TextCipher.isEncrypted(raw.getString("patient", null)!!))
        assertTrue(raw.getStringSet("muted", null)!!.all(TextCipher::isEncrypted))

        prefs.edit().putInt("n", 1).putString("big", "x".repeat(300_000)).commit()
        assertTrue(TextCipher.isEncrypted(raw.getString("big", null)!!))
        assertEquals(300_000, prefs.getString("big", null)!!.length)
        assertEquals("UHID1", SecureStore.decrypt(context, SecureStore.encrypt(context, "UHID1")))
    }
}
