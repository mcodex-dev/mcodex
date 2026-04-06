package com.remodex.data.auth

import com.remodex.domain.repository.AuthRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

@Singleton
class AuthRepositoryImpl @Inject constructor() : AuthRepository {
    override fun isAuthenticated(): Flow<Boolean> = flowOf(false)
}
