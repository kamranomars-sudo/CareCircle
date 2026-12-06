package com.example.carecircle

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [Task::class, CareEntry::class],
    version = 2,
    exportSchema = false
)
abstract class CareCircleDatabase : RoomDatabase() {

    abstract fun taskDao(): TaskDao
    abstract fun careEntryDao(): CareEntryDao

    companion object {
        val MIGRATION_1_2 = object : androidx.room.migration.Migration(1, 2) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE tasks ADD COLUMN notes TEXT NOT NULL DEFAULT ''")
                db.execSQL("CREATE TABLE IF NOT EXISTS care_entries (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, kind TEXT NOT NULL, title TEXT NOT NULL, detail TEXT NOT NULL, date TEXT NOT NULL, time TEXT NOT NULL, notes TEXT NOT NULL, extra TEXT NOT NULL)")
            }
        }

        @Volatile
        private var INSTANCE: CareCircleDatabase? = null

        fun getDatabase(context: Context): CareCircleDatabase {
            return INSTANCE ?: synchronized(this) {

                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    CareCircleDatabase::class.java,
                    "carecircle_database"
                ).addMigrations(MIGRATION_1_2).build()

                INSTANCE = instance
                instance
            }
        }
    }
}
