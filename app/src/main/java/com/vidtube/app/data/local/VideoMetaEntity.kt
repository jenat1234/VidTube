package com.vidtube.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "video_meta")
data class VideoMetaEntity(
    @PrimaryKey val videoId: Long,
    val lastPositionMs: Long = 0L,
    val durationMs: Long = 0L,
    val isFavorite: Boolean = false,
    val isWatchLater: Boolean = false,
    val lastPlayedAtMillis: Long = 0L
)
