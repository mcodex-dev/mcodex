package com.remodex.di

import com.remodex.network.ConnectionStateMachine
import com.remodex.network.MessageFramer
import com.remodex.network.OkHttpWebSocketClient
import com.remodex.network.RealtimeTransport
import com.remodex.network.ReconnectPolicy
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    @Provides
    @Singleton
    fun provideOkHttpClient(): OkHttpClient {
        val loggingInterceptor = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BODY
        }

        return OkHttpClient.Builder()
            .addInterceptor(loggingInterceptor)
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .pingInterval(30, TimeUnit.SECONDS)
            .build()
    }

    @Provides
    @Singleton
    fun provideReconnectPolicy(): ReconnectPolicy = ReconnectPolicy()

    @Provides
    @Singleton
    fun provideConnectionStateMachine(): ConnectionStateMachine = ConnectionStateMachine()

    @Provides
    @Singleton
    fun provideMessageFramer(): MessageFramer = MessageFramer()

    @Provides
    @Singleton
    fun provideRealtimeTransport(
        okHttpWebSocketClient: OkHttpWebSocketClient,
    ): RealtimeTransport = okHttpWebSocketClient
}
