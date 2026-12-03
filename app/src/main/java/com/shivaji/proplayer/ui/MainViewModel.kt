package com.shivaji.proplayer.ui

import android.app.Application
import android.content.Intent
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.shivaji.proplayer.ProPlayerApp
import com.shivaji.proplayer.data.local.PlayerSettings
import com.shivaji.proplayer.data.local.PlaylistEntity
import com.shivaji.proplayer.data.local.PlaylistItemEntity
import com.shivaji.proplayer.data.model.AudioItem
import com.shivaji.proplayer.data.model.FolderItem
import com.shivaji.proplayer.data.model.SortOption
import com.shivaji.proplayer.data.model.VideoItem
import com.shivaji.proplayer.ui.theme.AppThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as ProPlayerApp
    val repository = app.mediaRepository
    val settingsStore = app.settingsDataStore

    val settings: StateFlow<PlayerSettings> = settingsStore.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), PlayerSettings())

    private val _rawVideos = MutableStateFlow<List<VideoItem>>(emptyList())
    private val _rawAudio = MutableStateFlow<List<AudioItem>>(emptyList())
    val audioList: StateFlow<List<AudioItem>> = _rawAudio.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _sortOption = MutableStateFlow(SortOption.DATE_DESC)
    val sortOption: StateFlow<SortOption> = _sortOption.asStateFlow()

    private val _isGridView = MutableStateFlow(false)
    val isGridView: StateFlow<Boolean> = _isGridView.asStateFlow()

    // Merge scanned videos with Room watch history, favorites & hidden status
    val allVideos: StateFlow<List<VideoItem>> = combine(
        _rawVideos,
        repository.dao.observeAllHistory(),
        settings,
        _sortOption
    ) { scanned, historyList, currentSettings, sort ->
        val historyMap = historyList.associateBy { it.mediaPath }
        val merged = scanned.map { video ->
            val hist = historyMap[video.path]
            video.copy(
                lastPositionMs = hist?.lastPositionMs ?: 0L,
                lastPlayedAt = hist?.lastPlayedAt ?: 0L,
                isFavorite = hist?.isFavorite ?: false,
                isHidden = hist?.isHidden ?: false
            )
        }.filter { currentSettings.showHiddenVideos || !it.isHidden }

        when (sort) {
            SortOption.DATE_DESC -> merged.sortedByDescending { it.dateAddedSec }
            SortOption.DATE_ASC -> merged.sortedBy { it.dateAddedSec }
            SortOption.NAME_ASC -> merged.sortedBy { it.displayName.lowercase() }
            SortOption.NAME_DESC -> merged.sortedByDescending { it.displayName.lowercase() }
            SortOption.SIZE_DESC -> merged.sortedByDescending { it.sizeBytes }
            SortOption.DURATION_DESC -> merged.sortedByDescending { it.durationMs }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val continueWatching: StateFlow<List<VideoItem>> = combine(
        allVideos,
        repository.dao.observeContinueWatching()
    ) { videos, cwEntities ->
        val videoMap = videos.associateBy { it.path }
        cwEntities.mapNotNull { entity ->
            videoMap[entity.mediaPath]?.copy(
                lastPositionMs = entity.lastPositionMs,
                lastPlayedAt = entity.lastPlayedAt
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentHistory: StateFlow<List<VideoItem>> = combine(
        allVideos,
        repository.dao.observeRecentHistory()
    ) { videos, historyEntities ->
        val videoMap = videos.associateBy { it.path }
        historyEntities.mapNotNull { entity ->
            videoMap[entity.mediaPath]?.copy(
                lastPositionMs = entity.lastPositionMs,
                lastPlayedAt = entity.lastPlayedAt
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favoriteVideos: StateFlow<List<VideoItem>> = combine(
        allVideos
    ) { (videos) ->
        videos.filter { it.isFavorite }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val folders: StateFlow<List<FolderItem>> = combine(allVideos) { (videos) ->
        repository.groupByFolders(videos)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val playlists: StateFlow<List<PlaylistEntity>> = repository.dao.observePlaylists()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun refreshLibrary() {
        viewModelScope.launch {
            _isScanning.value = true
            _rawVideos.value = repository.scanAllVideos()
            _rawAudio.value = repository.scanAllAudio()
            _isScanning.value = false
        }
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setSortOption(option: SortOption) {
        _sortOption.value = option
    }

    fun toggleGridView() {
        _isGridView.value = !_isGridView.value
    }

    fun toggleFavorite(video: VideoItem) {
        viewModelScope.launch {
            val existing = repository.dao.getHistoryByPath(video.path)
            if (existing == null) {
                repository.savePlaybackProgress(
                    path = video.path,
                    uriString = video.uri.toString(),
                    title = video.displayName,
                    durationMs = video.durationMs,
                    positionMs = 0L
                )
            }
            repository.dao.setFavorite(video.path, !video.isFavorite)
        }
    }

    fun hideVideo(video: VideoItem, hide: Boolean = true) {
        viewModelScope.launch {
            val existing = repository.dao.getHistoryByPath(video.path)
            if (existing == null) {
                repository.savePlaybackProgress(
                    path = video.path,
                    uriString = video.uri.toString(),
                    title = video.displayName,
                    durationMs = video.durationMs,
                    positionMs = 0L
                )
            }
            repository.dao.setHidden(video.path, hide)
        }
    }

    fun clearSingleHistory(path: String) {
        viewModelScope.launch {
            repository.dao.clearSingleHistory(path)
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            repository.dao.clearAllHistory()
        }
    }

    fun deleteVideoFile(video: VideoItem, onResult: (Boolean) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            val deleted = runCatching {
                val file = File(video.path)
                val fileDeleted = if (file.exists()) file.delete() else false
                val rows = getApplication<Application>().contentResolver.delete(video.uri, null, null)
                fileDeleted || rows > 0
            }.getOrDefault(false)

            if (deleted) {
                refreshLibrary()
            }
            withContext(Dispatchers.Main) { onResult(deleted) }
        }
    }

    fun renameVideoFile(video: VideoItem, newNameWithoutExt: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            val success = runCatching {
                val oldFile = File(video.path)
                val ext = oldFile.extension
                val newFile = File(oldFile.parentFile, "$newNameWithoutExt.$ext")
                oldFile.renameTo(newFile)
            }.getOrDefault(false)

            if (success) {
                refreshLibrary()
            }
            withContext(Dispatchers.Main) { onResult(success) }
        }
    }

    fun shareVideo(video: VideoItem) {
        val context = getApplication<Application>()
        val shareUri = runCatching {
            FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                File(video.path)
            )
        }.getOrDefault(video.uri)

        val intent = Intent(Intent.ACTION_SEND).apply {
            type = video.mimeType
            putExtra(Intent.EXTRA_STREAM, shareUri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val chooser = Intent.createChooser(intent, "Share ${video.displayName}").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    fun createPlaylist(name: String) {
        viewModelScope.launch {
            if (name.isNotBlank()) {
                repository.dao.insertPlaylist(PlaylistEntity(name = name.trim()))
            }
        }
    }

    fun addVideoToPlaylist(playlistId: Long, video: VideoItem) {
        viewModelScope.launch {
            repository.dao.addItemToPlaylist(
                PlaylistItemEntity(
                    playlistId = playlistId,
                    mediaPath = video.path,
                    mediaUri = video.uri.toString(),
                    title = video.displayName,
                    durationMs = video.durationMs
                )
            )
        }
    }

    fun deletePlaylist(playlistId: Long) {
        viewModelScope.launch {
            repository.dao.deletePlaylistItems(playlistId)
            repository.dao.deletePlaylist(playlistId)
        }
    }

    fun updateTheme(mode: AppThemeMode) {
        viewModelScope.launch { settingsStore.updateTheme(mode) }
    }
}
