package com.remodex.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.remodex.data.local.entity.ChangeSetEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ChangeSetDao {

    @Query("SELECT * FROM change_sets WHERE thread_id = :threadId ORDER BY created_at DESC")
    fun observeChangeSetsForThread(threadId: String): Flow<List<ChangeSetEntity>>

    @Query("SELECT * FROM change_sets WHERE id = :changeSetId")
    suspend fun getChangeSet(changeSetId: String): ChangeSetEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChangeSet(changeSet: ChangeSetEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChangeSets(changeSets: List<ChangeSetEntity>)

    @Query("DELETE FROM change_sets WHERE thread_id = :threadId")
    suspend fun deleteChangeSetsForThread(threadId: String)
}
