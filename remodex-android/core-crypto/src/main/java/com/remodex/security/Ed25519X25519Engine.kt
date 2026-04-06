package com.remodex.security

import com.remodex.security.CryptoEngine.IdentityCapability
import com.remodex.security.model.Ed25519KeyPair
import com.remodex.security.model.Ed25519PrivateKey
import com.remodex.security.model.Ed25519PublicKey
import com.remodex.security.model.X25519KeyPair
import com.remodex.security.model.X25519PrivateKey
import com.remodex.security.model.X25519PublicKey
import java.security.MessageDigest
import org.bouncycastle.crypto.generators.Ed25519KeyPairGenerator
import org.bouncycastle.crypto.generators.X25519KeyPairGenerator
import org.bouncycastle.crypto.params.Ed25519KeyGenerationParameters
import org.bouncycastle.crypto.params.Ed25519PrivateKeyParameters
import org.bouncycastle.crypto.params.Ed25519PublicKeyParameters
import org.bouncycastle.crypto.params.X25519KeyGenerationParameters
import org.bouncycastle.crypto.params.X25519PrivateKeyParameters
import org.bouncycastle.crypto.params.X25519PublicKeyParameters
import org.bouncycastle.crypto.signers.Ed25519Signer
import java.security.SecureRandom
import javax.crypto.AEADBadTagException
import javax.crypto.BadPaddingException
import javax.crypto.Cipher
import javax.crypto.IllegalBlockSizeException
import javax.crypto.Mac
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class Ed25519X25519Engine @Inject constructor(
    private val secureStore: SecureStore,
) : CryptoEngine {

    private val secureRandom = SecureRandom()

    override fun getOrCreateIdentity(alias: String): IdentityCapability {
        val metadata = secureStore.getOrCreateIdentity(alias, ::generateEd25519KeyPair)
        return IdentityHandle(metadata)
    }

    override fun getIdentity(alias: String): IdentityCapability? {
        return secureStore.getIdentity(alias)?.let(::IdentityHandle)
    }

    private fun generateEd25519KeyPair(): Ed25519KeyPair {
        val generator = Ed25519KeyPairGenerator()
        generator.init(Ed25519KeyGenerationParameters(secureRandom))
        val pair = generator.generateKeyPair()

        val privateKey = (pair.private as Ed25519PrivateKeyParameters).encoded
        val publicKey = (pair.public as Ed25519PublicKeyParameters).encoded

        return Ed25519KeyPair(
            Ed25519PublicKey(publicKey),
            Ed25519PrivateKey(privateKey)
        )
    }

    private fun sign(message: ByteArray, privateKey: Ed25519PrivateKey): ByteArray {
        val signer = Ed25519Signer()
        val params = Ed25519PrivateKeyParameters(privateKey.bytes, 0)
        signer.init(true, params)
        signer.update(message, 0, message.size)
        return signer.generateSignature()
    }

    override fun verify(signature: ByteArray, message: ByteArray, publicKey: Ed25519PublicKey): Boolean {
        return try {
            val signer = Ed25519Signer()
            val params = Ed25519PublicKeyParameters(publicKey.bytes, 0)
            signer.init(false, params)
            signer.update(message, 0, message.size)
            signer.verifySignature(signature)
        } catch (e: Exception) {
            false
        }
    }

    override fun generateEphemeralKeyPair(): X25519KeyPair {
        val generator = X25519KeyPairGenerator()
        generator.init(X25519KeyGenerationParameters(secureRandom))
        val pair = generator.generateKeyPair()

        val privateKey = (pair.private as X25519PrivateKeyParameters).encoded
        val publicKey = (pair.public as X25519PublicKeyParameters).encoded

        return X25519KeyPair(
            X25519PublicKey(publicKey),
            X25519PrivateKey(privateKey)
        )
    }

    override fun generateSharedSecret(privateKey: X25519PrivateKey, publicKey: X25519PublicKey): ByteArray {
        val privParams = X25519PrivateKeyParameters(privateKey.bytes, 0)
        val pubParams = X25519PublicKeyParameters(publicKey.bytes, 0)

        val sharedSecret = ByteArray(32)
        privParams.generateSecret(pubParams, sharedSecret, 0)
        return sharedSecret
    }

    override fun hkdfSha256(
        ikm: ByteArray,
        salt: ByteArray,
        info: ByteArray,
        length: Int,
    ): ByteArray {
        require(length > 0) { "length must be positive" }

        val effectiveSalt = if (salt.isEmpty()) ByteArray(HMAC_SHA256_BYTES) else salt
        val prk = hmacSha256(effectiveSalt, ikm)
        val okm = ByteArray(length)
        var previous = ByteArray(0)
        var offset = 0
        var counter = 1

        while (offset < length) {
            previous = hmacSha256(prk, previous + info + byteArrayOf(counter.toByte()))
            val chunkSize = minOf(previous.size, length - offset)
            previous.copyInto(okm, destinationOffset = offset, endIndex = chunkSize)
            offset += chunkSize
            counter += 1
        }

        return okm
    }

    override fun deriveSessionKeys(
        sharedSecret: ByteArray,
        transcriptHash: ByteArray,
        phoneToMacInfo: ByteArray,
        macToPhoneInfo: ByteArray,
    ): SessionKeys {
        val phoneToMacKey = hkdfSha256(
            ikm = sharedSecret,
            salt = transcriptHash,
            info = phoneToMacInfo,
            length = SESSION_KEY_BYTES,
        )
        val macToPhoneKey = hkdfSha256(
            ikm = sharedSecret,
            salt = transcriptHash,
            info = macToPhoneInfo,
            length = SESSION_KEY_BYTES,
        )

        return SessionKeys(
            phoneToMacKey = phoneToMacKey,
            macToPhoneKey = macToPhoneKey,
        )
    }

    override fun aesGcmEncrypt(
        plaintext: ByteArray,
        key: ByteArray,
        aad: ByteArray,
        iv: ByteArray?,
    ) = run {
        require(key.size == AES_256_KEY_BYTES) { "AES-256-GCM requires a 32-byte key" }

        val actualIv = iv ?: generateSecureRandom(AES_GCM_IV_BYTES)
        require(actualIv.size == AES_GCM_IV_BYTES) { "AES-256-GCM requires a 12-byte IV" }

        val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(key, AES_ALGORITHM), GCMParameterSpec(GCM_TAG_BITS, actualIv))
        if (aad.isNotEmpty()) {
            cipher.updateAAD(aad)
        }

        val encrypted = cipher.doFinal(plaintext)
        val split = encrypted.size - GCM_TAG_BYTES
        com.remodex.security.model.AesGcmResult(
            ciphertext = encrypted.copyOfRange(0, split),
            tag = encrypted.copyOfRange(split, encrypted.size),
            nonce = actualIv,
        )
    }

    override fun aesGcmDecrypt(
        ciphertext: ByteArray,
        key: ByteArray,
        iv: ByteArray,
        tag: ByteArray,
        aad: ByteArray,
    ): ByteArray {
        require(key.size == AES_256_KEY_BYTES) { "AES-256-GCM requires a 32-byte key" }
        require(iv.size == AES_GCM_IV_BYTES) { "AES-256-GCM requires a 12-byte IV" }
        require(tag.size == GCM_TAG_BYTES) { "AES-256-GCM requires a 16-byte tag" }

        return try {
            val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(key, AES_ALGORITHM), GCMParameterSpec(GCM_TAG_BITS, iv))
            if (aad.isNotEmpty()) {
                cipher.updateAAD(aad)
            }
            cipher.doFinal(ciphertext + tag)
        } catch (error: AEADBadTagException) {
            throw InvalidCiphertextException(error)
        } catch (error: BadPaddingException) {
            throw InvalidCiphertextException(error)
        } catch (error: IllegalBlockSizeException) {
            throw InvalidCiphertextException(error)
        }
    }

    override fun sha256(data: ByteArray): ByteArray = MessageDigest.getInstance(SHA_256).digest(data)

    override fun generateSecureRandom(size: Int): ByteArray {
        require(size > 0) { "size must be positive" }
        return ByteArray(size).also(secureRandom::nextBytes)
    }

    override fun constantTimeEquals(left: ByteArray, right: ByteArray): Boolean = MessageDigest.isEqual(left, right)

    private fun hmacSha256(key: ByteArray, data: ByteArray): ByteArray {
        val mac = Mac.getInstance(HMAC_SHA_256)
        mac.init(SecretKeySpec(key, HMAC_SHA_256))
        return mac.doFinal(data)
    }

    private inner class IdentityHandle(
        private val metadata: SecureStore.StoredIdentityMetadata,
    ) : IdentityCapability {
        override val alias: String = metadata.alias
        override val publicKey: Ed25519PublicKey = metadata.publicKey
        override val createdAt: Long = metadata.createdAt

        override fun sign(message: ByteArray): ByteArray {
            val privateKey = secureStore.loadIdentityPrivateKey(alias)
            return sign(message, privateKey)
        }
    }

    private companion object {
        private const val AES_ALGORITHM = "AES"
        private const val AES_GCM_TRANSFORMATION = "AES/GCM/NoPadding"
        private const val HMAC_SHA_256 = "HmacSHA256"
        private const val SHA_256 = "SHA-256"
        private const val AES_256_KEY_BYTES = 32
        private const val AES_GCM_IV_BYTES = 12
        private const val GCM_TAG_BYTES = 16
        private const val GCM_TAG_BITS = GCM_TAG_BYTES * 8
        private const val HMAC_SHA256_BYTES = 32
        private const val SESSION_KEY_BYTES = 32
    }
}
