package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        BookshelfEntity::class,
        BookEntity::class,
        WordEntity::class,
        ActivityLogEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class VocaBookDatabase : RoomDatabase() {
    abstract fun vocaBookDao(): VocaBookDao

    companion object {
        @Volatile
        private var INSTANCE: VocaBookDatabase? = null

        fun getInstance(context: Context): VocaBookDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    VocaBookDatabase::class.java,
                    "vocabook_local.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
