package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        ChatMessageEntity::class,
        MemoryEntity::class,
        PaytmTransactionEntity::class,
        PlaylistTrackEntity::class,
        NotificationLogEntity::class,
        SecurityEventEntity::class,
        BrowserBookmarkEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class BhavishyaDatabase : RoomDatabase() {
    abstract fun chatDao(): ChatDao
    abstract fun memoryDao(): MemoryDao
    abstract fun paytmDao(): PaytmDao
    abstract fun playlistDao(): PlaylistDao
    abstract fun notificationDao(): NotificationDao
    abstract fun securityEventDao(): SecurityEventDao
    abstract fun browserBookmarkDao(): BrowserBookmarkDao

    companion object {
        @Volatile
        private var INSTANCE: BhavishyaDatabase? = null

        fun getInstance(context: Context): BhavishyaDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    BhavishyaDatabase::class.java,
                    "bhavishya_ai.db",
                ).fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
    }
}
