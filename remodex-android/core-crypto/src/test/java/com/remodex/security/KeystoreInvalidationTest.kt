package com.remodex.security

import com.remodex.security.model.CodexTrustedMacRecord
import com.remodex.security.model.CodexTrustedMacRegistry
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.fail
import org.junit.Test

class KeystoreInvalidationTest {
    @Test
    fun `recovery clears invalidated state and allows re-creation`() {
        val keyWrapper = InvalidatingKeyWrapper()
        val secureStore = testSecureStore(keyWrapper)
        val engine = Ed25519X25519Engine(secureStore)

        secureStore.storeSessionId("session-123")
        secureStore.storeTrustedMacRegistry(
            CodexTrustedMacRegistry(
                trustedMacs = listOf(
                    CodexTrustedMacRecord(
                        deviceId = "mac-01",
                        identityPublicKeyBase64 = "AQID",
                        nickname = "primary",
                        pairedAt = 1L,
                    ),
                ),
                primaryMacId = "mac-01",
            ),
        )

        val identity = engine.getOrCreateIdentity()
        keyWrapper.invalidate()

        try {
            identity.sign("handshake transcript".encodeToByteArray())
            fail("Invalidated keystore state must force recovery")
        } catch (error: SecureStoreRecoveryException) {
            org.junit.Assert.assertEquals(SecureStore.DEFAULT_IDENTITY_ALIAS, error.alias)
        }

        assertNull(secureStore.getIdentity())
        assertNull(secureStore.getSessionId())
        assertNull(secureStore.getTrustedMacRegistry())

        keyWrapper.restore()
        val recreated = engine.getOrCreateIdentity()

        assertNotEquals(
            identity.publicKey.encodeBase64(),
            recreated.publicKey.encodeBase64(),
        )
    }
}
