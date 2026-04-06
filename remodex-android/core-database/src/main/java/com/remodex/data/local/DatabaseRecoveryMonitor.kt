package com.remodex.data.local

import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class DatabaseRecoveryReason {
    INVALID_PASSPHRASE_OR_CORRUPTION
}

sealed interface DatabaseRecoveryState {
    data object Idle : DatabaseRecoveryState
    data class Recovered(val reason: DatabaseRecoveryReason) : DatabaseRecoveryState
}

@Singleton
class DatabaseRecoveryMonitor @Inject constructor() {
    private val mutableState = MutableStateFlow<DatabaseRecoveryState>(DatabaseRecoveryState.Idle)

    val state: StateFlow<DatabaseRecoveryState> = mutableState.asStateFlow()

    fun markRecovered(reason: DatabaseRecoveryReason) {
        mutableState.value = DatabaseRecoveryState.Recovered(reason)
    }
}
