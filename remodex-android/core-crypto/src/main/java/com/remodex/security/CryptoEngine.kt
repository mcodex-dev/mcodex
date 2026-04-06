package com.remodex.security

import com.remodex.security.model.AesGcmResult
import com.remodex.security.model.Ed25519PublicKey
import com.remodex.security.model.X25519KeyPair
import com.remodex.security.model.X25519PrivateKey
import com.remodex.security.model.X25519PublicKey
import java.security.GeneralSecurityException

interface CryptoEngine {
    fun getOrCreateIdentity(alias: String = SecureStore.DEFAULT_IDENTITY_ALIAS): IdentityCapability

    fun getIdentity(alias: String = SecureStore.DEFAULT_IDENTITY_ALIAS): IdentityCapability?

    fun verify(
        signature: ByteArray,
        message: ByteArray,
        publicKey: Ed25519PublicKey,
    ): Boolean

    fun generateEphemeralKeyPair(): X25519KeyPair

    fun generateSharedSecret(
        privateKey: X25519PrivateKey,
        publicKey: X25519PublicKey,
    ): ByteArray

    fun hkdfSha256(
        ikm: ByteArray,
        salt: ByteArray,
        info: ByteArray,
        length: Int,
    ): ByteArray

    fun deriveSessionKeys(
        sharedSecret: ByteArray,
        transcriptHash: ByteArray,
        phoneToMacInfo: ByteArray,
        macToPhoneInfo: ByteArray,
    ): SessionKeys

    fun aesGcmEncrypt(
        plaintext: ByteArray,
        key: ByteArray,
        aad: ByteArray = byteArrayOf(),
        iv: ByteArray? = null,
    ): AesGcmResult

    @Throws(InvalidCiphertextException::class)
    fun aesGcmDecrypt(
        ciphertext: ByteArray,
        key: ByteArray,
        iv: ByteArray,
        tag: ByteArray,
        aad: ByteArray = byteArrayOf(),
    ): ByteArray

    fun sha256(data: ByteArray): ByteArray

    fun generateSecureRandom(size: Int): ByteArray

    fun constantTimeEquals(left: ByteArray, right: ByteArray): Boolean

    interface IdentityCapability {
        val alias: String
        val publicKey: Ed25519PublicKey
        val createdAt: Long

        fun sign(message: ByteArray): ByteArray
    }
}

data class SessionKeys(
    val phoneToMacKey: ByteArray,
    val macToPhoneKey: ByteArray,
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is SessionKeys) return false

        return phoneToMacKey.contentEquals(other.phoneToMacKey) &&
            macToPhoneKey.contentEquals(other.macToPhoneKey)
    }

    override fun hashCode(): Int {
        var result = phoneToMacKey.contentHashCode()
        result = 31 * result + macToPhoneKey.contentHashCode()
        return result
    }
}

data class PhoneIdentitySnapshot(
    val deviceId: String,
    val publicKeyBase64: String,
    val createdAt: Long,
)

class InvalidCiphertextException(cause: Throwable? = null) : GeneralSecurityException(
    "AES-256-GCM authentication failed",
    cause,
)
