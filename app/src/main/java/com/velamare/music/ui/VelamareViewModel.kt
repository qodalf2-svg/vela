package com.velamare.music.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.velamare.music.AppContainer
import com.velamare.music.data.CatalogSeed
import com.velamare.music.domain.model.HomeFilter
import com.velamare.music.domain.model.LyricLine
import com.velamare.music.domain.model.NavTabId
import com.velamare.music.domain.model.RepeatMode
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
        get() = likedTrackIds.mapNotNull { knownTracks[it] }

    val filteredRecentTracks: List<Track>
        get() {
            val pool = when (selectedFilter) {
                HomeFilter.DOWNLOADS -> localTracks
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

    init {
        observePlayback()
        observeActiveTrackLyrics()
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
        _uiState.update { state ->
            val next = if (state.likedTrackIds.contains(trackId)) {
                state.likedTrackIds - trackId
            } else {
                state.likedTrackIds + trackId
            }
            state.copy(likedTrackIds = next)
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
