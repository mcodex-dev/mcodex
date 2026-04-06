package com.remodex.di

import com.remodex.data.auth.AuthRepositoryImpl
import com.remodex.data.billing.BillingRepositoryImpl
import com.remodex.data.git.GitRepositoryImpl
import com.remodex.data.session.PairingRepositoryImpl
import com.remodex.data.session.SessionRepositoryImpl
import com.remodex.data.storage.MessageRepositoryImpl
import com.remodex.data.storage.SettingsRepositoryImpl
import com.remodex.data.storage.ThreadRepositoryImpl
import com.remodex.domain.repository.AuthRepository
import com.remodex.domain.repository.BillingRepository
import com.remodex.domain.repository.GitRepository
import com.remodex.domain.repository.MessageRepository
import com.remodex.domain.repository.PairingRepository
import com.remodex.domain.repository.SessionRepository
import com.remodex.domain.repository.SettingsRepository
import com.remodex.domain.repository.ThreadRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryBindingsModule {

    @Binds
    @Singleton
    abstract fun bindAuthRepository(impl: AuthRepositoryImpl): AuthRepository

    @Binds
    @Singleton
    abstract fun bindThreadRepository(impl: ThreadRepositoryImpl): ThreadRepository

    @Binds
    @Singleton
    abstract fun bindMessageRepository(impl: MessageRepositoryImpl): MessageRepository

    @Binds
    @Singleton
    abstract fun bindSettingsRepository(impl: SettingsRepositoryImpl): SettingsRepository

    @Binds
    @Singleton
    abstract fun bindPairingRepository(impl: PairingRepositoryImpl): PairingRepository

    @Binds
    @Singleton
    abstract fun bindSessionRepository(impl: SessionRepositoryImpl): SessionRepository

    @Binds
    @Singleton
    abstract fun bindGitRepository(impl: GitRepositoryImpl): GitRepository

    @Binds
    @Singleton
    abstract fun bindBillingRepository(impl: BillingRepositoryImpl): BillingRepository
}
