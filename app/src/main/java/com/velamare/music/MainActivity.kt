package com.velamare.music

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.velamare.music.domain.model.NavTabId
import com.velamare.music.domain.model.VelaGenreTheme
import com.velamare.music.ui.VelamareViewModel
import com.velamare.music.ui.components.AddToPlaylistBottomSheet
import com.velamare.music.ui.components.LyricsBottomSheet
import com.velamare.music.ui.components.PlaylistNameDialog
import com.velamare.music.ui.components.QueueBottomSheet
import com.velamare.music.ui.components.VelamareGlassyNavBar
import com.velamare.music.ui.components.VelamareGlassyNavDefaults
import com.velamare.music.ui.components.VelamareMiniPlayer
import com.velamare.music.ui.components.VelamareNavTab
import com.velamare.music.ui.player.VelaGenrePlayer
import com.velamare.music.ui.screens.HomeScreen
import com.velamare.music.ui.screens.LibraryScreen
import com.velamare.music.ui.screens.ProfileScreen
import com.velamare.music.ui.screens.SearchScreen
import com.velamare.music.ui.theme.VelamareColors
import com.velamare.music.ui.theme.VelamareTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as VelamareApp
        setContent {
            VelamareTheme {
                val vm: VelamareViewModel = viewModel(factory = VelamareViewModel.factory(app.container))
                VelamareRoot(vm = vm)
            }
        }
    }
}

@Composable
private fun VelamareRoot(
    vm: VelamareViewModel,
) {
    val uiState by vm.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val view = LocalView.current

    val audioPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        vm.onLocalAudioPermissionChanged(granted)
    }

    LaunchedEffect(Unit) {
        val granted = ContextCompat.checkSelfPermission(context, audioPermission) == PackageManager.PERMISSION_GRANTED
        vm.onLocalAudioPermissionChanged(granted)
    }

    // Morph system status/navigation bar icon colors smoothly between dark Obsidian/R&B and light Folk/Romance
    val useLightSystemBars = uiState.isPlayerOpen && uiState.activeGenreTheme.lightStatusBars
    SideEffect {
        val window = (context as? ComponentActivity)?.window ?: return@SideEffect
        val insetsController = WindowCompat.getInsetsController(window, view)
        insetsController.isAppearanceLightStatusBars = useLightSystemBars
        insetsController.isAppearanceLightNavigationBars = useLightSystemBars
    }

    BackHandler(enabled = uiState.isPlayerOpen) {
        vm.closePlayer()
    }

    BackHandler(enabled = !uiState.isPlayerOpen && uiState.selectedTab == NavTabId.LIBRARY && uiState.selectedPlaylistId != null) {
        vm.closePlaylist()
    }

    val navTabs = remember {
        listOf(
            VelamareNavTab("home", "Home", Icons.Outlined.Home, Icons.Rounded.Home),
            VelamareNavTab("search", "Search", Icons.Outlined.Search, Icons.Rounded.Search),
            VelamareNavTab("library", "Library", Icons.Outlined.LibraryMusic, Icons.Rounded.LibraryMusic),
            VelamareNavTab("profile", "Profile", Icons.Outlined.Person, Icons.Rounded.Person),
        )
    }

    val navBarColors = if (uiState.isPlayerOpen) {
        when (uiState.activeGenreTheme) {
            VelaGenreTheme.MELLOW_FOLK -> VelamareGlassyNavDefaults.mellowFolk()
            VelaGenreTheme.ROMANCE -> VelamareGlassyNavDefaults.romance()
            VelaGenreTheme.RNB -> VelamareGlassyNavDefaults.rnb()
        }
    } else {
        VelamareGlassyNavDefaults.obsidian()
    }

    val bottomPaddingWithMiniPlayer = 166.dp
    val playerNavBarInset = 88.dp

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VelamareColors.ObsidianBg),
    ) {
        // Primary tab content (Home / Search / Library / Profile)
        when (uiState.selectedTab) {
            NavTabId.HOME -> HomeScreen(
                uiState = uiState,
                bottomContentPadding = bottomPaddingWithMiniPlayer,
                onSelectFilter = vm::selectHomeFilter,
                onOpenPlayer = vm::openPlayer,
                onTogglePlayPause = vm::togglePlayPause,
                onPlayTrack = { track, openPlayer -> vm.playTrack(track, openPlayerAfter = openPlayer) },
                onOpenQueue = vm::openQueueSheet,
                onOpenProfile = { vm.selectTab(NavTabId.PROFILE) },
                onRequestDownloadsTab = { vm.selectTab(NavTabId.LIBRARY) },
            )

            NavTabId.SEARCH -> SearchScreen(
                query = uiState.searchQuery,
                searchState = uiState.searchState,
                activeTrackId = uiState.activeTrack.id,
                downloadedTrackIds = uiState.downloadedTrackIds,
                activeDownloadProgress = uiState.activeDownloadProgress,
                bottomContentPadding = bottomPaddingWithMiniPlayer,
                onQueryChange = vm::onSearchQueryChange,
                onSubmitSearch = vm::submitSearch,
                onPlayTrack = { track, list -> vm.playTrack(track, queue = list, openPlayerAfter = true) },
                onAddToPlaylist = vm::openAddToPlaylist,
                onDownloadTrack = vm::downloadTrack,
                onCancelDownload = vm::cancelDownload,
            )

            NavTabId.LIBRARY -> LibraryScreen(
                playlists = uiState.playlists,
                selectedPlaylist = uiState.selectedPlaylist,
                selectedPlaylistTracks = uiState.selectedPlaylistTracks,
                likedTracks = uiState.likedTracks,
                historyEntries = uiState.historyEntries,
                downloads = uiState.downloads,
                downloadedTrackIds = uiState.downloadedTrackIds,
                activeDownloadProgress = uiState.activeDownloadProgress,
                totalDownloadedBytes = uiState.totalDownloadedBytes,
                streamCacheBytes = uiState.streamCacheBytes,
                localTracks = uiState.localTracks,
                activeTrackId = uiState.activeTrack.id,
                hasAudioPermission = uiState.hasLocalAudioPermission,
                bottomContentPadding = bottomPaddingWithMiniPlayer,
                onRequestAudioPermission = { permissionLauncher.launch(audioPermission) },
                onRefreshLocalAudio = vm::refreshLocalAudio,
                onPlayTrack = { track, list -> vm.playTrack(track, queue = list, openPlayerAfter = true) },
                onOpenCreatePlaylist = vm::openCreatePlaylistDialog,
                onOpenPlaylist = vm::openPlaylist,
                onClosePlaylist = vm::closePlaylist,
                onRenamePlaylist = vm::renamePlaylist,
                onDeletePlaylist = vm::deletePlaylist,
                onOpenAddToPlaylist = vm::openAddToPlaylist,
                onRemoveFromPlaylist = vm::removeTrackFromPlaylist,
                onClearHistory = vm::clearHistory,
                onDownloadTrack = vm::downloadTrack,
                onCancelDownload = vm::cancelDownload,
                onDeleteDownload = vm::deleteDownload,
            )

            NavTabId.PROFILE -> ProfileScreen(
                genreMode = uiState.genreMode,
                localTrackCount = uiState.localTracks.size,
                likedCount = uiState.likedTrackIds.size,
                playlistCount = uiState.playlists.size,
                downloadedCount = uiState.downloadedTrackIds.size,
                totalDownloadedBytes = uiState.totalDownloadedBytes,
                streamCacheBytes = uiState.streamCacheBytes,
                bottomContentPadding = bottomPaddingWithMiniPlayer,
                onSelectGenreMode = vm::setGenreMode,
                onOpenPlayerPreview = vm::openPlayer,
                onClearStreamCache = vm::clearStreamCache,
                onClearAllDownloads = vm::clearAllDownloads,
            )
        }

        // Fullscreen Genre-Adaptive Player Overlay (Mellow Folk / Romance / R&B)
        AnimatedVisibility(
            visible = uiState.isPlayerOpen,
            enter = fadeIn() + slideInVertically { it / 8 },
            exit = fadeOut() + slideOutVertically { it / 8 },
            modifier = Modifier.fillMaxSize(),
        ) {
            VelaGenrePlayer(
                track = uiState.activeTrack,
                genreTheme = uiState.activeGenreTheme,
                genreMode = uiState.genreMode,
                isPlaying = uiState.playback.isPlaying,
                isBuffering = uiState.playback.isBuffering,
                isLiked = uiState.isCurrentTrackLiked,
                isShuffleOn = uiState.playback.shuffleEnabled,
                repeatMode = uiState.playback.repeatMode,
                positionMs = uiState.playback.positionMs,
                durationMs = uiState.playback.durationMs,
                lyrics = uiState.lyrics,
                bottomNavInset = playerNavBarInset,
                onCycleGenreMode = vm::cycleGenreMode,
                onBack = vm::closePlayer,
                onToggleLike = { vm.toggleLike() },
                onOpenQueue = vm::openQueueSheet,
                onOpenLyrics = vm::openLyricsSheet,
                onSeekTo = vm::seekTo,
                onTogglePlayPause = vm::togglePlayPause,
                onPrevious = vm::skipPrevious,
                onNext = vm::skipNext,
                onToggleShuffle = vm::toggleShuffle,
                onToggleRepeat = vm::cycleRepeatMode,
            )
        }

        // Bottom Dock: Playback Error Banner (if any) + Mini-Player (when player closed) + Glassy Wave Floating Nav Bar
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(bottom = 4.dp),
        ) {
            val errorMsg = uiState.playback.errorMessage
            if (!errorMsg.isNullOrBlank()) {
                Surface(
                    color = Color(0xEE1D1619),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, VelamareColors.CoralAccent.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = errorMsg,
                            color = VelamareColors.InkPrimary,
                            fontSize = 12.sp,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = vm::dismissPlaybackError) {
                            Text(
                                text = "OK",
                                color = VelamareColors.CoralSoft,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }

            if (!uiState.isPlayerOpen) {
                VelamareMiniPlayer(
                    track = uiState.activeTrack,
                    isPlaying = uiState.playback.isPlaying,
                    isBuffering = uiState.playback.isBuffering,
                    isLiked = uiState.isCurrentTrackLiked,
                    positionMs = uiState.playback.positionMs,
                    durationMs = uiState.playback.durationMs,
                    onOpenPlayer = vm::openPlayer,
                    onToggleLike = { vm.toggleLike() },
                    onTogglePlayPause = vm::togglePlayPause,
                )
                Spacer(Modifier.height(4.dp))
            }

            VelamareGlassyNavBar(
                tabs = navTabs,
                selectedIndex = if (uiState.isPlayerOpen) NavTabId.LIBRARY.index else uiState.selectedTab.index,
                onSelectTab = { index ->
                    val target = NavTabId.entries.getOrElse(index) { NavTabId.HOME }
                    vm.selectTab(target)
                },
                colors = navBarColors,
            )
        }

        if (uiState.isQueueSheetOpen) {
            QueueBottomSheet(
                queue = uiState.playback.queue,
                currentIndex = uiState.playback.currentIndex,
                onSelectTrack = { track -> vm.playTrack(track, queue = uiState.playback.queue) },
                onDismiss = vm::closeQueueSheet,
            )
        }

        if (uiState.isLyricsSheetOpen) {
            LyricsBottomSheet(
                track = uiState.activeTrack,
                lyrics = uiState.lyrics,
                positionMs = uiState.playback.positionMs,
                onSeekTo = vm::seekTo,
                onDismiss = vm::closeLyricsSheet,
            )
        }

        uiState.playlistPickerTrack?.let { track ->
            AddToPlaylistBottomSheet(
                track = track,
                playlists = uiState.playlists,
                onSelectPlaylist = { playlistId -> vm.addTrackToPlaylist(playlistId, track) },
                onCreateAndAdd = { name -> vm.createPlaylist(name = name, addTrackAfter = track) },
                onDismiss = vm::closeAddToPlaylist,
            )
        }

        if (uiState.isCreatePlaylistDialogOpen) {
            PlaylistNameDialog(
                title = "New playlist",
                confirmLabel = "Create",
                onConfirm = { name -> vm.createPlaylist(name = name) },
                onDismiss = vm::closeCreatePlaylistDialog,
            )
        }
    }
}
