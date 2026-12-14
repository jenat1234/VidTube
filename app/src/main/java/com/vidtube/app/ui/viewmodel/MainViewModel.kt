package com.vidtube.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.vidtube.app.VidTubeApplication
import com.vidtube.app.data.local.VideoMetaEntity
import com.vidtube.app.data.model.VideoItem
import com.vidtube.app.data.preferences.ThemeMode
import com.vidtube.app.data.preferences.UserPreferences
import com.vidtube.app.data.repository.VideoRepository
import com.vidtube.app.player.VideoPlayerController
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(
    private val repository: VideoRepository,
    val userPreferences: UserPreferences,
    val playerController: VideoPlayerController
) : ViewModel() {

    private val _videos = MutableStateFlow<List<VideoItem>>(emptyList())
    val videos: StateFlow<List<VideoItem>> = _videos.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedFilter = MutableStateFlow(FILTER_ALL)
    val selectedFilter: StateFlow<String> = _selectedFilter.asStateFlow()

    val metaMap: StateFlow<Map<Long, VideoMetaEntity>> = repository.observeAllMeta()
        .map { list -> list.associateBy { it.videoId } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val folderNames: StateFlow<List<String>> = _videos
        .map { list -> list.map { it.folderName }.distinct().sorted() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val filteredVideos: StateFlow<List<VideoItem>> = combine(
        _videos,
        metaMap,
        _searchQuery,
        _selectedFilter
    ) { allVideos, meta, query, filter ->
        val byFilter = when (filter) {
            FILTER_ALL -> allVideos
            FILTER_RECENT -> {
                allVideos
                    .filter { (meta[it.id]?.lastPlayedAtMillis ?: 0L) > 0L }
                    .sortedByDescending { meta[it.id]?.lastPlayedAtMillis ?: 0L }
            }
            FILTER_WATCH_LATER -> allVideos.filter { meta[it.id]?.isWatchLater == true }
            FILTER_FAVORITES -> allVideos.filter { meta[it.id]?.isFavorite == true }
            else -> allVideos.filter { it.folderName.equals(filter, ignoreCase = true) }
        }

        val q = query.trim()
        if (q.isEmpty()) {
            byFilter
        } else {
            byFilter.filter {
                it.title.contains(q, ignoreCase = true) ||
                    it.folderName.contains(q, ignoreCase = true)
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val foldersWithVideos: StateFlow<List<Pair<String, List<VideoItem>>>> = _videos
        .map { list ->
            list.groupBy { it.folderName }
                .entries
                .sortedByDescending { it.value.size }
                .map { it.key to it.value }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val historyVideos: StateFlow<List<VideoItem>> = combine(_videos, metaMap) { all, meta ->
        all.filter { (meta[it.id]?.lastPlayedAtMillis ?: 0L) > 0L }
            .sortedByDescending { meta[it.id]?.lastPlayedAtMillis ?: 0L }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favoriteVideos: StateFlow<List<VideoItem>> = combine(_videos, metaMap) { all, meta ->
        all.filter { meta[it.id]?.isFavorite == true }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val watchLaterVideos: StateFlow<List<VideoItem>> = combine(_videos, metaMap) { all, meta ->
        all.filter { meta[it.id]?.isWatchLater == true }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun refreshVideos() {
        viewModelScope.launch {
            _isScanning.value = true
            _videos.value = repository.scanDeviceVideos()
            _isScanning.value = false
        }
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setSelectedFilter(filter: String) {
        _selectedFilter.value = filter
    }

    fun toggleFavorite(videoId: Long) {
        viewModelScope.launch { repository.toggleFavorite(videoId) }
    }

    fun toggleWatchLater(videoId: Long) {
        viewModelScope.launch { repository.toggleWatchLater(videoId) }
    }

    fun clearHistory() {
        viewModelScope.launch { repository.clearHistory() }
    }

    fun setThemeMode(mode: ThemeMode) = userPreferences.setThemeMode(mode)
    fun setAutoplayNext(enabled: Boolean) = userPreferences.setAutoplayNext(enabled)
    fun setResumePlayback(enabled: Boolean) = userPreferences.setResumePlayback(enabled)
    fun setDefaultSpeed(speed: Float) = userPreferences.setDefaultSpeed(speed)

    companion object {
        const val FILTER_ALL = "ALL"
        const val FILTER_RECENT = "RECENT"
        const val FILTER_WATCH_LATER = "WATCH_LATER"
        const val FILTER_FAVORITES = "FAVORITES"
    }
}

class MainViewModelFactory(
    private val app: VidTubeApplication
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(MainViewModel::class.java)) {
            return MainViewModel(app.repository, app.userPreferences, app.playerController) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
