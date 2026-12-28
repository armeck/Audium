package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        PodcastEntity::class,
        FolderEntity::class,
        FolderPodcastCrossRef::class,
        EpisodeEntity::class,
        FolderEpisodeExclusionEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class AudiumDatabase : RoomDatabase() {
    abstract fun audiumDao(): AudiumDao

    companion object {
        @Volatile
        private var INSTANCE: AudiumDatabase? = null

        fun getInstance(context: Context): AudiumDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AudiumDatabase::class.java,
                    "audium.db",
                ).build().also { INSTANCE = it }
            }
        }
    }
}
