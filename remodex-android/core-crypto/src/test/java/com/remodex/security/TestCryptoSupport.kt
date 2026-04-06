package com.remodex.security

import java.security.SecureRandom
import java.security.UnrecoverableKeyException

internal fun testSecureStore(
    keyWrapper: SecureStore.KeyWrapper = PassThroughKeyWrapper(),
): SecureStore {
    return SecureStore(
        keyValueStore = InMemoryKeyValueStore(),
        keyWrapper = keyWrapper,
        secureRandom = SecureRandom(),
        clock = { 1L },
    )
}

internal class InMemoryKeyValueStore : SecureStore.KeyValueStore {
    private val storage = LinkedHashMap<String, String>()

    override fun getString(key: String): String? = storage[key]

    override fun putString(key: String, value: String) {
        storage[key] = value
    }

    override fun remove(key: String) {
        storage.remove(key)
    }

    override fun clear() {
        storage.clear()
    }
}

internal open class PassThroughKeyWrapper : SecureStore.KeyWrapper {
    override fun wrap(plaintext: ByteArray): SecureStore.WrappedSecret {
        return SecureStore.WrappedSecret(
            ivBase64 = "",
            ciphertextBase64 = java.util.Base64.getEncoder().encodeToString(plaintext),
            tagBase64 = "",
        )
    }

    override fun unwrap(secret: SecureStore.WrappedSecret): ByteArray {
        return java.util.Base64.getDecoder().decode(secret.ciphertextBase64)
    }

    override fun reset() = Unit
}

internal class InvalidatingKeyWrapper : PassThroughKeyWrapper() {
    private var invalidated = false

    fun invalidate() {
        invalidated = true
    }

    fun restore() {
        invalidated = false
    }

    override fun unwrap(secret: SecureStore.WrappedSecret): ByteArray {
        if (invalidated) {
            throw UnrecoverableKeyException("test keystore invalidated")
        }
        return super.unwrap(secret)
    }
}

internal fun String.hexToByteArray(): ByteArray {
    require(length % 2 == 0) { "Hex input must have an even length" }

    return chunked(2)
        .map { chunk -> chunk.toInt(16).toByte() }
        .toByteArray()
}

internal fun ByteArray.toHex(): String = joinToString(separator = "") { byte -> "%02x".format(byte) }
