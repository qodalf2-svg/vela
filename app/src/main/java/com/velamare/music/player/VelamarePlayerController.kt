package com.velamare.music.player

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import androidx.annotation.OptIn
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.velamare.music.data.CatalogSeed
import com.velamare.music.data.source.InnerTubeMusicSource
import com.velamare.music.data.source.LocalMediaSource
import com.velamare.music.domain.model.RepeatMode
import com.velamare.music.domain.model.SourceType
import com.velamare.music.domain.model.Track
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class PlaybackSnapshot(
    val queue: List<Track> = CatalogSeed.initialTracks,
    val currentIndex: Int = 0,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = CatalogSeed.initialTracks.first().durationMs,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.OFF,
    val errorMessage: String? = null,
) {
    val currentTrack: Track?
        get() = queue.getOrNull(currentIndex)
}

class VelamarePlayerController(
    private val context: Context,
    private val innerTubeSource: InnerTubeMusicSource,
    private val localSource: LocalMediaSource,
    private val offlineUriResolver: suspend (String) -> String? = { null },
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _snapshot = MutableStateFlow(PlaybackSnapshot())
    val snapshot: StateFlow<PlaybackSnapshot> = _snapshot.asStateFlow()

    private val _playedEvents = MutableSharedFlow<Track>(extraBufferCapacity = 16)
    val playedEvents: SharedFlow<Track> = _playedEvents.asSharedFlow()

    private val resolvedUrlCache = mutableMapOf<String, String>()
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController: MediaController? = null
    private var playJob: Job? = null
    private var positionTickerJob: Job? = null
    private var hasLoadedCurrentTrack = false

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _snapshot.update { it.copy(isPlaying = isPlaying) }
            if (isPlaying) startPositionTicker() else stopPositionTicker()
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            val ctrl = mediaController ?: return
            val buffering = playbackState == Player.STATE_BUFFERING
            val realDuration = ctrl.duration.takeIf { it > 0L }
            _snapshot.update { state ->
                state.copy(
                    isBuffering = buffering,
                    durationMs = realDuration ?: state.currentTrack?.durationMs ?: state.durationMs,
                    positionMs = ctrl.currentPosition.coerceAtLeast(0L),
                )
            }
            if (playbackState == Player.STATE_ENDED) {
                handleTrackEnded()
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            _snapshot.update {
                it.copy(
                    isPlaying = false,
                    isBuffering = false,
                    errorMessage = "Playback failed (${error.errorCodeName}). Tap Play to retry.",
                )
            }
        }
    }

    init {
        connectController()
    }

    private fun connectController() {
        val token = SessionToken(context, ComponentName(context, VelamarePlaybackService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        controllerFuture = future
        future.addListener(
            {
                runCatching {
                    val controller = future.get()
                    mediaController = controller
                    controller.addListener(playerListener)
                }
            },
            ContextCompat.getMainExecutor(context),
        )
    }

    fun playTrack(track: Track, newQueue: List<Track>? = null) {
        val queue = newQueue?.takeIf { it.isNotEmpty() } ?: run {
            val existing = _snapshot.value.queue
            if (existing.any { it.id == track.id }) existing else listOf(track) + existing
        }
        val idx = queue.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
        _snapshot.update {
            it.copy(
                queue = queue,
                currentIndex = idx,
                positionMs = 0L,
                durationMs = track.durationMs.coerceAtLeast(1L),
                isBuffering = true,
                errorMessage = null,
            )
        }
        loadAndPlay(track)
    }

    fun togglePlayPause() {
        val state = _snapshot.value
        val ctrl = mediaController
        val current = state.currentTrack ?: return

        if (!hasLoadedCurrentTrack || ctrl == null || ctrl.mediaItemCount == 0) {
            loadAndPlay(current)
            return
        }

        if (ctrl.isPlaying) {
            ctrl.pause()
        } else {
            if (ctrl.playbackState == Player.STATE_ENDED) {
                ctrl.seekTo(0L)
            }
            ctrl.play()
        }
    }

    fun seekTo(positionMs: Long) {
        val ctrl = mediaController
        val clamped = positionMs.coerceAtLeast(0L)
        _snapshot.update { it.copy(positionMs = clamped) }
        ctrl?.seekTo(clamped)
    }

    fun skipNext() {
        val state = _snapshot.value
        if (state.queue.isEmpty()) return
        val nextIdx = if (state.shuffleEnabled && state.queue.size > 1) {
            val candidates = state.queue.indices.filter { it != state.currentIndex }
            candidates.random()
        } else {
            (state.currentIndex + 1) % state.queue.size
        }
        val nextTrack = state.queue[nextIdx]
        _snapshot.update {
            it.copy(
                currentIndex = nextIdx,
                positionMs = 0L,
                durationMs = nextTrack.durationMs.coerceAtLeast(1L),
                isBuffering = true,
                errorMessage = null,
            )
        }
        loadAndPlay(nextTrack)
    }

    fun skipPrevious() {
        val state = _snapshot.value
        if (state.queue.isEmpty()) return
        if (state.positionMs > 4_000L && hasLoadedCurrentTrack) {
            seekTo(0L)
            return
        }
        val prevIdx = if (state.currentIndex - 1 < 0) state.queue.lastIndex else state.currentIndex - 1
        val prevTrack = state.queue[prevIdx]
        _snapshot.update {
            it.copy(
                currentIndex = prevIdx,
                positionMs = 0L,
                durationMs = prevTrack.durationMs.coerceAtLeast(1L),
                isBuffering = true,
                errorMessage = null,
            )
        }
        loadAndPlay(prevTrack)
    }

    fun toggleShuffle() {
        _snapshot.update { it.copy(shuffleEnabled = !it.shuffleEnabled) }
    }

    fun cycleRepeatMode() {
        _snapshot.update { state ->
            val next = when (state.repeatMode) {
                RepeatMode.OFF -> RepeatMode.ALL
                RepeatMode.ALL -> RepeatMode.ONE
                RepeatMode.ONE -> RepeatMode.OFF
            }
            state.copy(repeatMode = next)
        }
    }

    fun clearError() {
        _snapshot.update { it.copy(errorMessage = null) }
    }

    private fun handleTrackEnded() {
        when (_snapshot.value.repeatMode) {
            RepeatMode.ONE -> {
                mediaController?.seekTo(0L)
                mediaController?.play()
            }
            RepeatMode.ALL -> skipNext()
            RepeatMode.OFF -> {
                val state = _snapshot.value
                if (state.currentIndex < state.queue.lastIndex) {
                    skipNext()
                } else {
                    _snapshot.update { it.copy(isPlaying = false) }
                }
            }
        }
    }

    @OptIn(UnstableApi::class)
    private fun loadAndPlay(track: Track) {
        playJob?.cancel()
        playJob = scope.launch {
            _snapshot.update { it.copy(isBuffering = true, errorMessage = null) }

            // Prefer offline downloaded audio file first to save mobile data
            val offlineUri = runCatching { offlineUriResolver(track.id) }.getOrNull()
            val streamUrl = offlineUri ?: resolvedUrlCache[track.id] ?: resolveStream(track)?.also {
                resolvedUrlCache[track.id] = it
            }

            if (streamUrl.isNullOrBlank()) {
                hasLoadedCurrentTrack = false
                _snapshot.update {
                    it.copy(
                        isPlaying = false,
                        isBuffering = false,
                        errorMessage = "Could not load stream for \"${track.title}\". Check internet or try another track.",
                    )
                }
                return@launch
            }

            // Wait briefly for MediaController connection if cold-starting
            var waitTries = 0
            while (mediaController == null && waitTries < 20) {
                delay(100L)
                waitTries++
            }
            val ctrl = mediaController ?: run {
                _snapshot.update {
                    it.copy(isPlaying = false, isBuffering = false, errorMessage = "Audio engine not ready yet.")
                }
                return@launch
            }

            val metadata = MediaMetadata.Builder()
                .setTitle(track.title)
                .setArtist(track.artist)
                .setAlbumTitle(track.album)
                .apply {
                    track.artworkUrl?.let { setArtworkUri(Uri.parse(it)) }
                }
                .build()

            val mediaItem = MediaItem.Builder()
                .setMediaId(track.id)
                .setUri(streamUrl)
                .apply {
                    if (streamUrl.startsWith("http", ignoreCase = true)) {
                        setCustomCacheKey(track.id)
                    }
                }
                .setMediaMetadata(metadata)
                .build()

            hasLoadedCurrentTrack = true
            _playedEvents.tryEmit(track)
            ctrl.setMediaItem(mediaItem)
            ctrl.prepare()
            ctrl.play()
        }
    }

    private suspend fun resolveStream(track: Track): String? =
        when (track.sourceType) {
            SourceType.LOCAL_DEVICE -> localSource.resolveStreamUrl(track)
            SourceType.YOUTUBE_MUSIC, SourceType.CATALOG -> innerTubeSource.resolveStreamUrl(track)
        }

    private fun startPositionTicker() {
        if (positionTickerJob?.isActive == true) return
        positionTickerJob = scope.launch {
            while (isActive) {
                val ctrl = mediaController
                if (ctrl != null && ctrl.isPlaying) {
                    val pos = ctrl.currentPosition.coerceAtLeast(0L)
                    val dur = ctrl.duration.takeIf { it > 0L }
                    _snapshot.update { state ->
                        state.copy(
                            positionMs = pos,
                            durationMs = dur ?: state.durationMs,
                        )
                    }
                }
                delay(250L)
            }
        }
    }

    private fun stopPositionTicker() {
        positionTickerJob?.cancel()
        positionTickerJob = null
    }

    fun release() {
        stopPositionTicker()
        playJob?.cancel()
        mediaController?.removeListener(playerListener)
        controllerFuture?.let { MediaController.releaseFuture(it) }
    }
}
