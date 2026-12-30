package com.critetiontech.ctvitalio.data.local

import android.content.Context
import android.content.SharedPreferences
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyPermanentlyInvalidatedException
import android.security.keystore.KeyProperties
import android.util.Log
import java.security.KeyStore
import java.util.concurrent.ConcurrentHashMap
import javax.crypto.AEADBadTagException
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.SecretKeySpec

/**
 * Encrypted storage for patient data on the phone. Text is encrypted with a random data key, which
 * is itself saved encrypted by a key that never leaves the Android Keystore. (The Keystore key isn't
 * used on the data directly because it is slow, and whole API responses are saved here.)
 */
object SecureStore {

    private const val TAG = "SecureStore"
    private const val KEYSTORE = "AndroidKeyStore"
    private const val KEYSTORE_ALIAS = "vitalio_store_key"
    private const val KEY_PREFS = "secure_store"
    private const val KEY_DATA_KEY = "data_key"

    private val stores = ConcurrentHashMap<String, SharedPreferences>()

    @Volatile private var loaded = false
    private var cipher: TextCipher? = null

    /**
     * The preferences called [name], with text values encrypted. Anything saved there in plain text
     * by an older version is encrypted before the first use.
     */
    fun prefs(context: Context, name: String): SharedPreferences = stores.getOrPut(name) {
        synchronized(this) {
            stores[name] ?: run {
                val raw = context.getSharedPreferences(name, Context.MODE_PRIVATE)
                val textCipher = cipher(context) ?: return@run raw
                EncryptedPrefs(raw, textCipher).also { it.encryptExisting() }
            }
        }
    }

    /** [text] encrypted, for saving in a file. */
    fun encrypt(context: Context, text: String): String = cipher(context)?.encrypt(text) ?: text

    /** Reads text from [encrypt], or plain text from an older version. Null if it can't be decrypted. */
    fun decrypt(context: Context, text: String): String? =
        cipher(context)?.decrypt(text) ?: text.takeUnless { TextCipher.isEncrypted(it) }

    /** Null when this phone's Keystore doesn't work: the app then saves plain text rather than nothing. */
    private fun cipher(context: Context): TextCipher? {
        if (!loaded) synchronized(this) {
            if (!loaded) {
                cipher = runCatching { TextCipher(dataKey(context)) }
                    .onFailure { Log.e(TAG, "Keystore not usable; saving without encryption", it) }
                    .getOrNull()
                loaded = true
            }
        }
        return cipher
    }

    private fun dataKey(context: Context): SecretKey {
        val prefs = context.getSharedPreferences(KEY_PREFS, Context.MODE_PRIVATE)
        prefs.getString(KEY_DATA_KEY, null)?.let { saved -> unwrap(saved)?.let { return it } }
        val bytes = TextCipher.randomKeyBytes()
        val sealed = TextCipher.seal(keystoreKey() ?: createKeystoreKey(), bytes)
        // commit(): the key must be on disk before anything encrypted with it is.
        check(prefs.edit().putString(KEY_DATA_KEY, sealed).commit()) { "could not save the data key" }
        return SecretKeySpec(bytes, "AES")
    }

    /** The saved data key, or null if it is lost for good. A passing Keystore error is thrown instead. */
    private fun unwrap(saved: String): SecretKey? {
        var error: Exception? = null
        repeat(3) {
            try {
                val wrappingKey = keystoreKey() ?: return null
                return SecretKeySpec(TextCipher.open(wrappingKey, saved), "AES")
            } catch (e: AEADBadTagException) {
                return null
            } catch (e: KeyPermanentlyInvalidatedException) {
                return null
            } catch (e: Exception) {
                error = e
            }
        }
        throw error!!
    }

    private fun keystoreKey(): SecretKey? =
        KeyStore.getInstance(KEYSTORE).apply { load(null) }.getKey(KEYSTORE_ALIAS, null) as? SecretKey

    private fun createKeystoreKey(): SecretKey =
        KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE).apply {
            init(
                KeyGenParameterSpec.Builder(KEYSTORE_ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setKeySize(256)
                    .build()
            )
        }.generateKey()
}

/** Encrypts text and text sets on the way in and decrypts them on the way out; numbers and flags are left as they are. */
internal class EncryptedPrefs(
    private val raw: SharedPreferences,
    private val cipher: TextCipher,
) : SharedPreferences by raw {

    override fun getString(key: String?, defValue: String?): String? {
        val saved = raw.getString(key, null) ?: return defValue
        return cipher.decrypt(saved) ?: defValue
    }

    override fun getStringSet(key: String?, defValues: Set<String>?): Set<String>? =
        raw.getStringSet(key, null)?.mapNotNull { cipher.decrypt(it) }?.toSet() ?: defValues

    override fun getAll(): Map<String, *> = raw.all.mapValues { (_, value) ->
        when (value) {
            is String -> cipher.decrypt(value)
            is Set<*> -> value.mapNotNull { cipher.decrypt(it as String) }.toSet()
            else -> value
        }
    }

    override fun edit(): SharedPreferences.Editor = Editor(raw.edit())

    /** Encrypts values saved in plain text by an older version. */
    fun encryptExisting() {
        val editor = raw.edit()
        for ((key, value) in raw.all) {
            if (value is String && !TextCipher.isEncrypted(value)) editor.putString(key, cipher.encrypt(value))
            if (value is Set<*> && value.any { !TextCipher.isEncrypted(it as String) }) {
                editor.putStringSet(key, value.mapNotNull { cipher.decrypt(it as String) }.map(cipher::encrypt).toSet())
            }
        }
        editor.apply()
    }

    private inner class Editor(private val rawEditor: SharedPreferences.Editor) : SharedPreferences.Editor by rawEditor {
        override fun putString(key: String?, value: String?) = also { rawEditor.putString(key, value?.let(cipher::encrypt)) }
        override fun putStringSet(key: String?, values: Set<String>?) =
            also { rawEditor.putStringSet(key, values?.map(cipher::encrypt)?.toSet()) }
        // Returning this editor, not the raw one, so chained calls stay encrypted.
        override fun putInt(key: String?, value: Int) = also { rawEditor.putInt(key, value) }
        override fun putLong(key: String?, value: Long) = also { rawEditor.putLong(key, value) }
        override fun putFloat(key: String?, value: Float) = also { rawEditor.putFloat(key, value) }
        override fun putBoolean(key: String?, value: Boolean) = also { rawEditor.putBoolean(key, value) }
        override fun remove(key: String?) = also { rawEditor.remove(key) }
        override fun clear() = also { rawEditor.clear() }
    }
}
