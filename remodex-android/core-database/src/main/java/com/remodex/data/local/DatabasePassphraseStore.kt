package com.remodex.data.local

import android.content.Context
import android.security.keystore.KeyPermanentlyInvalidatedException
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import java.security.GeneralSecurityException
import java.security.SecureRandom
import java.util.Base64
import javax.inject.Inject
import javax.inject.Singleton

interface DatabasePassphraseStore {
    fun getOrCreatePassphrase(): ByteArray
    fun clearPassphrase()
}

@Singleton
class KeystoreWrappedDatabasePassphraseStore @Inject constructor(
    @ApplicationContext private val context: Context
) : DatabasePassphraseStore {

    override fun getOrCreatePassphrase(): ByteArray {
        return try {
            val existing = securePreferences().getString(KEY_PASSPHRASE, null)
            if (existing != null) {
                Base64.getDecoder().decode(existing)
            } else {
                ByteArray(PASSPHRASE_SIZE).apply(SecureRandom()::nextBytes).also { generated ->
                    securePreferences()
                        .edit()
                        .putString(KEY_PASSPHRASE, Base64.getEncoder().encodeToString(generated))
                        .apply()
                }
            }
        } catch (error: Exception) {
            throw DatabasePassphraseAccessException(error)
        }
    }

    override fun clearPassphrase() {
        context.deleteSharedPreferences(PREFERENCES_NAME)
    }

    private fun securePreferences() = EncryptedSharedPreferences.create(
        context,
        PREFERENCES_NAME,
        MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build(),
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
    )

    companion object {
        private const val PREFERENCES_NAME = "remodex_database_secure"
        private const val KEY_PASSPHRASE = "sqlcipher_passphrase"
        private const val PASSPHRASE_SIZE = 32
    }
}

class DatabasePassphraseAccessException(cause: Throwable) : RuntimeException(cause)

internal fun Throwable.isDatabaseRecoveryEligible(): Boolean {
    return generateSequence(this) { it.cause }.any { cause ->
        cause is android.database.sqlite.SQLiteException ||
            cause is KeyPermanentlyInvalidatedException ||
            (cause is DatabasePassphraseAccessException && cause.cause.isPassphraseStoreRecoveryEligible())
    }
}

private fun Throwable?.isPassphraseStoreRecoveryEligible(): Boolean {
    return when (this) {
        is KeyPermanentlyInvalidatedException -> true
        is GeneralSecurityException -> true
        else -> false
    }
}
