package com.remodex.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.remodex.data.local.entity.ThreadEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ThreadDao {

    @Query("SELECT * FROM threads WHERE is_archived = 0 ORDER BY updated_at DESC")
    fun getActiveThreads(): Flow<List<ThreadEntity>>

    @Query("SELECT * FROM threads WHERE is_archived = 1 ORDER BY updated_at DESC")
    fun getArchivedThreads(): Flow<List<ThreadEntity>>

    @Query("SELECT * FROM threads WHERE id = :threadId")
    suspend fun getThread(threadId: String): ThreadEntity?

    @Query("SELECT * FROM threads WHERE id = :threadId")
    fun observeThread(threadId: String): Flow<ThreadEntity?>

    @Query("SELECT * FROM threads WHERE project_id = :projectId AND is_archived = 0 ORDER BY updated_at DESC")
    fun getThreadsByProject(projectId: String): Flow<List<ThreadEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertThread(thread: ThreadEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertThreads(threads: List<ThreadEntity>)

    @Update
    suspend fun updateThread(thread: ThreadEntity)

    @Query("UPDATE threads SET is_archived = 1 WHERE id = :threadId")
    suspend fun archiveThread(threadId: String)

    @Query("UPDATE threads SET is_archived = 0 WHERE id = :threadId")
    suspend fun unarchiveThread(threadId: String)

    @Query("DELETE FROM threads WHERE id = :threadId")
    suspend fun deleteThread(threadId: String)

    @Query("SELECT COUNT(*) FROM threads WHERE is_archived = 0")
    suspend fun getActiveThreadCount(): Int
}
