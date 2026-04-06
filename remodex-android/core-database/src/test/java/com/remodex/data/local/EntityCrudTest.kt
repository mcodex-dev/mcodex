package com.remodex.data.local

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class EntityCrudTest {
    private val context = testContext()
    private var databaseName: String? = null
    private var database: AppDatabase? = null

    @After
    fun tearDown() {
        database?.close()
        databaseName?.let { deleteDatabaseArtifacts(context, it) }
    }

    @Test
    fun basicCrudOperationsWorkAcrossEntities() = runBlocking {
        databaseName = uniqueDatabaseName("entity-crud")
        database = EncryptedDatabaseProvider(FakeDatabasePassphraseStore(), DatabaseRecoveryMonitor())
            .openDatabase(context, requireNotNull(databaseName))

        val thread = sampleThread()
        val message = sampleMessage(thread.id)
        val changeSet = sampleChangeSet(thread.id)

        database?.threadDao()?.insertThread(thread)
        database?.messageDao()?.insertMessage(message)
        database?.changeSetDao()?.insertChangeSet(changeSet)

        assertEquals(thread.id, database?.threadDao()?.getThread(thread.id)?.id)
        assertEquals(message.id, database?.messageDao()?.getMessage(message.id)?.id)

        val storedChangeSet = database?.changeSetDao()?.getChangeSet(changeSet.id)
        assertNotNull(storedChangeSet)
        assertEquals(changeSet.patchHash, storedChangeSet?.patchHash)

        val observedChangeSets = database?.changeSetDao()?.observeChangeSetsForThread(thread.id)?.first()
        assertEquals(1, observedChangeSets?.size)
    }
}
