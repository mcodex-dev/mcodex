package com.remodex.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.remodex.data.local.entity.MessageEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MessageDao {

    @Query("SELECT * FROM messages WHERE thread_id = :threadId ORDER BY order_index ASC")
    fun getMessagesForThread(threadId: String): Flow<List<MessageEntity>>

    @Query("SELECT * FROM messages WHERE id = :messageId")
    suspend fun getMessage(messageId: String): MessageEntity?

    @Query("SELECT * FROM messages WHERE thread_id = :threadId AND item_id = :itemId LIMIT 1")
    suspend fun getMessageByItemId(threadId: String, itemId: String): MessageEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: MessageEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessages(messages: List<MessageEntity>)

    @Transaction
    suspend fun replaceMessages(threadId: String, messages: List<MessageEntity>) {
        deleteMessagesForThread(threadId)
        insertMessages(messages)
    }

    @Query("DELETE FROM messages WHERE thread_id = :threadId")
    suspend fun deleteMessagesForThread(threadId: String)

    @Query("SELECT MAX(order_index) FROM messages WHERE thread_id = :threadId")
    suspend fun getMaxOrderIndex(threadId: String): Long?

    @Query("SELECT COUNT(*) FROM messages WHERE thread_id = :threadId")
    suspend fun getMessageCountForThread(threadId: String): Int

    @Query("UPDATE messages SET is_streaming = 0 WHERE id = :messageId")
    suspend fun markMessageComplete(messageId: String)

    @Query("UPDATE messages SET text = :text WHERE id = :messageId")
    suspend fun updateMessageText(messageId: String, text: String?)

    @Query("UPDATE messages SET delivery_state = :deliveryState WHERE id = :messageId")
    suspend fun updateDeliveryState(messageId: String, deliveryState: String)
}
