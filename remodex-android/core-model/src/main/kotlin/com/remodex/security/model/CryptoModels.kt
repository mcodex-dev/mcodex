package com.remodex.security.model

/**
 * Ed25519 key pair for digital signatures
 */
data class Ed25519KeyPair(
    val publicKey: Ed25519PublicKey,
    val privateKey: Ed25519PrivateKey
)

@JvmInline
value class Ed25519PublicKey(val bytes: ByteArray) {
    fun encodeBase64(): String = java.util.Base64.getEncoder().encodeToString(bytes)
    
    companion object {
        fun decodeBase64(base64: String): Ed25519PublicKey {
            return Ed25519PublicKey(java.util.Base64.getDecoder().decode(base64))
        }
    }
}

@JvmInline
value class Ed25519PrivateKey(val bytes: ByteArray) {
    fun encodeBase64(): String = java.util.Base64.getEncoder().encodeToString(bytes)
    
    companion object {
        fun decodeBase64(base64: String): Ed25519PrivateKey {
            return Ed25519PrivateKey(java.util.Base64.getDecoder().decode(base64))
        }
    }
}

/**
 * X25519 key pair for ECDH key exchange
 */
data class X25519KeyPair(
    val publicKey: X25519PublicKey,
    val privateKey: X25519PrivateKey
)

@JvmInline
value class X25519PublicKey(val bytes: ByteArray) {
    fun encodeBase64(): String = java.util.Base64.getEncoder().encodeToString(bytes)
    
    companion object {
        fun decodeBase64(base64: String): X25519PublicKey {
            return X25519PublicKey(java.util.Base64.getDecoder().decode(base64))
        }
    }
}

@JvmInline
value class X25519PrivateKey(val bytes: ByteArray) {
    fun encodeBase64(): String = java.util.Base64.getEncoder().encodeToString(bytes)
    
    companion object {
        fun decodeBase64(base64: String): X25519PrivateKey {
            return X25519PrivateKey(java.util.Base64.getDecoder().decode(base64))
        }
    }
}

/**
 * Result of AES-GCM encryption operation
 */
data class AesGcmResult(
    val ciphertext: ByteArray,
    val tag: ByteArray,
    val nonce: ByteArray
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is AesGcmResult) return false
        return ciphertext.contentEquals(other.ciphertext) &&
               tag.contentEquals(other.tag) &&
               nonce.contentEquals(other.nonce)
    }

    override fun hashCode(): Int {
        var result = ciphertext.contentHashCode()
        result = 31 * result + tag.contentHashCode()
        result = 31 * result + nonce.contentHashCode()
        return result
    }
}
