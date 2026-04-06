package com.remodex.data.local

import android.content.Context
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.preferencesDataStoreFile
import com.remodex.data.local.dao.ChangeSetDao
import com.remodex.data.local.dao.MessageDao
import com.remodex.data.local.dao.ThreadDao
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    private const val USER_PREFERENCES = "user_preferences"

    @Provides
    @Singleton
    fun provideAppDatabase(
        @ApplicationContext context: Context,
        encryptedDatabaseProvider: EncryptedDatabaseProvider
    ): AppDatabase = encryptedDatabaseProvider.openDatabase(context)

    @Provides
    @Singleton
    fun provideCoroutineScope(): CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Provides
    @Singleton
    fun provideDataStore(
        @ApplicationContext context: Context,
        coroutineScope: CoroutineScope
    ): DataStore<Preferences> {
        return PreferenceDataStoreFactory.create(
            corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
            migrations = listOf(),
            scope = coroutineScope,
            produceFile = { context.preferencesDataStoreFile(USER_PREFERENCES) }
        )
    }

    @Provides
    @Singleton
    fun provideThreadDao(database: AppDatabase): ThreadDao = database.threadDao()

    @Provides
    @Singleton
    fun provideMessageDao(database: AppDatabase): MessageDao = database.messageDao()

    @Provides
    @Singleton
    fun provideChangeSetDao(database: AppDatabase): ChangeSetDao = database.changeSetDao()
}

@Module
@InstallIn(SingletonComponent::class)
abstract class DatabaseSecurityModule {

    @Binds
    @Singleton
    abstract fun bindDatabasePassphraseStore(
        impl: KeystoreWrappedDatabasePassphraseStore
    ): DatabasePassphraseStore
}
