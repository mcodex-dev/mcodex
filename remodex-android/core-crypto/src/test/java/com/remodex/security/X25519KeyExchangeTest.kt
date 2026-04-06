package com.remodex.security

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class X25519KeyExchangeTest {
    @Test
    fun `ecdh shared secret derivation matches on both sides`() {
        val engine = Ed25519X25519Engine(testSecureStore())
        val alice = engine.generateEphemeralKeyPair()
        val bob = engine.generateEphemeralKeyPair()

        val aliceSecret = engine.generateSharedSecret(alice.privateKey, bob.publicKey)
        val bobSecret = engine.generateSharedSecret(bob.privateKey, alice.publicKey)

        assertArrayEquals(aliceSecret, bobSecret)
        assertFalse(aliceSecret.contentEquals(ByteArray(aliceSecret.size)))
    }
}
