package com.remodex.security

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class AesGcmEncryptionTest {
    @Test
    fun `aes gcm encrypt decrypt uses random ivs`() {
        val engine = Ed25519X25519Engine(testSecureStore())
        val key = engine.generateSecureRandom(32)
        val plaintext = "encrypted envelope payload".encodeToByteArray()

        val first = engine.aesGcmEncrypt(plaintext = plaintext, key = key)
        val second = engine.aesGcmEncrypt(plaintext = plaintext, key = key)

        assertEquals(12, first.nonce.size)
        assertEquals(12, second.nonce.size)
        assertFalse(first.nonce.contentEquals(second.nonce))

        assertArrayEquals(
            plaintext,
            engine.aesGcmDecrypt(first.ciphertext, key, first.nonce, first.tag),
        )
        assertArrayEquals(
            plaintext,
            engine.aesGcmDecrypt(second.ciphertext, key, second.nonce, second.tag),
        )
    }
}
