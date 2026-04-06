package com.remodex.domain.repository

import com.remodex.core.model.ThreadSummary
import kotlinx.coroutines.flow.Flow

interface ThreadRepository {
    fun observeThreads(): Flow<List<ThreadSummary>>

    suspend fun getThread(threadId: String): ThreadSummary?

    suspend fun createThread(): ThreadSummary

    suspend fun syncThreads(): Result<List<ThreadSummary>>

    suspend fun upsertThread(thread: ThreadSummary)

    suspend fun upsertThreads(threads: List<ThreadSummary>)

    suspend fun archiveThread(threadId: String)

    suspend fun unarchiveThread(threadId: String)

    suspend fun deleteThread(threadId: String)
}
