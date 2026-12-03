package com.velamare.music.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.velamare.music.BuildConfig
import com.velamare.music.data.offline.formatStorageSize
import com.velamare.music.domain.model.VelaGenreMode
import com.velamare.music.ui.theme.VelamareColors

@Composable
fun ProfileScreen(
    genreMode: VelaGenreMode,
    localTrackCount: Int,
    likedCount: Int,
    playlistCount: Int,
    downloadedCount: Int,
    totalDownloadedBytes: Long,
    streamCacheBytes: Long,
    bottomContentPadding: Dp,
    onSelectGenreMode: (VelaGenreMode) -> Unit,
    onOpenPlayerPreview: () -> Unit,
    onClearStreamCache: () -> Unit,
    onClearAllDownloads: () -> Unit,
    modifier: Modifier = Modifier,
) {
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
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Text(
                text = "Profile",
                color = VelamareColors.InkPrimary,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.4).sp,
            )
        }

        item {
            Surface(
                color = VelamareColors.ObsidianCard,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, VelamareColors.ObsidianBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        color = VelamareColors.CoralAccent.copy(alpha = 0.18f),
                        shape = CircleShape,
                        border = BorderStroke(1.dp, VelamareColors.CoralAccent.copy(alpha = 0.5f)),
                        modifier = Modifier.size(54.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "FZ",
                                color = VelamareColors.InkPrimary,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text(
                            text = "Velamare Clean Build",
                            color = VelamareColors.InkPrimary,
                            fontSize = 16.5.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "$likedCount liked · $playlistCount playlists · $downloadedCount offline · v${BuildConfig.VERSION_NAME}",
                            color = VelamareColors.InkSecondary,
                            fontSize = 12.5.sp,
                        )
                    }
                }
            }
        }

        item {
            Surface(
                color = VelamareColors.ObsidianCard,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, VelamareColors.ObsidianBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = "Genre-Adaptive Player Theme",
                        color = VelamareColors.InkPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "Auto adapts Mellow Folk, Romance, and R&B layouts per track, or lock a single player aesthetic.",
                        color = VelamareColors.InkSecondary,
                        fontSize = 12.5.sp,
                        lineHeight = 18.sp,
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        VelaGenreMode.entries.forEach { mode ->
                            val selected = mode == genreMode
                            Surface(
                                color = if (selected) VelamareColors.InkPrimary else VelamareColors.ObsidianBg,
                                shape = RoundedCornerShape(12.dp),
                                border = if (selected) null else BorderStroke(1.dp, VelamareColors.ObsidianBorder),
                                onClick = { onSelectGenreMode(mode) },
                                modifier = Modifier.weight(1f),
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = when (mode) {
                                            VelaGenreMode.AUTO -> "Auto"
                                            VelaGenreMode.MELLOW_FOLK -> "Folk"
                                            VelaGenreMode.ROMANCE -> "Romance"
                                            VelaGenreMode.RNB -> "R&B"
                                        },
                                        color = if (selected) VelamareColors.ObsidianBg else Color(0xFFB3BAC6),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }
                    }

                    Surface(
                        color = VelamareColors.CoralAccent,
                        shape = RoundedCornerShape(percent = 50),
                        onClick = onOpenPlayerPreview,
                    ) {
                        Text(
                            text = "Open Player Screen",
                            color = Color.White,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                        )
                    }
                }
            }
        }

        item {
            Surface(
                color = VelamareColors.ObsidianCard,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, VelamareColors.ObsidianBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "Offline Storage & Cache",
                        color = VelamareColors.InkPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "Played tracks are cached automatically so replays use zero mobile data.",
                        color = VelamareColors.InkSecondary,
                        fontSize = 12.5.sp,
                        lineHeight = 18.sp,
                    )
                    EngineStatusRow("Stream Cache (256 MB LRU)", formatStorageSize(streamCacheBytes))
                    EngineStatusRow("Offline Downloads ($downloadedCount)", formatStorageSize(totalDownloadedBytes))
                    EngineStatusRow("Device Audio Indexed", "$localTrackCount tracks")

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Surface(
                            color = VelamareColors.ObsidianBg,
                            shape = RoundedCornerShape(percent = 50),
                            border = BorderStroke(1.dp, VelamareColors.ObsidianBorder),
                            onClick = onClearStreamCache,
                            modifier = Modifier.weight(1f),
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 9.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "Clear Cache",
                                    color = VelamareColors.InkPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                        Surface(
                            color = VelamareColors.ObsidianBg,
                            shape = RoundedCornerShape(percent = 50),
                            border = BorderStroke(1.dp, VelamareColors.CoralAccent.copy(alpha = 0.45f)),
                            onClick = onClearAllDownloads,
                            modifier = Modifier.weight(1f),
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 9.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "Clear Downloads",
                                    color = VelamareColors.CoralSoft,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            Surface(
                color = VelamareColors.ObsidianCard,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, VelamareColors.ObsidianBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "Engine Modules (Stage 1 + 2)",
                        color = VelamareColors.InkPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    EngineStatusRow("Audio Engine", "AndroidX Media3 + SimpleCache")
                    EngineStatusRow("Streaming Source", "InnerTube (Isolated Module)")
                    EngineStatusRow("Library Database", "Room (Playlists · History · Likes)")
                    EngineStatusRow("Offline Audio", "Downloader + MediaStore")
                    EngineStatusRow("Synced Lyrics", "LRCLIB API + LRC Parser")
                }
            }
        }
    }
}

@Composable
private fun EngineStatusRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            color = VelamareColors.InkSecondary,
            fontSize = 12.5.sp,
        )
        Text(
            text = value,
            color = VelamareColors.InkPrimary,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}
