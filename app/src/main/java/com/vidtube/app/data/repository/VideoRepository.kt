package com.vidtube.app.data.repository

import android.content.Context
import com.vidtube.app.data.local.VidTubeDatabase
import com.vidtube.app.data.local.VideoMetaEntity
import com.vidtube.app.data.media.MediaVideoScanner
import com.vidtube.app.data.model.VideoItem
import kotlinx.coroutines.flow.Flow

class VideoRepository(
    private val context: Context,
    database: VidTubeDatabase
) {
    private val metaDao = database.videoMetaDao()

    fun observeAllMeta(): Flow<List<VideoMetaEntity>> = metaDao.observeAllMeta()

    suspend fun scanDeviceVideos(): List<VideoItem> = MediaVideoScanner.scanVideos(context)

    suspend fun getMeta(videoId: Long): VideoMetaEntity? = metaDao.getMeta(videoId)

    suspend fun savePlaybackProgress(videoId: Long, positionMs: Long, durationMs: Long) {
        val current = metaDao.getMeta(videoId) ?: VideoMetaEntity(videoId = videoId)
        val safePos = if (durationMs > 0L && positionMs >= durationMs - 2000L) 0L else positionMs.coerceAtLeast(0L)
        metaDao.upsert(
            current.copy(
                lastPositionMs = safePos,
                durationMs = durationMs.coerceAtLeast(0L),
                lastPlayedAtMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun toggleFavorite(videoId: Long) {
        val current = metaDao.getMeta(videoId) ?: VideoMetaEntity(videoId = videoId)
        metaDao.upsert(current.copy(isFavorite = !current.isFavorite))
    }

    suspend fun toggleWatchLater(videoId: Long) {
        val current = metaDao.getMeta(videoId) ?: VideoMetaEntity(videoId = videoId)
        metaDao.upsert(current.copy(isWatchLater = !current.isWatchLater))
    }

    suspend fun clearHistory() {
        metaDao.clearHistory()
    }
}
