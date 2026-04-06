package com.remodex.security

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Ed25519SignVerifyTest {
    @Test
    fun `sign and verify round trip succeeds`() {
        val engine = Ed25519X25519Engine(testSecureStore())
        val identity = engine.getOrCreateIdentity()
        val message = "remodex-signature".encodeToByteArray()

        val signature = identity.sign(message)

        assertTrue(engine.verify(signature, message, identity.publicKey))
        assertFalse(engine.verify(signature, "tampered".encodeToByteArray(), identity.publicKey))
    }
}
