package com.velamare.music.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.velamare.music.domain.model.Track
import com.velamare.music.domain.model.formatDurationPaddedMs
import com.velamare.music.ui.theme.VelamareColors

@Composable
fun VelamareMiniPlayer(
    track: Track,
    isPlaying: Boolean,
    isBuffering: Boolean,
    isLiked: Boolean,
    positionMs: Long,
    durationMs: Long,
    onOpenPlayer: () -> Unit,
    onToggleLike: () -> Unit,
    onTogglePlayPause: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val effectiveDuration = durationMs.coerceAtLeast(track.durationMs).coerceAtLeast(1L)
    val progress = (positionMs.toFloat() / effectiveDuration.toFloat()).coerceIn(0f, 1f)

    Surface(
        color = VelamareColors.ObsidianMiniPlayer,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, Color(0x1EFFFFFF)),
        shadowElevation = 10.dp,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onOpenPlayer),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp, end = 10.dp, top = 9.dp, bottom = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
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

                Spacer(Modifier.width(11.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        color = VelamareColors.InkPrimary,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(1.dp))
                    Text(
                        text = "${track.artist} · ${formatDurationPaddedMs(positionMs)} / ${formatDurationPaddedMs(effectiveDuration)}",
                        style = TextStyle(fontFeatureSettings = "tnum"),
                        color = VelamareColors.InkSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                IconButton(
                    onClick = onToggleLike,
                    modifier = Modifier.size(36.dp),
                ) {
                    Icon(
                        imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = if (isLiked) "Unlike" else "Like",
                        tint = if (isLiked) VelamareColors.CoralAccent else VelamareColors.InkSecondary,
                        modifier = Modifier.size(19.dp),
                    )
                }

                Spacer(Modifier.width(4.dp))

                Surface(
                    color = VelamareColors.InkPrimary,
                    shape = CircleShape,
                    onClick = onTogglePlayPause,
                    modifier = Modifier.size(36.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (isBuffering) {
                            CircularProgressIndicator(
                                color = VelamareColors.ObsidianBg,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp),
                            )
                        } else {
                            Icon(
                                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (isPlaying) "Pause" else "Play",
                                tint = VelamareColors.ObsidianBg,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }

            // 3.5dp bottom progress rail (#F4F5F7 fill + #E8554E coral lead tip)
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.5.dp),
            ) {
                val trackColor = Color(0xFF282D38)
                drawRect(color = trackColor, size = size)

                val fillW = (size.width * progress).coerceAtLeast(0f)
                if (fillW > 0f) {
                    drawRoundRect(
                        color = Color(0xFFF4F5F7),
                        topLeft = Offset.Zero,
                        size = Size(fillW, size.height),
                        cornerRadius = CornerRadius(size.height / 2f, size.height / 2f),
                    )
                    val tipW = 10.dp.toPx().coerceAtMost(fillW)
                    drawRoundRect(
                        color = VelamareColors.CoralAccent,
                        topLeft = Offset((fillW - tipW).coerceAtLeast(0f), 0f),
                        size = Size(tipW, size.height),
                        cornerRadius = CornerRadius(size.height / 2f, size.height / 2f),
                    )
                }
            }
        }
    }
}
