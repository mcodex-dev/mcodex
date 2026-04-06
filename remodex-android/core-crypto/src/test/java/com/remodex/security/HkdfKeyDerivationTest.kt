package com.remodex.security

import org.junit.Assert.assertEquals
import org.junit.Test

class HkdfKeyDerivationTest {
    @Test
    fun `hkdf sha256 expands with frozen output`() {
        val engine = Ed25519X25519Engine(testSecureStore())
        val ikm = "0b0b0b0b0b0b0b0b0b0b0b0b0b0b0b0b0b0b0b0b0b0b".hexToByteArray()
        val salt = "000102030405060708090a0b0c".hexToByteArray()
        val info = "f0f1f2f3f4f5f6f7f8f9".hexToByteArray()

        val okm = engine.hkdfSha256(
            ikm = ikm,
            salt = salt,
            info = info,
            length = 42,
        )

        assertEquals(
            "3cb25f25faacd57a90434f64d0362f2a2d2d0a90cf1a5a4c5db02d56ecc4c5bf34007208d5b887185865",
            okm.toHex(),
        )
    }
}
