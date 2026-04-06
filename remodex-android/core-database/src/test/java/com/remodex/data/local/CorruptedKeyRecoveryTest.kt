package com.remodex.data.local

import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class CorruptedKeyRecoveryTest {
    private val context = testContext()
    private var databaseName: String? = null

    @After
    fun tearDown() {
        databaseName?.let { deleteDatabaseArtifacts(context, it) }
    }

    @Test
    fun recoveryPreservesEncryptedArtifactsWhenStoredKeyIsInvalid() = runBlocking {
        val recoveryMonitor = DatabaseRecoveryMonitor()
        val passphraseStore = FakeDatabasePassphraseStore(
            initialPassphrase = ByteArray(32) { 1 },
            replacementPassphrase = ByteArray(32) { 3 }
        )
        databaseName = uniqueDatabaseName("corrupted-key")
        val provider = EncryptedDatabaseProvider(passphraseStore, recoveryMonitor)

        provider.openDatabase(context, requireNotNull(databaseName)).use { database ->
            database.threadDao().insertThread(sampleThread(id = "thread-1"))
        }

        passphraseStore.currentPassphrase = ByteArray(32) { 2 }

        provider.openDatabase(context, requireNotNull(databaseName)).use { recoveredDatabase ->
            assertEquals(0, recoveredDatabase.threadDao().getActiveThreadCount())
        }

        val preservedArtifacts = requireNotNull(context.getDatabasePath(requireNotNull(databaseName)).parentFile)
            .listFiles()
            .orEmpty()
            .filter { it.name.startsWith(requireNotNull(databaseName) + ".recovery-") }

        assertEquals(1, passphraseStore.clearCalls)
        assertTrue(recoveryMonitor.state.value is DatabaseRecoveryState.Recovered)
        assertTrue(preservedArtifacts.isNotEmpty())
    }
}
