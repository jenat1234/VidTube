package com.vidtube.app.data.media

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.LruCache
import android.util.Size
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object VideoThumbnailCache {
    private val memoryCache = object : LruCache<Long, Bitmap>(60) {}

    fun getCached(videoId: Long): Bitmap? = memoryCache.get(videoId)

    @Suppress("DEPRECATION")
    suspend fun loadThumbnail(context: Context, videoId: Long, uri: Uri): Bitmap? {
        memoryCache.get(videoId)?.let { return it }
        return withContext(Dispatchers.IO) {
            val bitmap = runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    context.contentResolver.loadThumbnail(uri, Size(480, 270), null)
                } else {
                    MediaStore.Video.Thumbnails.getThumbnail(
                        context.contentResolver,
                        videoId,
                        MediaStore.Video.Thumbnails.MINI_KIND,
                        null
                    )
                }
            }.getOrNull()
            if (bitmap != null) {
                memoryCache.put(videoId, bitmap)
            }
            bitmap
        }
    }
}
