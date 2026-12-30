package com.critetiontech.ctvitalio.data.local

import java.security.SecureRandom
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** Encrypts text with AES-GCM. Encrypted text starts with [PREFIX], so text saved before encryption is still read. */
internal class TextCipher(private val key: SecretKey) {

    fun encrypt(text: String): String = PREFIX + seal(key, text.toByteArray())

    /** The original text; [text] itself if it was never encrypted; null if it can't be decrypted. */
    fun decrypt(text: String): String? =
        if (!isEncrypted(text)) text
        else runCatching { String(open(key, text.removePrefix(PREFIX))) }.getOrNull()

    companion object {
        private const val PREFIX = "enc1:"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val IV_BYTES = 12
        private const val TAG_BITS = 128

        fun isEncrypted(text: String) = text.startsWith(PREFIX)

        /** Base64 of the IV followed by the encrypted [bytes]. */
        fun seal(key: SecretKey, bytes: ByteArray): String {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            // The cipher picks a new random IV every time; a Keystore key accepts no other.
            cipher.init(Cipher.ENCRYPT_MODE, key)
            return Base64.getEncoder().encodeToString(cipher.iv + cipher.doFinal(bytes))
        }

        fun open(key: SecretKey, sealed: String): ByteArray {
            val all = Base64.getDecoder().decode(sealed)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(TAG_BITS, all, 0, IV_BYTES))
            return cipher.doFinal(all, IV_BYTES, all.size - IV_BYTES)
        }

        fun randomKeyBytes(): ByteArray = ByteArray(32).also { SecureRandom().nextBytes(it) }
    }
}
