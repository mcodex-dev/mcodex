package com.remodex.security

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class CryptoBindingsModule {
    @Binds
    @Singleton
    abstract fun bindCryptoEngine(impl: Ed25519X25519Engine): CryptoEngine
}
