package com.velamare.music.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.velamare.music.domain.model.LyricLine
import com.velamare.music.domain.model.Track
import com.velamare.music.domain.model.formatDurationMs
import com.velamare.music.ui.theme.VelamareColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QueueBottomSheet(
    queue: List<Track>,
    currentIndex: Int,
    onSelectTrack: (Track) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = VelamareColors.ObsidianCard,
        contentColor = VelamareColors.InkPrimary,
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
            Text(
                text = "Up next · ${queue.size} tracks",
                style = TextStyle(fontFeatureSettings = "tnum"),
                color = VelamareColors.InkPrimary,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(12.dp))
            LazyColumn(
                contentPadding = PaddingValues(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                itemsIndexed(queue, key = { idx, t -> "${idx}_${t.id}" }) { idx, track ->
                    val isCurrent = idx == currentIndex
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isCurrent) VelamareColors.ObsidianMiniPlayer else VelamareColors.ObsidianCard)
                            .clickable {
                                onSelectTrack(track)
                                onDismiss()
                            }
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(VelamareColors.ObsidianBg),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (track.artworkModel != null) {
                                AsyncImage(
                                    model = track.artworkModel,
                                    contentDescription = track.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(44.dp),
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.MusicNote,
                                    contentDescription = null,
                                    tint = VelamareColors.InkSecondary,
                                )
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = track.title,
                                color = if (isCurrent) VelamareColors.CoralSoft else VelamareColors.InkPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = track.artist,
                                color = VelamareColors.InkSecondary,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (track.durationMs > 0L) {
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LyricsBottomSheet(
    track: Track,
    lyrics: List<LyricLine>,
    positionMs: Long,
    onSeekTo: (Long) -> Unit,
    onDismiss: () -> Unit,
) {
    val activeIdx = lyrics.indexOfLast { it.timeMs <= positionMs }.coerceAtLeast(0)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = VelamareColors.ObsidianCard,
        contentColor = VelamareColors.InkPrimary,
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 22.dp)) {
            Text(
                text = track.title,
                color = VelamareColors.InkPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = track.artist,
                color = VelamareColors.InkSecondary,
                fontSize = 13.sp,
            )
            Spacer(Modifier.height(16.dp))
            if (lyrics.isEmpty()) {
                Text(
                    text = "No lyrics available for this track yet.",
                    color = VelamareColors.InkSecondary,
                    fontSize = 14.sp,
                    modifier = Modifier.padding(vertical = 32.dp),
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    itemsIndexed(lyrics) { idx, line ->
                        val isActive = idx == activeIdx
                        Text(
                            text = line.text,
                            color = if (isActive) VelamareColors.InkPrimary else VelamareColors.InkSecondary.copy(alpha = 0.65f),
                            fontSize = if (isActive) 18.sp else 15.5.sp,
                            lineHeight = 25.sp,
                            fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onSeekTo(line.timeMs) }
                                .padding(vertical = 3.dp),
                        )
                    }
                }
            }
        }
    }
}
