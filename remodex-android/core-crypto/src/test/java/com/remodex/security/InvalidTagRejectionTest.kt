package com.remodex.security

import kotlin.experimental.xor
import org.junit.Assert.fail
import org.junit.Test

class InvalidTagRejectionTest {
    @Test
    fun `tampered ciphertext is rejected`() {
        val engine = Ed25519X25519Engine(testSecureStore())
        val key = engine.generateSecureRandom(32)
        val encrypted = engine.aesGcmEncrypt(
            plaintext = "sensitive payload".encodeToByteArray(),
            key = key,
        )

        val tamperedTag = encrypted.tag.copyOf().also { tag ->
            tag[tag.lastIndex] = tag[tag.lastIndex] xor 0x01
        }

        try {
            engine.aesGcmDecrypt(encrypted.ciphertext, key, encrypted.nonce, tamperedTag)
            fail("Tampered AES-GCM tag must be rejected")
        } catch (_: InvalidCiphertextException) {
        }
    }
}
