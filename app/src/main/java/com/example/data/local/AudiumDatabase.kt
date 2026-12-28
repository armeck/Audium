package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        PodcastEntity::class,
        FolderEntity::class,
        FolderPodcastCrossRef::class,
        EpisodeEntity::class,
        FolderEpisodeExclusionEntity::class,
    ],
    version = 3,
    exportSchema = false,
)
abstract class AudiumDatabase : RoomDatabase() {
    abstract fun audiumDao(): AudiumDao

    companion object {
        @Volatile
        private var INSTANCE: AudiumDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE folders ADD COLUMN colorKey TEXT NOT NULL DEFAULT 'default'",
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE podcasts ADD COLUMN introSkipSeconds INTEGER NOT NULL DEFAULT 0",
                )
            }
        }

        fun getInstance(context: Context): AudiumDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AudiumDatabase::class.java,
                    "audium.db",
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
