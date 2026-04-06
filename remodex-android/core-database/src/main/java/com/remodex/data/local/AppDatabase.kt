package com.remodex.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.remodex.data.local.converters.Converters
import com.remodex.data.local.dao.ChangeSetDao
import com.remodex.data.local.dao.MessageDao
import com.remodex.data.local.dao.ThreadDao
import com.remodex.data.local.entity.ChangeSetEntity
import com.remodex.data.local.entity.MessageEntity
import com.remodex.data.local.entity.ThreadEntity

@Database(
    entities = [
        ThreadEntity::class,
        MessageEntity::class,
        ChangeSetEntity::class
    ],
    version = 2,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun threadDao(): ThreadDao
    abstract fun messageDao(): MessageDao
    abstract fun changeSetDao(): ChangeSetDao

    companion object {
        const val DATABASE_NAME = "remodex.db"
    }
}
