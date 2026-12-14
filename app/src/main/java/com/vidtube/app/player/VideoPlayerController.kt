package com.vidtube.app.player

import android.content.Context
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.vidtube.app.data.model.VideoItem
import com.vidtube.app.data.preferences.UserPreferences
import com.vidtube.app.data.repository.VideoRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class VideoPlayerController(
    context: Context,
    private val repository: VideoRepository,
    private val userPreferences: UserPreferences
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var progressJob: Job? = null

    val exoPlayer: ExoPlayer = ExoPlayer.Builder(context.applicationContext)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(C.USAGE_MEDIA)
                .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                .build(),
            true
        )
        .setHandleAudioBecomingNoisy(true)
        .build()

    private val _currentVideo = MutableStateFlow<VideoItem?>(null)
    val currentVideo: StateFlow<VideoItem?> = _currentVideo.asStateFlow()

    private val _queue = MutableStateFlow<List<VideoItem>>(emptyList())
    val queue: StateFlow<List<VideoItem>> = _queue.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _positionMs = MutableStateFlow(0L)
    val positionMs: StateFlow<Long> = _positionMs.asStateFlow()

    private val _durationMs = MutableStateFlow(0L)
    val durationMs: StateFlow<Long> = _durationMs.asStateFlow()

    private val _playbackSpeed = MutableStateFlow(userPreferences.defaultSpeed.value)
    val playbackSpeed: StateFlow<Float> = _playbackSpeed.asStateFlow()

    private val _isLooping = MutableStateFlow(false)
    val isLooping: StateFlow<Boolean> = _isLooping.asStateFlow()

    private val _isPlayerExpanded = MutableStateFlow(false)
    val isPlayerExpanded: StateFlow<Boolean> = _isPlayerExpanded.asStateFlow()

    init {
        exoPlayer.playbackParameters = PlaybackParameters(_playbackSpeed.value)
        exoPlayer.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                _isPlaying.value = isPlaying
                if (isPlaying) {
                    startProgressLoop()
                } else {
                    persistCurrentPosition()
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY) {
                    _durationMs.value = exoPlayer.duration.coerceAtLeast(0L)
                } else if (playbackState == Player.STATE_ENDED) {
                    persistCurrentPosition()
                    if (!_isLooping.value && userPreferences.autoplayNext.value) {
                        playNext()
                    }
                }
            }
        })
    }

    fun playVideo(video: VideoItem, playlist: List<VideoItem>) {
        persistCurrentPosition()
        _queue.value = playlist
        _currentVideo.value = video
        _isPlayerExpanded.value = true

        scope.launch {
            val savedPos = if (userPreferences.resumePlayback.value) {
                repository.getMeta(video.id)?.lastPositionMs ?: 0L
            } else {
                0L
            }

            val mediaItem = MediaItem.fromUri(video.uri)
            exoPlayer.setMediaItem(mediaItem)
            exoPlayer.prepare()
            if (savedPos > 1500L && (video.durationMs <= 0L || savedPos < video.durationMs - 3000L)) {
                exoPlayer.seekTo(savedPos)
            }
            exoPlayer.playbackParameters = PlaybackParameters(_playbackSpeed.value)
            exoPlayer.playWhenReady = true
            _durationMs.value = video.durationMs
            _positionMs.value = savedPos
            repository.savePlaybackProgress(video.id, savedPos, video.durationMs)
        }
    }

    fun togglePlayPause() {
        if (exoPlayer.isPlaying) {
            exoPlayer.pause()
        } else {
            if (exoPlayer.playbackState == Player.STATE_ENDED) {
                exoPlayer.seekTo(0L)
            }
            exoPlayer.play()
        }
    }

    fun seekTo(positionMs: Long) {
        val clamped = positionMs.coerceIn(0L, _durationMs.value.coerceAtLeast(1L))
        exoPlayer.seekTo(clamped)
        _positionMs.value = clamped
    }

    fun seekBy(deltaMs: Long) {
        seekTo(exoPlayer.currentPosition + deltaMs)
    }

    fun playNext(): Boolean {
        val current = _currentVideo.value ?: return false
        val list = _queue.value
        val index = list.indexOfFirst { it.id == current.id }
        if (index in 0 until list.lastIndex) {
            playVideo(list[index + 1], list)
            return true
        }
        return false
    }

    fun playPrevious(): Boolean {
        if (exoPlayer.currentPosition > 4000L) {
            seekTo(0L)
            return true
        }
        val current = _currentVideo.value ?: return false
        val list = _queue.value
        val index = list.indexOfFirst { it.id == current.id }
        if (index > 0) {
            playVideo(list[index - 1], list)
            return true
        }
        return false
    }

    fun setPlaybackSpeed(speed: Float) {
        val safe = speed.coerceIn(0.5f, 2.0f)
        _playbackSpeed.value = safe
        exoPlayer.playbackParameters = PlaybackParameters(safe)
    }

    fun toggleLoop() {
        val next = !_isLooping.value
        _isLooping.value = next
        exoPlayer.repeatMode = if (next) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
    }

    fun expandPlayer() {
        if (_currentVideo.value != null) {
            _isPlayerExpanded.value = true
        }
    }

    fun minimizePlayer() {
        _isPlayerExpanded.value = false
    }

    fun closePlayer() {
        persistCurrentPosition()
        progressJob?.cancel()
        exoPlayer.stop()
        exoPlayer.clearMediaItems()
        _currentVideo.value = null
        _isPlayerExpanded.value = false
        _isPlaying.value = false
        _positionMs.value = 0L
        _durationMs.value = 0L
    }

    private fun startProgressLoop() {
        progressJob?.cancel()
        progressJob = scope.launch {
            var tick = 0
            while (isActive && exoPlayer.isPlaying) {
                val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
                val dur = exoPlayer.duration.coerceAtLeast(_durationMs.value)
                _positionMs.value = pos
                _durationMs.value = dur
                tick++
                if (tick % 6 == 0) {
                    val vid = _currentVideo.value
                    if (vid != null) {
                        launch(Dispatchers.IO) {
                            repository.savePlaybackProgress(vid.id, pos, dur)
                        }
                    }
                }
                delay(500L)
            }
        }
    }

    private fun persistCurrentPosition() {
        val vid = _currentVideo.value ?: return
        val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
        val dur = exoPlayer.duration.coerceAtLeast(vid.durationMs)
        scope.launch(Dispatchers.IO) {
            repository.savePlaybackProgress(vid.id, pos, dur)
        }
    }
}
