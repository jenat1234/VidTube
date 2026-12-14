package com.vidtube.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface VideoMetaDao {
    @Query("SELECT * FROM video_meta")
    fun observeAllMeta(): Flow<List<VideoMetaEntity>>

    @Query("SELECT * FROM video_meta WHERE videoId = :videoId")
    suspend fun getMeta(videoId: Long): VideoMetaEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(meta: VideoMetaEntity)

    @Query("UPDATE video_meta SET lastPlayedAtMillis = 0, lastPositionMs = 0")
    suspend fun clearHistory()
}
