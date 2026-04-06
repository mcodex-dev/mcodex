package com.remodex.domain.repository

import kotlinx.coroutines.flow.Flow

interface AuthRepository {
    fun isAuthenticated(): Flow<Boolean>
}
