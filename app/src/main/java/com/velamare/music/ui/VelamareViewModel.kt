package com.velamare.music.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.velamare.music.AppContainer
import com.velamare.music.data.CatalogSeed
import com.velamare.music.data.local.DownloadState
import com.velamare.music.data.offline.DownloadedTrackItem
import com.velamare.music.data.repository.HistoryEntry
import com.velamare.music.data.repository.PlaylistSummary
import com.velamare.music.domain.model.HomeFilter
import com.velamare.music.domain.model.LyricLine
import com.velamare.music.domain.model.NavTabId
import com.velamare.music.domain.model.Track
import com.velamare.music.domain.model.VelaGenreMode
import com.velamare.music.domain.model.VelaGenreTheme
import com.velamare.music.domain.model.nextGenreMode
import com.velamare.music.domain.model.resolveGenreTheme
import com.velamare.music.player.PlaybackSnapshot
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface SearchUiState {
    data object Idle : SearchUiState
    data object Loading : SearchUiState
    data class Results(val tracks: List<Track>) : SearchUiState
    data class Empty(val query: String) : SearchUiState
    data class Error(val message: String) : SearchUiState
}

data class VelamareUiState(
    val selectedTab: NavTabId = NavTabId.HOME,
    val isPlayerOpen: Boolean = false,
    val selectedFilter: HomeFilter = HomeFilter.ALL,
    val genreMode: VelaGenreMode = VelaGenreMode.AUTO,
    val playback: PlaybackSnapshot = PlaybackSnapshot(),
    val recentlyPlayed: List<Track> = CatalogSeed.initialTracks.drop(1),
    val likedTrackIds: Set<String> = CatalogSeed.initialLikedIds,
    val likedTracksFromDb: List<Track> = emptyList(),
    val historyEntries: List<HistoryEntry> = emptyList(),
    val playlists: List<PlaylistSummary> = emptyList(),
    val selectedPlaylistId: Long? = null,
    val selectedPlaylistTracks: List<Track> = emptyList(),
    val playlistPickerTrack: Track? = null,
    val isCreatePlaylistDialogOpen: Boolean = false,
    val downloads: List<DownloadedTrackItem> = emptyList(),
    val downloadedTrackIds: Set<String> = emptySet(),
    val activeDownloadProgress: Map<String, Float> = emptyMap(),
    val totalDownloadedBytes: Long = 0L,
    val streamCacheBytes: Long = 0L,
    val knownTracks: Map<String, Track> = CatalogSeed.initialTracks.associateBy { it.id },
    val localTracks: List<Track> = emptyList(),
    val hasLocalAudioPermission: Boolean = false,
    val lyrics: List<LyricLine> = CatalogSeed.fallbackLyrics[CatalogSeed.initialTracks.first().id].orEmpty(),
    val searchQuery: String = "",
    val searchState: SearchUiState = SearchUiState.Idle,
    val isQueueSheetOpen: Boolean = false,
    val isLyricsSheetOpen: Boolean = false,
) {
    val activeTrack: Track
        get() = playback.currentTrack ?: CatalogSeed.initialTracks.first()

    val activeGenreTheme: VelaGenreTheme
        get() = resolveGenreTheme(activeTrack, genreMode)

    val isCurrentTrackLiked: Boolean
        get() = likedTrackIds.contains(activeTrack.id)

    val likedTracks: List<Track>
        get() = if (likedTracksFromDb.isNotEmpty() || likedTrackIds.isEmpty()) {
            likedTracksFromDb
        } else {
            likedTrackIds.mapNotNull { knownTracks[it] }
        }

    val downloadedTracks: List<Track>
        get() = downloads
            .filter { it.state == DownloadState.COMPLETED }
            .map { it.track }

    val selectedPlaylist: PlaylistSummary?
        get() = selectedPlaylistId?.let { id -> playlists.firstOrNull { it.id == id } }

    val filteredRecentTracks: List<Track>
        get() {
            val pool = when (selectedFilter) {
                HomeFilter.DOWNLOADS -> (downloadedTracks + localTracks).distinctBy { it.id }
                HomeFilter.ALL -> recentlyPlayed
                else -> (recentlyPlayed + CatalogSeed.initialTracks).distinctBy { it.id }
                    .filter { it.moodTags.contains(selectedFilter) }
            }
            return pool.take(4)
        }

    val upNextTracks: List<Track>
        get() {
            val q = playback.queue
            if (q.size <= 1) return q
            val cur = playback.currentIndex.coerceIn(0, q.lastIndex)
            val after = q.drop(cur + 1)
            val before = q.take(cur)
            return (after + before).ifEmpty { q }
        }
}

class VelamareViewModel(
    private val container: AppContainer,
) : ViewModel() {

    private val _uiState = MutableStateFlow(VelamareUiState())
    val uiState: StateFlow<VelamareUiState> = _uiState.asStateFlow()

    private var searchJob: Job? = null
    private var playlistTracksJob: Job? = null

    init {
        seedLibrary()
        observePlayback()
        observePlayedEvents()
        observeActiveTrackLyrics()
        observeLibraryData()
        observeOfflineData()
    }

    private fun seedLibrary() {
        viewModelScope.launch {
            runCatching { container.libraryRepository.seedDefaultsIfNeeded() }
            runCatching { container.audioCacheManager.refreshCacheSize() }
        }
    }

    private fun observePlayback() {
        viewModelScope.launch {
            container.playerController.snapshot.collectLatest { snap ->
                _uiState.update { state ->
                    val updatedKnown = state.knownTracks.toMutableMap()
                    snap.queue.forEach { updatedKnown[it.id] = it }
                    state.copy(
                        playback = snap,
                        knownTracks = updatedKnown,
                    )
                }
            }
        }
    }

    private fun observePlayedEvents() {
        viewModelScope.launch {
            container.playerController.playedEvents.collect { track ->
                runCatching { container.libraryRepository.recordPlay(track) }
                runCatching { container.audioCacheManager.refreshCacheSize() }
            }
        }
    }

    private fun observeLibraryData() {
        viewModelScope.launch {
            container.libraryRepository.likedTracks.collectLatest { liked ->
                _uiState.update { state ->
                    val updatedKnown = state.knownTracks.toMutableMap()
                    liked.forEach { updatedKnown[it.id] = it }
                    state.copy(
                        likedTracksFromDb = liked,
                        knownTracks = updatedKnown,
                    )
                }
            }
        }

        viewModelScope.launch {
            container.libraryRepository.likedTrackIds.collectLatest { ids ->
                _uiState.update { it.copy(likedTrackIds = ids) }
            }
        }

        viewModelScope.launch {
            container.libraryRepository.recentHistory.collectLatest { history ->
                _uiState.update { state ->
                    val updatedKnown = state.knownTracks.toMutableMap()
                    history.forEach { updatedKnown[it.track.id] = it.track }
                    val distinctRecent = history
                        .map { it.track }
                        .distinctBy { it.id }
                        .take(8)
                    state.copy(
                        historyEntries = history,
                        recentlyPlayed = if (distinctRecent.isNotEmpty()) distinctRecent else state.recentlyPlayed,
                        knownTracks = updatedKnown,
                    )
                }
            }
        }

        viewModelScope.launch {
            container.libraryRepository.playlists.collectLatest { list ->
                _uiState.update { state ->
                    val selectedStillExists = state.selectedPlaylistId?.let { sel ->
                        list.any { it.id == sel }
                    } ?: true
                    state.copy(
                        playlists = list,
                        selectedPlaylistId = if (selectedStillExists) state.selectedPlaylistId else null,
                        selectedPlaylistTracks = if (selectedStillExists) state.selectedPlaylistTracks else emptyList(),
                    )
                }
            }
        }
    }

    private fun observeOfflineData() {
        viewModelScope.launch {
            container.audioDownloadManager.downloads.collectLatest { items ->
                _uiState.update { state ->
                    val updatedKnown = state.knownTracks.toMutableMap()
                    items.forEach { updatedKnown[it.track.id] = it.track }
                    state.copy(
                        downloads = items,
                        knownTracks = updatedKnown,
                    )
                }
            }
        }

        viewModelScope.launch {
            container.audioDownloadManager.downloadedTrackIds.collectLatest { ids ->
                _uiState.update { it.copy(downloadedTrackIds = ids) }
            }
        }

        viewModelScope.launch {
            container.audioDownloadManager.activeProgress.collectLatest { prog ->
                _uiState.update { it.copy(activeDownloadProgress = prog) }
            }
        }

        viewModelScope.launch {
            container.audioDownloadManager.totalDownloadedBytes.collectLatest { bytes ->
                _uiState.update { it.copy(totalDownloadedBytes = bytes) }
            }
        }

        viewModelScope.launch {
            container.audioCacheManager.cacheSizeBytes.collectLatest { bytes ->
                _uiState.update { it.copy(streamCacheBytes = bytes) }
            }
        }
    }

    private fun observeActiveTrackLyrics() {
        viewModelScope.launch {
            container.playerController.snapshot
                .map { it.currentTrack }
                .distinctUntilChanged { a, b -> a?.id == b?.id }
                .collectLatest { track ->
                    if (track == null) return@collectLatest
                    val fallback = CatalogSeed.fallbackLyrics[track.id].orEmpty()
                    _uiState.update { it.copy(lyrics = fallback) }
                    val fetched = container.lyricsSource.fetchLyrics(track)
                    if (fetched.isNotEmpty()) {
                        _uiState.update { state ->
                            if (state.activeTrack.id == track.id) state.copy(lyrics = fetched) else state
                        }
                    }
                }
        }
    }

    fun selectTab(tab: NavTabId) {
        _uiState.update {
            it.copy(
                selectedTab = tab,
                isPlayerOpen = false,
            )
        }
        if (tab == NavTabId.PROFILE || tab == NavTabId.LIBRARY) {
            viewModelScope.launch {
                runCatching { container.audioCacheManager.refreshCacheSize() }
            }
        }
    }

    fun openPlayer() {
        _uiState.update { it.copy(isPlayerOpen = true) }
    }

    fun closePlayer() {
        _uiState.update { it.copy(isPlayerOpen = false) }
    }

    fun selectHomeFilter(filter: HomeFilter) {
        _uiState.update { it.copy(selectedFilter = filter) }
    }

    fun cycleGenreMode() {
        _uiState.update { it.copy(genreMode = nextGenreMode(it.genreMode)) }
    }

    fun setGenreMode(mode: VelaGenreMode) {
        _uiState.update { it.copy(genreMode = mode) }
    }

    fun playTrack(track: Track, queue: List<Track>? = null, openPlayerAfter: Boolean = false) {
        _uiState.update { state ->
            val updatedRecent = (listOf(track) + state.recentlyPlayed.filter { it.id != track.id }).take(8)
            val updatedKnown = state.knownTracks + (track.id to track)
            state.copy(
                recentlyPlayed = updatedRecent,
                knownTracks = updatedKnown,
                isPlayerOpen = if (openPlayerAfter) true else state.isPlayerOpen,
            )
        }
        container.playerController.playTrack(track, queue)
    }

    fun togglePlayPause() = container.playerController.togglePlayPause()
    fun seekTo(ms: Long) = container.playerController.seekTo(ms)
    fun skipNext() = container.playerController.skipNext()
    fun skipPrevious() = container.playerController.skipPrevious()
    fun toggleShuffle() = container.playerController.toggleShuffle()
    fun cycleRepeatMode() = container.playerController.cycleRepeatMode()
    fun dismissPlaybackError() = container.playerController.clearError()

    fun toggleLike(trackId: String = _uiState.value.activeTrack.id) {
        val state = _uiState.value
        val track = state.knownTracks[trackId]
            ?: state.playback.queue.firstOrNull { it.id == trackId }
            ?: state.activeTrack.takeIf { it.id == trackId }
            ?: return

        viewModelScope.launch {
            runCatching { container.libraryRepository.toggleLike(track) }
        }
    }

    fun toggleLikeTrack(track: Track) {
        viewModelScope.launch {
            runCatching { container.libraryRepository.toggleLike(track) }
        }
    }

    // --- Playlists & History (Room) ---

    fun openPlaylist(playlistId: Long) {
        _uiState.update { it.copy(selectedPlaylistId = playlistId, selectedPlaylistTracks = emptyList()) }
        playlistTracksJob?.cancel()
        playlistTracksJob = viewModelScope.launch {
            container.libraryRepository.observePlaylistTracks(playlistId).collectLatest { tracks ->
                _uiState.update { state ->
                    val updatedKnown = state.knownTracks.toMutableMap()
                    tracks.forEach { updatedKnown[it.id] = it }
                    state.copy(
                        selectedPlaylistTracks = tracks,
                        knownTracks = updatedKnown,
                    )
                }
            }
        }
    }

    fun closePlaylist() {
        playlistTracksJob?.cancel()
        playlistTracksJob = null
        _uiState.update { it.copy(selectedPlaylistId = null, selectedPlaylistTracks = emptyList()) }
    }

    fun openCreatePlaylistDialog() {
        _uiState.update { it.copy(isCreatePlaylistDialogOpen = true) }
    }

    fun closeCreatePlaylistDialog() {
        _uiState.update { it.copy(isCreatePlaylistDialogOpen = false) }
    }

    fun createPlaylist(name: String, description: String = "", addTrackAfter: Track? = null) {
        viewModelScope.launch {
            val newId = runCatching { container.libraryRepository.createPlaylist(name, description) }.getOrNull()
            if (newId != null && addTrackAfter != null) {
                runCatching { container.libraryRepository.addTrackToPlaylist(newId, addTrackAfter) }
            }
            _uiState.update {
                it.copy(
                    isCreatePlaylistDialogOpen = false,
                    playlistPickerTrack = if (addTrackAfter != null) null else it.playlistPickerTrack,
                )
            }
        }
    }

    fun renamePlaylist(playlistId: Long, newName: String) {
        viewModelScope.launch {
            runCatching { container.libraryRepository.renamePlaylist(playlistId, newName) }
        }
    }

    fun deletePlaylist(playlistId: Long) {
        viewModelScope.launch {
            runCatching { container.libraryRepository.deletePlaylist(playlistId) }
            if (_uiState.value.selectedPlaylistId == playlistId) {
                closePlaylist()
            }
        }
    }

    fun openAddToPlaylist(track: Track) {
        _uiState.update { it.copy(playlistPickerTrack = track) }
    }

    fun closeAddToPlaylist() {
        _uiState.update { it.copy(playlistPickerTrack = null) }
    }

    fun addTrackToPlaylist(playlistId: Long, track: Track) {
        viewModelScope.launch {
            runCatching { container.libraryRepository.addTrackToPlaylist(playlistId, track) }
            _uiState.update { it.copy(playlistPickerTrack = null) }
        }
    }

    fun removeTrackFromPlaylist(playlistId: Long, trackId: String) {
        viewModelScope.launch {
            runCatching { container.libraryRepository.removeTrackFromPlaylist(playlistId, trackId) }
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            runCatching { container.libraryRepository.clearHistory() }
        }
    }

    // --- Offline Downloads & Stream Cache ---

    fun downloadTrack(track: Track) {
        container.audioDownloadManager.downloadTrack(track)
    }

    fun cancelDownload(trackId: String) {
        container.audioDownloadManager.cancelDownload(trackId)
    }

    fun deleteDownload(trackId: String) {
        viewModelScope.launch {
            runCatching { container.audioDownloadManager.deleteDownload(trackId) }
        }
    }

    fun clearStreamCache() {
        viewModelScope.launch {
            runCatching { container.audioCacheManager.clearStreamCache() }
        }
    }

    fun clearAllDownloads() {
        viewModelScope.launch {
            runCatching { container.audioDownloadManager.clearAllDownloads() }
        }
    }

    fun openQueueSheet() = _uiState.update { it.copy(isQueueSheetOpen = true) }
    fun closeQueueSheet() = _uiState.update { it.copy(isQueueSheetOpen = false) }
    fun openLyricsSheet() = _uiState.update { it.copy(isLyricsSheetOpen = true) }
    fun closeLyricsSheet() = _uiState.update { it.copy(isLyricsSheetOpen = false) }

    fun onSearchQueryChange(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
        searchJob?.cancel()
        if (query.trim().isEmpty()) {
            _uiState.update { it.copy(searchState = SearchUiState.Idle) }
            return
        }
        searchJob = viewModelScope.launch {
            delay(380L)
            executeSearch(query)
        }
    }

    fun submitSearch() {
        val q = _uiState.value.searchQuery
        if (q.trim().isEmpty()) return
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            executeSearch(q)
        }
    }

    private suspend fun executeSearch(query: String) {
        val trimmed = query.trim()
        _uiState.update { it.copy(searchState = SearchUiState.Loading) }
        val localMatches = if (_uiState.value.hasLocalAudioPermission) {
            runCatching { container.localSource.search(trimmed) }.getOrDefault(emptyList())
        } else {
            emptyList()
        }

        val remoteResult = runCatching { container.innerTubeSource.search(trimmed) }
        val combined = (remoteResult.getOrDefault(emptyList()) + localMatches).distinctBy { it.id }

        if (combined.isNotEmpty()) {
            _uiState.update { state ->
                val updatedKnown = state.knownTracks.toMutableMap()
                combined.forEach { updatedKnown[it.id] = it }
                state.copy(
                    searchState = SearchUiState.Results(combined),
                    knownTracks = updatedKnown,
                )
            }
        } else if (remoteResult.isFailure) {
            _uiState.update {
                it.copy(
                    searchState = SearchUiState.Error(
                        remoteResult.exceptionOrNull()?.localizedMessage ?: "Network error while searching.",
                    ),
                )
            }
        } else {
            _uiState.update { it.copy(searchState = SearchUiState.Empty(trimmed)) }
        }
    }

    fun onLocalAudioPermissionChanged(granted: Boolean) {
        _uiState.update { it.copy(hasLocalAudioPermission = granted) }
        if (granted) {
            refreshLocalAudio()
        }
    }

    fun refreshLocalAudio() {
        viewModelScope.launch {
            val loaded = container.localSource.loadDeviceAudio()
            _uiState.update { state ->
                val updatedKnown = state.knownTracks.toMutableMap()
                loaded.forEach { updatedKnown[it.id] = it }
                state.copy(
                    localTracks = loaded,
                    knownTracks = updatedKnown,
                )
            }
        }
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return VelamareViewModel(container) as T
                }
            }
    }
}
