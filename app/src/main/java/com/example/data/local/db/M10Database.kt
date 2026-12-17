package com.example.data.local.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        DeviceEntity::class,
        ActivityEventEntity::class,
        AiMessageEntity::class,
        TransferEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class M10Database : RoomDatabase() {
    abstract fun deviceDao(): DeviceDao
    abstract fun activityDao(): ActivityDao
    abstract fun aiHistoryDao(): AiHistoryDao
    abstract fun transferDao(): TransferDao

    companion object {
        fun build(context: Context): M10Database =
            Room.databaseBuilder(
                context.applicationContext,
                M10Database::class.java,
                "m10_ecosystem.db"
            ).build()
    }
}
