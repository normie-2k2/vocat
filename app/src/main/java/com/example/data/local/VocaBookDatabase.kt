package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        BookshelfEntity::class,
        BookEntity::class,
        WordEntity::class,
        ActivityLogEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class VocaBookDatabase : RoomDatabase() {
    abstract fun vocaBookDao(): VocaBookDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE words ADD COLUMN masteryStatus INTEGER NOT NULL DEFAULT 0")
                db.execSQL("UPDATE words SET masteryStatus = 1 WHERE isKnown = 1")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE words ADD COLUMN exampleTranslation TEXT NOT NULL DEFAULT ''")
            }
        }

        @Volatile
        private var INSTANCE: VocaBookDatabase? = null

        fun getInstance(context: Context): VocaBookDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    VocaBookDatabase::class.java,
                    "vocabook_local.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
