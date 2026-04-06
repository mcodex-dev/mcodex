package com.remodex.security

import android.content.Context
import android.content.SharedPreferences
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyPermanentlyInvalidatedException
import android.security.keystore.KeyProperties
import com.remodex.security.model.CodexTrustedMacRegistry
import com.remodex.security.model.RelaySessionMetadata
import com.remodex.security.model.Ed25519KeyPair
import com.remodex.security.model.Ed25519PrivateKey
import com.remodex.security.model.Ed25519PublicKey
import dagger.hilt.android.qualifiers.ApplicationContext
import java.security.KeyStore
import java.security.KeyStoreException
import java.security.UnrecoverableKeyException
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SecureStore internal constructor(
    private val keyValueStore: KeyValueStore,
    private val keyWrapper: KeyWrapper,
    private val secureRandom: java.security.SecureRandom,
    private val clock: () -> Long,
) {
    @Inject
    constructor(
        @ApplicationContext context: Context,
    ) : this(
        keyValueStore = SharedPreferencesStore(
            context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE),
        ),
        keyWrapper = AndroidKeystoreKeyWrapper(),
        secureRandom = java.security.SecureRandom(),
        clock = { System.currentTimeMillis() },
    )

    private val json = Json { ignoreUnknownKeys = true }

    fun getOrCreateIdentity(
        alias: String = DEFAULT_IDENTITY_ALIAS,
        generator: () -> Ed25519KeyPair,
    ): StoredIdentityMetadata {
        getIdentity(alias)?.let { return it }

        val keyPair = generator()
        val record = StoredIdentityRecord(
            alias = alias,
            publicKeyBase64 = keyPair.publicKey.encodeBase64(),
            createdAt = clock(),
            wrappedPrivateKey = keyWrapper.wrap(keyPair.privateKey.bytes),
        )

        keyValueStore.putString(identityKey(alias), json.encodeToString(record))
        return record.toMetadata()
    }

    fun getIdentity(alias: String = DEFAULT_IDENTITY_ALIAS): StoredIdentityMetadata? {
        return readIdentityRecord(alias)?.toMetadata()
    }

    internal fun loadIdentityPrivateKey(alias: String = DEFAULT_IDENTITY_ALIAS): Ed25519PrivateKey {
        val record = readIdentityRecord(alias)
            ?: throw IllegalStateException("No stored identity for alias=$alias")

        return Ed25519PrivateKey(
            unwrapOrRecover(alias) { keyWrapper.unwrap(record.wrappedPrivateKey) },
        )
    }

    fun deleteIdentity(alias: String = DEFAULT_IDENTITY_ALIAS) {
        keyValueStore.remove(identityKey(alias))
    }

    fun getOrCreateDeviceId(generator: () -> String): String {
        val existing = keyValueStore.getString(KEY_DEVICE_ID)
        if (existing != null) {
            return existing
        }

        return generator().also { generated ->
            keyValueStore.putString(KEY_DEVICE_ID, generated)
        }
    }

    fun storeTrustedMacRegistry(registry: CodexTrustedMacRegistry) {
        keyValueStore.putString(KEY_TRUSTED_REGISTRY, json.encodeToString(registry))
    }

    fun getTrustedMacRegistry(): CodexTrustedMacRegistry? {
        val jsonStr = keyValueStore.getString(KEY_TRUSTED_REGISTRY) ?: return null
        return try {
            json.decodeFromString(jsonStr)
        } catch (_: Exception) {
            null
        }
    }

    fun getOrCreateMessageHistoryKey(): ByteArray {
        val existing = keyValueStore.getString(KEY_MESSAGE_HISTORY_KEY)
        if (existing != null) {
            val wrapped = decodeWrappedSecret(existing) ?: return recoverAndRegenerateMessageHistoryKey()
            return unwrapOrRecover(KEY_MESSAGE_HISTORY_KEY) { keyWrapper.unwrap(wrapped) }
        }

        val newKey = ByteArray(MESSAGE_KEY_BYTES).also(secureRandom::nextBytes)
        keyValueStore.putString(
            KEY_MESSAGE_HISTORY_KEY,
            json.encodeToString(keyWrapper.wrap(newKey)),
        )
        return newKey
    }

    fun storeSessionId(sessionId: String) {
        keyValueStore.putString(KEY_SESSION_ID, sessionId)
    }

    fun getSessionId(): String? = keyValueStore.getString(KEY_SESSION_ID)

    fun storeRelaySession(metadata: RelaySessionMetadata) {
        keyValueStore.putString(KEY_RELAY_SESSION, json.encodeToString(metadata))
        storeSessionId(metadata.sessionId)
    }

    fun getRelaySession(): RelaySessionMetadata? {
        val encoded = keyValueStore.getString(KEY_RELAY_SESSION) ?: return null
        return try {
            json.decodeFromString<RelaySessionMetadata>(encoded)
        } catch (_: Exception) {
            keyValueStore.remove(KEY_RELAY_SESSION)
            null
        }
    }

    fun storeLastAppliedBridgeOutboundSeq(sequence: Long) {
        val existing = getRelaySession() ?: return
        storeRelaySession(existing.copy(lastAppliedBridgeOutboundSeq = sequence))
    }

    fun clearRelaySession() {
        keyValueStore.remove(KEY_RELAY_SESSION)
        keyValueStore.remove(KEY_SESSION_ID)
    }

    fun clearAll() {
        keyValueStore.clear()
        keyWrapper.reset()
    }

    private fun readIdentityRecord(alias: String): StoredIdentityRecord? {
        val encoded = keyValueStore.getString(identityKey(alias)) ?: return null

        return try {
            json.decodeFromString<StoredIdentityRecord>(encoded)
        } catch (_: Exception) {
            keyValueStore.remove(identityKey(alias))
            null
        }
    }

    private fun decodeWrappedSecret(encoded: String): WrappedSecret? {
        return try {
            json.decodeFromString<WrappedSecret>(encoded)
        } catch (_: Exception) {
            null
        }
    }

    private fun recoverAndRegenerateMessageHistoryKey(): ByteArray {
        keyValueStore.remove(KEY_MESSAGE_HISTORY_KEY)
        return getOrCreateMessageHistoryKey()
    }

    private fun <T> unwrapOrRecover(alias: String, block: () -> T): T {
        return try {
            block()
        } catch (error: Throwable) {
            if (!isRecoveryRequired(error)) {
                throw error
            }

            SecurityLog.w(
                error,
                "Keystore invalidated for alias=%s; secure state cleared",
                SecurityLog.redact(alias),
            )
            keyValueStore.clear()
            keyWrapper.reset()
            throw SecureStoreRecoveryException(alias = alias, cause = error)
        }
    }

    private fun isRecoveryRequired(error: Throwable): Boolean {
        return error is KeyPermanentlyInvalidatedException ||
            error is UnrecoverableKeyException ||
            error is AEADBadTagException ||
            error.cause is KeyPermanentlyInvalidatedException ||
            error.cause is UnrecoverableKeyException ||
            error.cause is AEADBadTagException
    }

    companion object {
        const val DEFAULT_IDENTITY_ALIAS = "phone-identity"

        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEYSTORE_MASTER_ALIAS = "remodex.core-crypto.master"
        private const val KEY_DEVICE_ID = "device_id"
        private const val KEY_TRUSTED_REGISTRY = "trusted_registry"
        private const val KEY_MESSAGE_HISTORY_KEY = "message_history_key"
        private const val KEY_SESSION_ID = "session_id"
        private const val KEY_RELAY_SESSION = "relay_session"
        private const val PREFERENCES_NAME = "remodex_secure_store"
        private const val AES_GCM_TRANSFORMATION = "AES/GCM/NoPadding"
        private const val AES_GCM_TAG_BITS = 128
        private const val AES_GCM_TAG_BYTES = 16
        private const val MESSAGE_KEY_BYTES = 32

        private fun identityKey(alias: String): String = "identity.$alias"
    }

    data class StoredIdentityMetadata(
        val alias: String,
        val publicKey: Ed25519PublicKey,
        val createdAt: Long,
    )

    @kotlinx.serialization.Serializable
    internal data class StoredIdentityRecord(
        val alias: String,
        val publicKeyBase64: String,
        val createdAt: Long,
        val wrappedPrivateKey: WrappedSecret,
    ) {
        fun toMetadata(): StoredIdentityMetadata {
            return StoredIdentityMetadata(
                alias = alias,
                publicKey = Ed25519PublicKey.decodeBase64(publicKeyBase64),
                createdAt = createdAt,
            )
        }
    }

    @kotlinx.serialization.Serializable
    internal data class WrappedSecret(
        val ivBase64: String,
        val ciphertextBase64: String,
        val tagBase64: String,
    ) {
        val iv: ByteArray
            get() = java.util.Base64.getDecoder().decode(ivBase64)

        val ciphertext: ByteArray
            get() = java.util.Base64.getDecoder().decode(ciphertextBase64)

        val tag: ByteArray
            get() = java.util.Base64.getDecoder().decode(tagBase64)
    }

    internal interface KeyWrapper {
        fun wrap(plaintext: ByteArray): WrappedSecret
        fun unwrap(secret: WrappedSecret): ByteArray
        fun reset()
    }

    internal interface KeyValueStore {
        fun getString(key: String): String?
        fun putString(key: String, value: String)
        fun remove(key: String)
        fun clear()
    }

    private class SharedPreferencesStore(
        private val sharedPreferences: SharedPreferences,
    ) : KeyValueStore {
        override fun getString(key: String): String? = sharedPreferences.getString(key, null)

        override fun putString(key: String, value: String) {
            sharedPreferences.edit().putString(key, value).apply()
        }

        override fun remove(key: String) {
            sharedPreferences.edit().remove(key).apply()
        }

        override fun clear() {
            sharedPreferences.edit().clear().apply()
        }
    }

    private class AndroidKeystoreKeyWrapper : KeyWrapper {
        private val keyStore: KeyStore by lazy {
            KeyStore.getInstance(ANDROID_KEYSTORE).apply {
                load(null)
            }
        }

        override fun wrap(plaintext: ByteArray): WrappedSecret {
            val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateSecretKey())
            val encrypted = cipher.doFinal(plaintext)
            val split = encrypted.size - AES_GCM_TAG_BYTES

            return WrappedSecret(
                ivBase64 = java.util.Base64.getEncoder().encodeToString(cipher.iv),
                ciphertextBase64 = java.util.Base64.getEncoder().encodeToString(encrypted.copyOfRange(0, split)),
                tagBase64 = java.util.Base64.getEncoder().encodeToString(encrypted.copyOfRange(split, encrypted.size)),
            )
        }

        override fun unwrap(secret: WrappedSecret): ByteArray {
            val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
            cipher.init(
                Cipher.DECRYPT_MODE,
                getOrCreateSecretKey(),
                GCMParameterSpec(AES_GCM_TAG_BITS, secret.iv),
            )
            return cipher.doFinal(secret.ciphertext + secret.tag)
        }

        override fun reset() {
            try {
                keyStore.deleteEntry(KEYSTORE_MASTER_ALIAS)
            } catch (_: KeyStoreException) {
            }
        }

        private fun getOrCreateSecretKey(): SecretKey {
            val existing = try {
                keyStore.getKey(KEYSTORE_MASTER_ALIAS, null) as? SecretKey
            } catch (error: UnrecoverableKeyException) {
                throw error
            }
            if (existing != null) {
                return existing
            }

            val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
            val spec = KeyGenParameterSpec.Builder(
                KEYSTORE_MASTER_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
            )
                .setKeySize(256)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .build()

            keyGenerator.init(spec)
            return keyGenerator.generateKey()
        }
    }
}

class SecureStoreRecoveryException(
    val alias: String,
    cause: Throwable? = null,
) : IllegalStateException(
    "Keystore-backed secure material was invalidated; re-pair is required.",
    cause,
)
