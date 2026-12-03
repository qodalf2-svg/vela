package com.velamare.music.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.velamare.music.data.local.DownloadState
import com.velamare.music.data.offline.DownloadedTrackItem
import com.velamare.music.data.offline.formatStorageSize
import com.velamare.music.data.repository.HistoryEntry
import com.velamare.music.data.repository.PlaylistSummary
import com.velamare.music.domain.model.SourceType
import com.velamare.music.domain.model.Track
import com.velamare.music.domain.model.formatDurationMs
import com.velamare.music.ui.components.PlaylistNameDialog
import com.velamare.music.ui.theme.VelamareColors

@Composable
fun LibraryScreen(
    playlists: List<PlaylistSummary>,
    selectedPlaylist: PlaylistSummary?,
    selectedPlaylistTracks: List<Track>,
    likedTracks: List<Track>,
    historyEntries: List<HistoryEntry>,
    downloads: List<DownloadedTrackItem>,
    downloadedTrackIds: Set<String>,
    activeDownloadProgress: Map<String, Float>,
    totalDownloadedBytes: Long,
    streamCacheBytes: Long,
    localTracks: List<Track>,
    activeTrackId: String,
    hasAudioPermission: Boolean,
    bottomContentPadding: Dp,
    onRequestAudioPermission: () -> Unit,
    onRefreshLocalAudio: () -> Unit,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onOpenCreatePlaylist: () -> Unit,
    onOpenPlaylist: (Long) -> Unit,
    onClosePlaylist: () -> Unit,
    onRenamePlaylist: (Long, String) -> Unit,
    onDeletePlaylist: (Long) -> Unit,
    onOpenAddToPlaylist: (Track) -> Unit,
    onRemoveFromPlaylist: (Long, String) -> Unit,
    onClearHistory: () -> Unit,
    onDownloadTrack: (Track) -> Unit,
    onCancelDownload: (String) -> Unit,
    onDeleteDownload: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedSection by remember { mutableIntStateOf(0) }
    var renameTarget by remember { mutableStateOf<PlaylistSummary?>(null) }

    if (selectedPlaylist != null) {
        PlaylistDetailView(
            playlist = selectedPlaylist,
            tracks = selectedPlaylistTracks,
            activeTrackId = activeTrackId,
            downloadedTrackIds = downloadedTrackIds,
            activeDownloadProgress = activeDownloadProgress,
            bottomContentPadding = bottomContentPadding,
            onBack = onClosePlaylist,
            onRename = { renameTarget = selectedPlaylist },
            onDelete = { onDeletePlaylist(selectedPlaylist.id) },
            onPlayTrack = { track -> onPlayTrack(track, selectedPlaylistTracks) },
            onRemoveTrack = { trackId -> onRemoveFromPlaylist(selectedPlaylist.id, trackId) },
            onDownloadTrack = onDownloadTrack,
            onCancelDownload = onCancelDownload,
            modifier = modifier,
        )
        renameTarget?.let { target ->
            PlaylistNameDialog(
                title = "Rename playlist",
                initialName = target.name,
                confirmLabel = "Save",
                onConfirm = { newName ->
                    onRenamePlaylist(target.id, newName)
                    renameTarget = null
                },
                onDismiss = { renameTarget = null },
            )
        }
        return
    }

    val offlineCount = downloads.count { it.state == DownloadState.COMPLETED } + localTracks.size
    val sections = listOf(
        "Playlists (${playlists.size})",
        "Liked (${likedTracks.size})",
        "History (${historyEntries.size})",
        "Offline ($offlineCount)",
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(VelamareColors.ObsidianBg)
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = 18.dp),
    ) {
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "Library",
                color = VelamareColors.InkPrimary,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.4).sp,
            )
            when (selectedSection) {
                0 -> {
                    Surface(
                        color = VelamareColors.CoralAccent,
                        shape = RoundedCornerShape(percent = 50),
                        onClick = onOpenCreatePlaylist,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "New playlist",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "New",
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
                2 -> {
                    if (historyEntries.isNotEmpty()) {
                        Surface(
                            color = VelamareColors.ObsidianCard,
                            shape = RoundedCornerShape(percent = 50),
                            border = BorderStroke(1.dp, VelamareColors.ObsidianBorder),
                            onClick = onClearHistory,
                        ) {
                            Text(
                                text = "Clear",
                                color = VelamareColors.InkSecondary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
                3 -> {
                    if (hasAudioPermission) {
                        Surface(
                            color = VelamareColors.ObsidianCard,
                            shape = RoundedCornerShape(percent = 50),
                            border = BorderStroke(1.dp, VelamareColors.ObsidianBorder),
                            onClick = onRefreshLocalAudio,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = "Rescan",
                                    tint = VelamareColors.InkPrimary,
                                    modifier = Modifier.size(15.dp),
                                )
                                Text(
                                    text = "Rescan",
                                    color = VelamareColors.InkPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            items(sections.indices.toList()) { idx ->
                val selected = idx == selectedSection
                Surface(
                    color = if (selected) VelamareColors.InkPrimary else VelamareColors.ObsidianCard,
                    shape = RoundedCornerShape(percent = 50),
                    border = if (selected) null else BorderStroke(1.dp, VelamareColors.ObsidianBorder),
                    onClick = { selectedSection = idx },
                ) {
                    Text(
                        text = sections[idx],
                        style = TextStyle(fontFeatureSettings = "tnum"),
                        color = if (selected) VelamareColors.ObsidianBg else Color(0xFFB3BAC6),
                        fontSize = 12.5.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 15.dp, vertical = 8.dp),
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        when (selectedSection) {
            0 -> {
                if (playlists.isEmpty()) {
                    EmptyLibraryCard(
                        title = "No playlists yet",
                        subtitle = "Create a playlist to group your favorite tracks offline and online.",
                        actionLabel = "Create Playlist",
                        onAction = onOpenCreatePlaylist,
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(bottom = bottomContentPadding),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        items(items = playlists, key = { it.id }) { playlist ->
                            Surface(
                                color = VelamareColors.ObsidianCard,
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, VelamareColors.ObsidianBorder),
                                onClick = { onOpenPlaylist(playlist.id) },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(54.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(VelamareColors.ObsidianBg),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (playlist.coverModel != null) {
                                            AsyncImage(
                                                model = playlist.coverModel,
                                                contentDescription = playlist.name,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize(),
                                            )
                                        } else {
                                            Icon(
                                                imageVector = Icons.Rounded.MusicNote,
                                                contentDescription = null,
                                                tint = VelamareColors.CoralAccent,
                                                modifier = Modifier.size(22.dp),
                                            )
                                        }
                                    }
                                    Spacer(Modifier.width(13.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = playlist.name,
                                            color = VelamareColors.InkPrimary,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            text = "${playlist.trackCount} tracks" +
                                                if (playlist.description.isNotBlank()) " · ${playlist.description}" else "",
                                            style = TextStyle(fontFeatureSettings = "tnum"),
                                            color = VelamareColors.InkSecondary,
                                            fontSize = 12.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    IconButton(
                                        onClick = { renameTarget = playlist },
                                        modifier = Modifier.size(36.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Edit,
                                            contentDescription = "Rename",
                                            tint = VelamareColors.InkSecondary,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                    IconButton(
                                        onClick = { onDeletePlaylist(playlist.id) },
                                        modifier = Modifier.size(36.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = "Delete",
                                            tint = VelamareColors.InkSecondary,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                if (likedTracks.isEmpty()) {
                    EmptyLibraryCard(
                        title = "No liked tracks yet",
                        subtitle = "Tap the heart icon on any track to save it permanently in your Room library.",
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(bottom = bottomContentPadding),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        items(items = likedTracks, key = { it.id }) { track ->
                            LibraryTrackRow(
                                track = track,
                                isActive = track.id == activeTrackId,
                                isDownloaded = downloadedTrackIds.contains(track.id),
                                downloadProgress = activeDownloadProgress[track.id],
                                onPlay = { onPlayTrack(track, likedTracks) },
                                onAddToPlaylist = { onOpenAddToPlaylist(track) },
                                onDownload = { onDownloadTrack(track) },
                                onCancelDownload = { onCancelDownload(track.id) },
                            )
                        }
                    }
                }
            }

            2 -> {
                if (historyEntries.isEmpty()) {
                    EmptyLibraryCard(
                        title = "No listening history yet",
                        subtitle = "Tracks you play will appear here automatically so you can jump back in.",
                    )
                } else {
                    val historyQueue = historyEntries.map { it.track }.distinctBy { it.id }
                    LazyColumn(
                        contentPadding = PaddingValues(bottom = bottomContentPadding),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        items(items = historyEntries, key = { it.entryId }) { entry ->
                            LibraryTrackRow(
                                track = entry.track,
                                subtitleOverride = "${entry.track.artist} · ${formatRelativeTime(entry.playedAt)}",
                                isActive = entry.track.id == activeTrackId,
                                isDownloaded = downloadedTrackIds.contains(entry.track.id),
                                downloadProgress = activeDownloadProgress[entry.track.id],
                                onPlay = { onPlayTrack(entry.track, historyQueue) },
                                onAddToPlaylist = { onOpenAddToPlaylist(entry.track) },
                                onDownload = { onDownloadTrack(entry.track) },
                                onCancelDownload = { onCancelDownload(entry.track.id) },
                            )
                        }
                    }
                }
            }

            3 -> {
                val downloadedPlayable = downloads.filter { it.state == DownloadState.COMPLETED }.map { it.track }
                LazyColumn(
                    contentPadding = PaddingValues(bottom = bottomContentPadding),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    item(key = "storage_summary") {
                        Surface(
                            color = VelamareColors.ObsidianCard,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, VelamareColors.ObsidianBorder),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column {
                                    Text(
                                        text = "Offline Storage",
                                        color = VelamareColors.InkPrimary,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = "Downloads ${formatStorageSize(totalDownloadedBytes)} · Stream cache ${formatStorageSize(streamCacheBytes)}",
                                        style = TextStyle(fontFeatureSettings = "tnum"),
                                        color = VelamareColors.InkSecondary,
                                        fontSize = 11.5.sp,
                                    )
                                }
                                Text(
                                    text = "${downloadedPlayable.size} saved",
                                    style = TextStyle(fontFeatureSettings = "tnum"),
                                    color = VelamareColors.CoralSoft,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }

                    if (downloads.isNotEmpty()) {
                        item(key = "downloads_header") {
                            Text(
                                text = "Downloaded Audio",
                                color = VelamareColors.InkPrimary,
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        items(items = downloads, key = { "dl_${it.track.id}" }) { item ->
                            DownloadedItemRow(
                                item = item,
                                liveProgress = activeDownloadProgress[item.track.id],
                                isActive = item.track.id == activeTrackId,
                                onPlay = {
                                    if (item.state == DownloadState.COMPLETED) {
                                        onPlayTrack(item.track, downloadedPlayable)
                                    } else {
                                        onDownloadTrack(item.track)
                                    }
                                },
                                onRetry = { onDownloadTrack(item.track) },
                                onDelete = { onDeleteDownload(item.track.id) },
                            )
                        }
                    }

                    item(key = "device_header") {
                        Text(
                            text = "Device Music (${localTracks.size})",
                            color = VelamareColors.InkPrimary,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }

                    if (!hasAudioPermission) {
                        item(key = "permission_card") {
                            Surface(
                                color = VelamareColors.ObsidianCard,
                                shape = RoundedCornerShape(18.dp),
                                border = BorderStroke(1.dp, VelamareColors.ObsidianBorder),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.FolderOpen,
                                        contentDescription = null,
                                        tint = VelamareColors.CoralAccent,
                                        modifier = Modifier.size(28.dp),
                                    )
                                    Text(
                                        text = "Play your local music files",
                                        color = VelamareColors.InkPrimary,
                                        fontSize = 15.5.sp,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = "Grant audio library access so Velamare can index MP3, FLAC, and M4A tracks stored on this device.",
                                        color = VelamareColors.InkSecondary,
                                        fontSize = 13.sp,
                                        lineHeight = 18.sp,
                                    )
                                    Surface(
                                        color = VelamareColors.InkPrimary,
                                        shape = RoundedCornerShape(percent = 50),
                                        onClick = onRequestAudioPermission,
                                    ) {
                                        Text(
                                            text = "Grant Audio Access",
                                            color = VelamareColors.ObsidianBg,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                                        )
                                    }
                                }
                            }
                        }
                    } else if (localTracks.isEmpty()) {
                        item(key = "no_local") {
                            Text(
                                text = "No local audio files found on device.",
                                color = VelamareColors.InkSecondary,
                                fontSize = 13.sp,
                            )
                        }
                    } else {
                        items(items = localTracks, key = { "local_${it.id}" }) { track ->
                            LibraryTrackRow(
                                track = track,
                                isActive = track.id == activeTrackId,
                                isDownloaded = true,
                                downloadProgress = null,
                                onPlay = { onPlayTrack(track, localTracks) },
                                onAddToPlaylist = { onOpenAddToPlaylist(track) },
                                onDownload = {},
                                onCancelDownload = {},
                                showDownloadAction = false,
                            )
                        }
                    }
                }
            }
        }
    }

    renameTarget?.let { target ->
        PlaylistNameDialog(
            title = "Rename playlist",
            initialName = target.name,
            confirmLabel = "Save",
            onConfirm = { newName ->
                onRenamePlaylist(target.id, newName)
                renameTarget = null
            },
            onDismiss = { renameTarget = null },
        )
    }
}

@Composable
private fun PlaylistDetailView(
    playlist: PlaylistSummary,
    tracks: List<Track>,
    activeTrackId: String,
    downloadedTrackIds: Set<String>,
    activeDownloadProgress: Map<String, Float>,
    bottomContentPadding: Dp,
    onBack: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    onPlayTrack: (Track) -> Unit,
    onRemoveTrack: (String) -> Unit,
    onDownloadTrack: (Track) -> Unit,
    onCancelDownload: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(VelamareColors.ObsidianBg)
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = 18.dp),
    ) {
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack, modifier = Modifier.size(38.dp)) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = VelamareColors.InkPrimary,
                )
            }
            Spacer(Modifier.width(6.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = playlist.name,
                    color = VelamareColors.InkPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${tracks.size} tracks",
                    style = TextStyle(fontFeatureSettings = "tnum"),
                    color = VelamareColors.InkSecondary,
                    fontSize = 12.sp,
                )
            }
            IconButton(onClick = onRename, modifier = Modifier.size(38.dp)) {
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = "Rename",
                    tint = VelamareColors.InkSecondary,
                    modifier = Modifier.size(19.dp),
                )
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(38.dp)) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Delete",
                    tint = VelamareColors.InkSecondary,
                    modifier = Modifier.size(19.dp),
                )
            }
        }

        if (tracks.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            Surface(
                color = VelamareColors.CoralAccent,
                shape = RoundedCornerShape(percent = 50),
                onClick = { onPlayTrack(tracks.first()) },
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = "Play all",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = "Play all",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        if (tracks.isEmpty()) {
            EmptyLibraryCard(
                title = "Playlist is empty",
                subtitle = "Use the + icon in Search or Library to add tracks here.",
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(bottom = bottomContentPadding),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                items(items = tracks, key = { it.id }) { track ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onPlayTrack(track) }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TrackArtThumb(track = track)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = track.title,
                                color = if (track.id == activeTrackId) VelamareColors.CoralSoft else VelamareColors.InkPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = track.metaLine(),
                                style = TextStyle(fontFeatureSettings = "tnum"),
                                color = VelamareColors.InkSecondary,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (track.sourceType != SourceType.LOCAL_DEVICE) {
                            DownloadActionIcon(
                                isDownloaded = downloadedTrackIds.contains(track.id),
                                progress = activeDownloadProgress[track.id],
                                onDownload = { onDownloadTrack(track) },
                                onCancel = { onCancelDownload(track.id) },
                            )
                        }
                        IconButton(
                            onClick = { onRemoveTrack(track.id) },
                            modifier = Modifier.size(34.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Remove from playlist",
                                tint = VelamareColors.InkSecondary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LibraryTrackRow(
    track: Track,
    isActive: Boolean,
    isDownloaded: Boolean,
    downloadProgress: Float?,
    onPlay: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onDownload: () -> Unit,
    onCancelDownload: () -> Unit,
    subtitleOverride: String? = null,
    showDownloadAction: Boolean = track.sourceType != SourceType.LOCAL_DEVICE,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onPlay)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TrackArtThumb(track = track)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = track.title,
                color = if (isActive) VelamareColors.CoralSoft else VelamareColors.InkPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitleOverride ?: track.metaLine(),
                style = TextStyle(fontFeatureSettings = "tnum"),
                color = VelamareColors.InkSecondary,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (showDownloadAction) {
            DownloadActionIcon(
                isDownloaded = isDownloaded,
                progress = downloadProgress,
                onDownload = onDownload,
                onCancel = onCancelDownload,
            )
        }
        IconButton(
            onClick = onAddToPlaylist,
            modifier = Modifier.size(34.dp),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.PlaylistAdd,
                contentDescription = "Add to playlist",
                tint = VelamareColors.InkSecondary,
                modifier = Modifier.size(19.dp),
            )
        }
        if (track.durationMs > 0L) {
            Text(
                text = formatDurationMs(track.durationMs),
                style = TextStyle(fontFeatureSettings = "tnum"),
                color = VelamareColors.InkSecondary,
                fontSize = 11.5.sp,
            )
        }
    }
}

@Composable
private fun DownloadedItemRow(
    item: DownloadedTrackItem,
    liveProgress: Float?,
    isActive: Boolean,
    onPlay: () -> Unit,
    onRetry: () -> Unit,
    onDelete: () -> Unit,
) {
    val progress = liveProgress ?: item.progress
    Surface(
        color = VelamareColors.ObsidianCard,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, VelamareColors.ObsidianBorder),
        onClick = onPlay,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TrackArtThumb(track = item.track)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.track.title,
                        color = if (isActive) VelamareColors.CoralSoft else VelamareColors.InkPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(2.dp))
                    val statusText = when (item.state) {
                        DownloadState.COMPLETED -> "${item.track.artist} · ${formatStorageSize(item.fileSizeBytes)}"
                        DownloadState.DOWNLOADING -> "Downloading ${(progress * 100).toInt()}%..."
                        DownloadState.QUEUED -> "Queued for download..."
                        DownloadState.FAILED -> item.errorMessage ?: "Download failed · tap to retry"
                    }
                    Text(
                        text = statusText,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                        color = if (item.state == DownloadState.FAILED) VelamareColors.CoralSoft else VelamareColors.InkSecondary,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (item.state == DownloadState.FAILED) {
                    IconButton(onClick = onRetry, modifier = Modifier.size(34.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.ErrorOutline,
                            contentDescription = "Retry",
                            tint = VelamareColors.CoralAccent,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete download",
                        tint = VelamareColors.InkSecondary,
                        modifier = Modifier.size(19.dp),
                    )
                }
            }
            if (item.state == DownloadState.DOWNLOADING || item.state == DownloadState.QUEUED) {
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { progress.coerceIn(0f, 1f) },
                    color = VelamareColors.CoralAccent,
                    trackColor = VelamareColors.ObsidianBg,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(RoundedCornerShape(percent = 50)),
                )
            }
        }
    }
}

@Composable
private fun DownloadActionIcon(
    isDownloaded: Boolean,
    progress: Float?,
    onDownload: () -> Unit,
    onCancel: () -> Unit,
) {
    when {
        progress != null -> {
            IconButton(onClick = onCancel, modifier = Modifier.size(34.dp)) {
                CircularProgressIndicator(
                    progress = { progress.coerceIn(0.05f, 1f) },
                    color = VelamareColors.CoralAccent,
                    trackColor = VelamareColors.ObsidianCardHover,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(17.dp),
                )
            }
        }
        isDownloaded -> {
            Box(
                modifier = Modifier.size(34.dp),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.DownloadDone,
                    contentDescription = "Downloaded",
                    tint = VelamareColors.CoralSoft,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
        else -> {
            IconButton(onClick = onDownload, modifier = Modifier.size(34.dp)) {
                Icon(
                    imageVector = Icons.Rounded.Download,
                    contentDescription = "Download offline",
                    tint = VelamareColors.InkSecondary,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun TrackArtThumb(track: Track) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(VelamareColors.ObsidianCard),
        contentAlignment = Alignment.Center,
    ) {
        if (track.artworkModel != null) {
            AsyncImage(
                model = track.artworkModel,
                contentDescription = track.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.MusicNote,
                contentDescription = null,
                tint = VelamareColors.InkSecondary,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun EmptyLibraryCard(
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Surface(
        color = VelamareColors.ObsidianCard,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, VelamareColors.ObsidianBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = title,
                color = VelamareColors.InkPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = subtitle,
                color = VelamareColors.InkSecondary,
                fontSize = 13.sp,
                lineHeight = 18.sp,
            )
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(4.dp))
                Surface(
                    color = VelamareColors.InkPrimary,
                    shape = RoundedCornerShape(percent = 50),
                    onClick = onAction,
                ) {
                    Text(
                        text = actionLabel,
                        color = VelamareColors.ObsidianBg,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                    )
                }
            }
        }
    }
}

private fun formatRelativeTime(timestampMs: Long): String {
    val diffSec = ((System.currentTimeMillis() - timestampMs).coerceAtLeast(0L)) / 1000L
    return when {
        diffSec < 60L -> "Just now"
        diffSec < 3600L -> "${diffSec / 60L}m ago"
        diffSec < 86400L -> "${diffSec / 3600L}h ago"
        else -> "${diffSec / 86400L}d ago"
    }
}
