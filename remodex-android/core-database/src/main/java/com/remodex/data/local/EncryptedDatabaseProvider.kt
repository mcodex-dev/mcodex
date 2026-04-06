package com.remodex.data.local

import android.content.Context
import androidx.room.Room
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton
import net.sqlcipher.database.SQLiteDatabase
import net.sqlcipher.database.SupportFactory
import timber.log.Timber

@Singleton
class EncryptedDatabaseProvider @Inject constructor(
    private val passphraseStore: DatabasePassphraseStore,
    private val recoveryMonitor: DatabaseRecoveryMonitor
) {

    fun openDatabase(
        context: Context,
        databaseName: String = AppDatabase.DATABASE_NAME
    ): AppDatabase {
        SQLiteDatabase.loadLibs(context)
        return runCatching {
            openWithCurrentPassphrase(context = context, databaseName = databaseName)
        }.getOrElse { error ->
            if (!error.isDatabaseRecoveryEligible()) {
                throw error
            }
            Timber.w(error, "Encrypted database open failed, preserving encrypted files and clearing passphrase")
            recoverDatabase(context = context, databaseName = databaseName)
        }
    }

    private fun openWithCurrentPassphrase(
        context: Context,
        databaseName: String
    ): AppDatabase {
        val database = buildDatabase(
            context = context,
            databaseName = databaseName,
            passphrase = passphraseStore.getOrCreatePassphrase()
        )
        return try {
            database.openHelper.writableDatabase
            database
        } catch (error: Throwable) {
            database.close()
            throw error
        }
    }

    private fun recoverDatabase(
        context: Context,
        databaseName: String
    ): AppDatabase {
        preserveExistingDatabaseFiles(context, databaseName)
        passphraseStore.clearPassphrase()
        recoveryMonitor.markRecovered(DatabaseRecoveryReason.INVALID_PASSPHRASE_OR_CORRUPTION)
        return openWithCurrentPassphrase(context = context, databaseName = databaseName)
    }

    private fun buildDatabase(
        context: Context,
        databaseName: String,
        passphrase: ByteArray
    ): AppDatabase {
        val factory = SupportFactory(passphrase.copyOf(), null, true)
        return Room.databaseBuilder(context, AppDatabase::class.java, databaseName)
            .openHelperFactory(factory)
            .addMigrations(AppDatabaseMigrations.MIGRATION_1_2)
            .build()
    }

    private fun preserveExistingDatabaseFiles(context: Context, databaseName: String) {
        val databasePath = context.getDatabasePath(databaseName)
        val recoverySuffix = ".recovery-${System.currentTimeMillis()}"
        preservePrimaryDatabaseFile(databasePath, recoverySuffix)
        listOf("-shm", "-wal", "-journal").forEach { suffix ->
            preserveFile(
                databasePath.parentFile?.resolve(databasePath.name + suffix),
                recoverySuffix
            )
        }
    }

    private fun preservePrimaryDatabaseFile(databasePath: File, recoverySuffix: String) {
        if (!databasePath.exists()) {
            return
        }

        val preservedFile = nextPreservedFile(databasePath, recoverySuffix)
        check(databasePath.renameTo(preservedFile)) {
            "Failed to preserve encrypted database artifact ${databasePath.name}"
        }
    }

    private fun preserveFile(file: File?, recoverySuffix: String) {
        if (file == null || !file.exists()) {
            return
        }

        val preservedFile = nextPreservedFile(file, recoverySuffix)
        if (!file.renameTo(preservedFile)) {
            Timber.w("Failed to preserve database sidecar %s during recovery", file.name)
        }
    }

    private fun nextPreservedFile(file: File, recoverySuffix: String): File {
        val parent = requireNotNull(file.parentFile) { "Database artifact ${file.name} has no parent directory" }
        var candidate = parent.resolve(file.name + recoverySuffix)
        var index = 1
        while (candidate.exists()) {
            candidate = parent.resolve("${file.name}$recoverySuffix-$index")
            index += 1
        }
        return candidate
    }
}
