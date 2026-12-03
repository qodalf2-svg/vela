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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.velamare.music.domain.model.Track
import com.velamare.music.domain.model.formatDurationMs
import com.velamare.music.ui.theme.VelamareColors

@Composable
fun LibraryScreen(
    likedTracks: List<Track>,
    localTracks: List<Track>,
    activeTrackId: String,
    hasAudioPermission: Boolean,
    bottomContentPadding: Dp,
    onRequestAudioPermission: () -> Unit,
    onRefreshLocalAudio: () -> Unit,
    onPlayTrack: (Track, List<Track>) -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedSection by remember { mutableIntStateOf(0) }
    val sections = listOf("Liked (${likedTracks.size})", "Device (${localTracks.size})")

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
            if (selectedSection == 1 && hasAudioPermission) {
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

        Spacer(Modifier.height(12.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            sections.forEachIndexed { idx, label ->
                val selected = idx == selectedSection
                Surface(
                    color = if (selected) VelamareColors.InkPrimary else VelamareColors.ObsidianCard,
                    shape = RoundedCornerShape(percent = 50),
                    border = if (selected) null else BorderStroke(1.dp, VelamareColors.ObsidianBorder),
                    onClick = { selectedSection = idx },
                ) {
                    Text(
                        text = label,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                        color = if (selected) VelamareColors.ObsidianBg else Color(0xFFB3BAC6),
                        fontSize = 12.5.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        if (selectedSection == 1 && !hasAudioPermission) {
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
        } else {
            val activeList = if (selectedSection == 0) likedTracks else localTracks
            if (activeList.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(top = 64.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (selectedSection == 0) "No liked tracks yet." else "No local audio files found on device.",
                        color = VelamareColors.InkSecondary,
                        fontSize = 14.sp,
                    )
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(bottom = bottomContentPadding),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(items = activeList, key = { it.id }) { track ->
                        val isActive = track.id == activeTrackId
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onPlayTrack(track, activeList) }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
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
                                    text = track.metaLine(),
                                    style = TextStyle(fontFeatureSettings = "tnum"),
                                    color = VelamareColors.InkSecondary,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (track.durationMs > 0L) {
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = formatDurationMs(track.durationMs),
                                    style = TextStyle(fontFeatureSettings = "tnum"),
                                    color = VelamareColors.InkSecondary,
                                    fontSize = 12.sp,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
