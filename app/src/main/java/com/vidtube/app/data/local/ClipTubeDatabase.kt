package com.vidtube.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [VideoMetaEntity::class],
    version = 1,
    exportSchema = true
)
abstract class VidTubeDatabase : RoomDatabase() {
    abstract fun videoMetaDao(): VideoMetaDao

    companion object {
        @Volatile
        private var INSTANCE: VidTubeDatabase? = null

        fun getInstance(context: Context): VidTubeDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    VidTubeDatabase::class.java,
                    "vidtube_database"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
