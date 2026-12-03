package com.velamare.music.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.velamare.music.domain.model.HomeFilter
import com.velamare.music.domain.model.Track
import com.velamare.music.domain.model.formatDurationMs
import com.velamare.music.ui.VelamareUiState
import com.velamare.music.ui.theme.VelamareColors
import java.util.Calendar

@Composable
fun HomeScreen(
    uiState: VelamareUiState,
    bottomContentPadding: Dp,
    onSelectFilter: (HomeFilter) -> Unit,
    onOpenPlayer: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onPlayTrack: (Track, Boolean) -> Unit,
    onOpenQueue: () -> Unit,
    onOpenProfile: () -> Unit,
    onRequestDownloadsTab: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val greeting = remember {
        when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
            in 5..11 -> "Good morning"
            in 12..16 -> "Good afternoon"
            else -> "Good evening"
        }
    }

    val activeTrack = uiState.activeTrack
    val recentTracks = uiState.filteredRecentTracks
    val upNextTracks = uiState.upNextTracks

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(VelamareColors.ObsidianBg)
            .windowInsetsPadding(WindowInsets.statusBars),
        contentPadding = PaddingValues(
            start = 18.dp,
            end = 18.dp,
            top = 12.dp,
            bottom = bottomContentPadding,
        ),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        // Greeting Header + Notification + Avatar
        item(key = "header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = greeting,
                    color = VelamareColors.InkPrimary,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.4).sp,
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        color = VelamareColors.ObsidianCard,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, VelamareColors.ObsidianBorder),
                        onClick = onOpenQueue,
                        modifier = Modifier.size(38.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.Notifications,
                                contentDescription = "Notifications",
                                tint = VelamareColors.InkPrimary,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                    }

                    Surface(
                        color = Color(0xFF1E232F),
                        shape = CircleShape,
                        border = BorderStroke(1.dp, Color(0x28FFFFFF)),
                        onClick = onOpenProfile,
                        modifier = Modifier.size(38.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "FZ",
                                color = VelamareColors.InkPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp,
                            )
                        }
                    }
                }
            }
        }

        // Playing Now Hero Card
        item(key = "hero") {
            PlayingNowHeroCard(
                track = activeTrack,
                isPlaying = uiState.playback.isPlaying,
                isBuffering = uiState.playback.isBuffering,
                durationMs = uiState.playback.durationMs,
                onOpenPlayer = onOpenPlayer,
                onTogglePlayPause = onTogglePlayPause,
            )
        }

        // Filter Chips
        item(key = "chips") {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                items(HomeFilter.entries) { filter ->
                    val selected = filter == uiState.selectedFilter
                    Surface(
                        color = if (selected) VelamareColors.InkPrimary else VelamareColors.ObsidianCard,
                        shape = RoundedCornerShape(percent = 50),
                        border = if (selected) null else BorderStroke(1.dp, VelamareColors.ObsidianBorder),
                        onClick = { onSelectFilter(filter) },
                    ) {
                        Text(
                            text = filter.label,
                            color = if (selected) VelamareColors.ObsidianBg else Color(0xFFB3BAC6),
                            fontSize = 12.5.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        )
                    }
                }
            }
        }

        // Recently Played Section (2x2 Grid)
        item(key = "recently_played") {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = if (uiState.selectedFilter == HomeFilter.DOWNLOADS) "Device audio" else "Recently played",
                        color = VelamareColors.InkPrimary,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "${recentTracks.size} tracks",
                        style = TextStyle(fontFeatureSettings = "tnum"),
                        color = VelamareColors.InkSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }

                Spacer(Modifier.height(11.dp))

                if (recentTracks.isEmpty()) {
                    Surface(
                        color = VelamareColors.ObsidianCard,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, VelamareColors.ObsidianBorder),
                        onClick = onRequestDownloadsTab,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = "No local audio scanned yet",
                                color = VelamareColors.InkPrimary,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = "Open Library to grant audio access and load offline tracks.",
                                color = VelamareColors.InkSecondary,
                                fontSize = 12.sp,
                            )
                        }
                    }
                } else {
                    val rows = recentTracks.chunked(2)
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        rows.forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                pair.forEach { track ->
                                    RecentGridCard(
                                        track = track,
                                        isActive = track.id == activeTrack.id,
                                        onClick = { onPlayTrack(track, true) },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                if (pair.size == 1) {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }

        // Up Next Header
        item(key = "up_next_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Up next",
                    color = VelamareColors.InkPrimary,
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "Queue",
                    color = VelamareColors.InkSecondary,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onOpenQueue)
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                )
            }
        }

        // Up Next Rows
        items(items = upNextTracks, key = { "upnext_${it.id}" }) { track ->
            UpNextTrackRow(
                track = track,
                isActive = track.id == activeTrack.id,
                onClick = { onPlayTrack(track, false) },
            )
        }
    }
}

@Composable
private fun PlayingNowHeroCard(
    track: Track,
    isPlaying: Boolean,
    isBuffering: Boolean,
    durationMs: Long,
    onOpenPlayer: () -> Unit,
    onTogglePlayPause: () -> Unit,
) {
    val shape = RoundedCornerShape(22.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(210.dp)
            .clip(shape)
            .background(VelamareColors.ObsidianCard)
            .border(1.dp, Color(0x1EFFFFFF), shape)
            .clickable(onClick = onOpenPlayer),
    ) {
        if (track.artworkModel != null) {
            AsyncImage(
                model = track.artworkModel,
                contentDescription = track.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }

        // Smooth dark scrim for crisp foreground legibility
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color(0x550B0D12),
                        0.45f to Color(0x380B0D12),
                        0.75f to Color(0xBD0B0D12),
                        1.0f to Color(0xEB0B0D12),
                    ),
                ),
        )

        // Top-left live indicator pill
        Surface(
            color = Color(0x9E0E1014),
            shape = RoundedCornerShape(percent = 50),
            border = BorderStroke(1.dp, Color(0x26FFFFFF)),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(14.dp),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(VelamareColors.CoralAccent),
                )
                Text(
                    text = if (isBuffering) "Buffering" else "Playing now",
                    color = VelamareColors.InkPrimary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }

        // Bottom info + White Play/Pause pill
        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp),
            ) {
                Text(
                    text = track.title,
                    color = Color.White,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = track.shortMetaLine(durationMs),
                    style = TextStyle(fontFeatureSettings = "tnum"),
                    color = Color(0xFFD0D5DF),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Surface(
                color = VelamareColors.InkPrimary,
                shape = RoundedCornerShape(percent = 50),
                onClick = onTogglePlayPause,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    if (isBuffering) {
                        CircularProgressIndicator(
                            color = VelamareColors.ObsidianBg,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(14.dp),
                        )
                    } else {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (isPlaying) "Pause" else "Play",
                            tint = VelamareColors.ObsidianBg,
                            modifier = Modifier.size(15.dp),
                        )
                    }
                    Text(
                        text = if (isPlaying) "Pause" else "Play",
                        color = VelamareColors.ObsidianBg,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
private fun RecentGridCard(
    track: Track,
    isActive: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(14.dp)
    Surface(
        color = VelamareColors.ObsidianCard,
        shape = shape,
        border = BorderStroke(
            width = 1.dp,
            color = if (isActive) VelamareColors.CoralAccent.copy(alpha = 0.55f) else VelamareColors.ObsidianBorder,
        ),
        onClick = onClick,
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(VelamareColors.ObsidianCardHover),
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
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            Spacer(Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = track.title,
                    color = if (isActive) VelamareColors.CoralSoft else VelamareColors.InkPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                val dur = formatDurationMs(track.durationMs)
                Text(
                    text = if (track.durationMs > 0L) "${track.artist} · $dur" else track.artist,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                    color = VelamareColors.InkSecondary,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun UpNextTrackRow(
    track: Track,
    isActive: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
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
            val subtitle = buildString {
                append(track.artist)
                if (track.album.isNotBlank()) {
                    append(" · ")
                    append(track.album)
                }
                if (track.year != null) {
                    append(" (${track.year})")
                }
            }
            Text(
                text = subtitle,
                color = VelamareColors.InkSecondary,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        if (track.durationMs > 0L) {
            Spacer(Modifier.width(10.dp))
            Text(
                text = formatDurationMs(track.durationMs),
                style = TextStyle(fontFeatureSettings = "tnum"),
                color = VelamareColors.InkSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
            )
        }
    }
}
