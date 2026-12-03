package com.velamare.music.ui.player

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.velamare.music.domain.model.LyricLine
import com.velamare.music.domain.model.RepeatMode
import com.velamare.music.domain.model.Track
import com.velamare.music.domain.model.VelaGenreMode
import com.velamare.music.domain.model.VelaGenreTheme
import com.velamare.music.domain.model.formatDurationPaddedMs

private val RnbWaveHeights = floatArrayOf(
    0.30f, 0.58f, 0.40f, 0.82f, 0.64f, 0.94f, 0.48f, 0.74f,
    0.38f, 0.88f, 0.66f, 0.44f, 0.92f, 0.60f, 0.42f, 0.78f,
    1.00f, 0.66f, 0.44f, 0.84f, 0.54f, 0.70f, 0.86f, 0.60f,
    0.44f, 0.72f, 0.56f, 0.34f, 0.64f, 0.46f, 0.32f, 0.48f,
)

private fun extractTwoLyricLines(
    lyrics: List<LyricLine>,
    positionMs: Long,
): Pair<String, String>? {
    if (lyrics.isEmpty()) return null
    val activeIdx = lyrics.indexOfLast { it.timeMs <= positionMs }.coerceAtLeast(0)
    val line1 = lyrics.getOrNull(activeIdx)?.text?.trim().orEmpty()
    val line2 = lyrics.getOrNull(activeIdx + 1)?.text?.trim().orEmpty()
    if (line1.isBlank()) return null
    return line1 to line2
}

@Composable
fun VelaGenrePlayer(
    track: Track,
    genreTheme: VelaGenreTheme,
    genreMode: VelaGenreMode,
    isPlaying: Boolean,
    isBuffering: Boolean,
    isLiked: Boolean,
    isShuffleOn: Boolean,
    repeatMode: RepeatMode,
    positionMs: Long,
    durationMs: Long,
    lyrics: List<LyricLine>,
    bottomNavInset: Dp,
    onCycleGenreMode: () -> Unit,
    onBack: () -> Unit,
    onToggleLike: () -> Unit,
    onOpenQueue: () -> Unit,
    onOpenLyrics: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onTogglePlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onToggleShuffle: () -> Unit,
    onToggleRepeat: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var scrubFraction by remember(track.id) { mutableStateOf<Float?>(null) }
    val effectiveDurationMs = durationMs.coerceAtLeast(track.durationMs).coerceAtLeast(1L)
    val displayedPositionMs = scrubFraction?.let { (it * effectiveDurationMs).toLong() }
        ?: positionMs.coerceIn(0L, effectiveDurationMs)
    val progressFraction = (displayedPositionMs.toFloat() / effectiveDurationMs.toFloat()).coerceIn(0f, 1f)

    val metaLine = remember(track, effectiveDurationMs) { track.metaLine(effectiveDurationMs) }
    val twoLineLyrics by remember(lyrics, displayedPositionMs) {
        derivedStateOf { extractTwoLyricLines(lyrics, displayedPositionMs) }
    }

    val onScrubUpdate: (Float) -> Unit = { frac ->
        scrubFraction = frac.coerceIn(0f, 1f)
    }
    val onScrubCommit: (Float) -> Unit = { frac ->
        val clamped = frac.coerceIn(0f, 1f)
        scrubFraction = null
        onSeekTo((clamped * effectiveDurationMs).toLong())
    }

    AnimatedContent(
        targetState = genreTheme,
        transitionSpec = { fadeIn(tween(300)) togetherWith fadeOut(tween(240)) },
        label = "VelaGenreThemeMorph",
        modifier = modifier.fillMaxSize(),
    ) { activeTheme ->
        when (activeTheme) {
            VelaGenreTheme.MELLOW_FOLK -> MellowFolkPlayerLayout(
                track = track,
                metaLine = metaLine,
                genreMode = genreMode,
                twoLineLyrics = twoLineLyrics,
                isPlaying = isPlaying,
                isBuffering = isBuffering,
                isLiked = isLiked,
                isShuffleOn = isShuffleOn,
                repeatMode = repeatMode,
                displayedPositionMs = displayedPositionMs,
                durationMs = effectiveDurationMs,
                progressFraction = progressFraction,
                bottomNavInset = bottomNavInset,
                onCycleGenreMode = onCycleGenreMode,
                onBack = onBack,
                onToggleLike = onToggleLike,
                onOpenQueue = onOpenQueue,
                onOpenLyrics = onOpenLyrics,
                onScrubUpdate = onScrubUpdate,
                onScrubCommit = onScrubCommit,
                onTogglePlayPause = onTogglePlayPause,
                onPrevious = onPrevious,
                onNext = onNext,
                onToggleShuffle = onToggleShuffle,
                onToggleRepeat = onToggleRepeat,
            )

            VelaGenreTheme.ROMANCE -> RomanceLoveLetterPlayerLayout(
                track = track,
                metaLine = metaLine,
                genreMode = genreMode,
                twoLineLyrics = twoLineLyrics,
                isPlaying = isPlaying,
                isBuffering = isBuffering,
                isLiked = isLiked,
                isShuffleOn = isShuffleOn,
                repeatMode = repeatMode,
                displayedPositionMs = displayedPositionMs,
                durationMs = effectiveDurationMs,
                progressFraction = progressFraction,
                bottomNavInset = bottomNavInset,
                onCycleGenreMode = onCycleGenreMode,
                onBack = onBack,
                onToggleLike = onToggleLike,
                onOpenLyrics = onOpenLyrics,
                onScrubUpdate = onScrubUpdate,
                onScrubCommit = onScrubCommit,
                onTogglePlayPause = onTogglePlayPause,
                onPrevious = onPrevious,
                onNext = onNext,
                onToggleShuffle = onToggleShuffle,
                onToggleRepeat = onToggleRepeat,
            )

            VelaGenreTheme.RNB -> RnbBoldFullBleedPlayerLayout(
                track = track,
                metaLine = metaLine,
                genreMode = genreMode,
                twoLineLyrics = twoLineLyrics,
                isPlaying = isPlaying,
                isBuffering = isBuffering,
                isLiked = isLiked,
                isShuffleOn = isShuffleOn,
                repeatMode = repeatMode,
                displayedPositionMs = displayedPositionMs,
                durationMs = effectiveDurationMs,
                progressFraction = progressFraction,
                bottomNavInset = bottomNavInset,
                onCycleGenreMode = onCycleGenreMode,
                onBack = onBack,
                onToggleLike = onToggleLike,
                onOpenLyrics = onOpenLyrics,
                onScrubUpdate = onScrubUpdate,
                onScrubCommit = onScrubCommit,
                onTogglePlayPause = onTogglePlayPause,
                onPrevious = onPrevious,
                onNext = onNext,
                onToggleShuffle = onToggleShuffle,
                onToggleRepeat = onToggleRepeat,
            )
        }
    }
}

/* =====================================================================
 * 1. MELLOW FOLK — Warm paper #F7F5F0, framed top artwork, sage accents
 * ===================================================================== */
@Composable
private fun MellowFolkPlayerLayout(
    track: Track,
    metaLine: String,
    genreMode: VelaGenreMode,
    twoLineLyrics: Pair<String, String>?,
    isPlaying: Boolean,
    isBuffering: Boolean,
    isLiked: Boolean,
    isShuffleOn: Boolean,
    repeatMode: RepeatMode,
    displayedPositionMs: Long,
    durationMs: Long,
    progressFraction: Float,
    bottomNavInset: Dp,
    onCycleGenreMode: () -> Unit,
    onBack: () -> Unit,
    onToggleLike: () -> Unit,
    onOpenQueue: () -> Unit,
    onOpenLyrics: () -> Unit,
    onScrubUpdate: (Float) -> Unit,
    onScrubCommit: (Float) -> Unit,
    onTogglePlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onToggleShuffle: () -> Unit,
    onToggleRepeat: () -> Unit,
) {
    val bg = Color(0xFFF7F5F0)
    val ink = Color(0xFF1D251E)
    val muted = Color(0xFF5C6B5E)
    val sage = Color(0xFF4C604D)
    val softSurface = Color(0xFFEFECE5)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bg)
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(start = 24.dp, end = 24.dp, top = 10.dp, bottom = bottomNavInset),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            VelaCircleButton(
                size = 40.dp,
                background = softSurface,
                borderColor = ink.copy(alpha = 0.09f),
                onClick = onBack,
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = ink,
                    modifier = Modifier.size(20.dp),
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onCycleGenreMode)
                    .padding(horizontal = 12.dp, vertical = 4.dp),
            ) {
                Text(
                    text = "NOW PLAYING",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    color = muted,
                )
                Text(
                    text = if (genreMode == VelaGenreMode.AUTO) "Mellow Folk" else "Mellow Folk · Locked",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = ink.copy(alpha = 0.85f),
                )
            }

            VelaCircleButton(
                size = 40.dp,
                background = softSurface,
                borderColor = ink.copy(alpha = 0.09f),
                onClick = onOpenQueue,
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                    contentDescription = "Queue",
                    tint = ink,
                    modifier = Modifier.size(19.dp),
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(266.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0xFFE4E1D9))
                .border(1.dp, ink.copy(alpha = 0.08f), RoundedCornerShape(20.dp)),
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
                    tint = muted,
                    modifier = Modifier.size(48.dp),
                )
            }
        }

        Spacer(Modifier.height(24.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                Text(
                    text = track.title,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    color = ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = track.artist,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFF4D5B4F),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (metaLine.isNotBlank()) {
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = metaLine,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFF677468),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            VelaCircleButton(
                size = 44.dp,
                background = if (isLiked) sage.copy(alpha = 0.15f) else softSurface,
                borderColor = if (isLiked) sage.copy(alpha = 0.34f) else ink.copy(alpha = 0.12f),
                onClick = onToggleLike,
            ) {
                Icon(
                    imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = if (isLiked) "Unlike" else "Like",
                    tint = if (isLiked) sage else muted,
                    modifier = Modifier.size(20.dp),
                )
            }
        }

        if (twoLineLyrics != null) {
            Spacer(Modifier.height(20.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onOpenLyrics)
                    .padding(vertical = 2.dp),
            ) {
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .height(38.dp)
                        .background(sage.copy(alpha = 0.35f)),
                )
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        text = twoLineLyrics.first,
                        fontSize = 12.5.sp,
                        lineHeight = 19.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFF4D5B4F),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (twoLineLyrics.second.isNotBlank()) {
                        Text(
                            text = twoLineLyrics.second,
                            fontSize = 12.5.sp,
                            lineHeight = 19.sp,
                            fontWeight = FontWeight.Normal,
                            color = Color(0xFF748075),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        Spacer(Modifier.weight(1f))

        VelaLinearScrubber(
            progress = progressFraction,
            trackColor = ink.copy(alpha = 0.13f),
            fillColor = sage,
            knobColor = ink,
            knobBorderColor = null,
            trackHeight = 3.5.dp,
            knobRadius = 5.5.dp,
            onScrubUpdate = onScrubUpdate,
            onScrubCommit = onScrubCommit,
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = formatDurationPaddedMs(displayedPositionMs),
                style = TextStyle(fontFeatureSettings = "tnum"),
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF5E6A5F),
            )
            Text(
                text = formatDurationPaddedMs(durationMs),
                style = TextStyle(fontFeatureSettings = "tnum"),
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF5E6A5F),
            )
        }

        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            IconButton(onClick = onToggleShuffle) {
                Icon(
                    imageVector = Icons.Rounded.Shuffle,
                    contentDescription = "Shuffle",
                    tint = if (isShuffleOn) sage else Color(0xFF6B776C),
                    modifier = Modifier.size(20.dp),
                )
            }
            IconButton(onClick = onPrevious) {
                Icon(
                    imageVector = Icons.Rounded.SkipPrevious,
                    contentDescription = "Previous",
                    tint = ink,
                    modifier = Modifier.size(28.dp),
                )
            }
            VelaCircleButton(
                size = 60.dp,
                background = ink,
                borderColor = Color.Transparent,
                onClick = onTogglePlayPause,
            ) {
                if (isBuffering) {
                    CircularProgressIndicator(color = bg, strokeWidth = 2.5.dp, modifier = Modifier.size(24.dp))
                } else {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (isPlaying) "Pause" else "Play",
                        tint = bg,
                        modifier = Modifier.size(28.dp),
                    )
                }
            }
            IconButton(onClick = onNext) {
                Icon(
                    imageVector = Icons.Rounded.SkipNext,
                    contentDescription = "Next",
                    tint = ink,
                    modifier = Modifier.size(28.dp),
                )
            }
            IconButton(onClick = onToggleRepeat) {
                Icon(
                    imageVector = if (repeatMode == RepeatMode.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                    contentDescription = "Repeat",
                    tint = if (repeatMode != RepeatMode.OFF) sage else Color(0xFF6B776C),
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

/* =====================================================================
 * 2. ROMANCE — Sakura Pink #F1D9DE, Stationery #FAF1F3, Sage #4C604D,
 *    Centered circular artwork, BIG Deep Espresso Play button
 * ===================================================================== */
@Composable
private fun RomanceLoveLetterPlayerLayout(
    track: Track,
    metaLine: String,
    genreMode: VelaGenreMode,
    twoLineLyrics: Pair<String, String>?,
    isPlaying: Boolean,
    isBuffering: Boolean,
    isLiked: Boolean,
    isShuffleOn: Boolean,
    repeatMode: RepeatMode,
    displayedPositionMs: Long,
    durationMs: Long,
    progressFraction: Float,
    bottomNavInset: Dp,
    onCycleGenreMode: () -> Unit,
    onBack: () -> Unit,
    onToggleLike: () -> Unit,
    onOpenLyrics: () -> Unit,
    onScrubUpdate: (Float) -> Unit,
    onScrubCommit: (Float) -> Unit,
    onTogglePlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onToggleShuffle: () -> Unit,
    onToggleRepeat: () -> Unit,
) {
    val sakuraPink = Color(0xFFF1D9DE)
    val letterPaper = Color(0xFFFAF1F3)
    val sage = Color(0xFF4C604D)
    val espresso = Color(0xFF1E1716)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(sakuraPink)
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = bottomNavInset),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            VelaCircleButton(
                size = 40.dp,
                background = letterPaper,
                borderColor = sage.copy(alpha = 0.25f),
                onClick = onBack,
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = espresso,
                    modifier = Modifier.size(20.dp),
                )
            }

            Text(
                text = if (genreMode == VelaGenreMode.AUTO) "Romance" else "Romance · Locked",
                fontFamily = FontFamily.Serif,
                fontStyle = FontStyle.Italic,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF3E4D3F),
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onCycleGenreMode)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            )

            VelaCircleButton(
                size = 40.dp,
                background = if (isLiked) sage else letterPaper,
                borderColor = if (isLiked) sage else sage.copy(alpha = 0.28f),
                onClick = onToggleLike,
            ) {
                Icon(
                    imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = if (isLiked) "Unlike" else "Like",
                    tint = if (isLiked) letterPaper else sage,
                    modifier = Modifier.size(19.dp),
                )
            }
        }

        Surface(
            color = letterPaper,
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, sage.copy(alpha = 0.26f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (metaLine.isNotBlank()) {
                    Text(
                        text = metaLine.uppercase(),
                        style = TextStyle(fontFeatureSettings = "tnum"),
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                        color = sage,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(14.dp))
                }

                Box(
                    modifier = Modifier
                        .size(188.dp)
                        .clip(CircleShape)
                        .background(sakuraPink)
                        .border(1.5.dp, sage.copy(alpha = 0.42f), CircleShape)
                        .padding(5.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    if (track.artworkModel != null) {
                        AsyncImage(
                            model = track.artworkModel,
                            contentDescription = track.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize().clip(CircleShape),
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.MusicNote,
                            contentDescription = null,
                            tint = sage,
                            modifier = Modifier.size(44.dp),
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                Text(
                    text = track.title,
                    fontFamily = FontFamily.Serif,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Bold,
                    color = espresso,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = track.artist,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF5E4C4D),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                if (twoLineLyrics != null) {
                    Spacer(Modifier.height(12.dp))
                    Box(
                        modifier = Modifier
                            .width(48.dp)
                            .height(1.dp)
                            .background(sage.copy(alpha = 0.34f)),
                    )
                    Spacer(Modifier.height(10.dp))
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onOpenLyrics)
                            .padding(vertical = 2.dp),
                    ) {
                        Text(
                            text = twoLineLyrics.first,
                            fontFamily = FontFamily.Serif,
                            fontStyle = FontStyle.Italic,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF2C2120),
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (twoLineLyrics.second.isNotBlank()) {
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = twoLineLyrics.second,
                                fontFamily = FontFamily.Serif,
                                fontStyle = FontStyle.Italic,
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color(0xFF635152),
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }

        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp)) {
            VelaLinearScrubber(
                progress = progressFraction,
                trackColor = espresso.copy(alpha = 0.14f),
                fillColor = sage,
                knobColor = espresso,
                knobBorderColor = letterPaper,
                trackHeight = 4.dp,
                knobRadius = 6.dp,
                onScrubUpdate = onScrubUpdate,
                onScrubCommit = onScrubCommit,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = formatDurationPaddedMs(displayedPositionMs),
                    style = TextStyle(fontFeatureSettings = "tnum"),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF544344),
                )
                Text(
                    text = formatDurationPaddedMs(durationMs),
                    style = TextStyle(fontFeatureSettings = "tnum"),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF544344),
                )
            }

            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                IconButton(onClick = onToggleShuffle) {
                    Icon(
                        imageVector = Icons.Rounded.Shuffle,
                        contentDescription = "Shuffle",
                        tint = if (isShuffleOn) sage else Color(0xFF6A5859),
                        modifier = Modifier.size(20.dp),
                    )
                }
                VelaCircleButton(
                    size = 44.dp,
                    background = letterPaper.copy(alpha = 0.72f),
                    borderColor = Color.Transparent,
                    onClick = onPrevious,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipPrevious,
                        contentDescription = "Previous",
                        tint = espresso,
                        modifier = Modifier.size(26.dp),
                    )
                }
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .clip(CircleShape)
                        .background(sage.copy(alpha = 0.18f))
                        .padding(4.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    VelaCircleButton(
                        size = 72.dp,
                        background = espresso,
                        borderColor = Color.Transparent,
                        onClick = onTogglePlayPause,
                    ) {
                        if (isBuffering) {
                            CircularProgressIndicator(
                                color = letterPaper,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(26.dp),
                            )
                        } else {
                            Icon(
                                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (isPlaying) "Pause" else "Play",
                                tint = letterPaper,
                                modifier = Modifier.size(32.dp),
                            )
                        }
                    }
                }
                VelaCircleButton(
                    size = 44.dp,
                    background = letterPaper.copy(alpha = 0.72f),
                    borderColor = Color.Transparent,
                    onClick = onNext,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = "Next",
                        tint = espresso,
                        modifier = Modifier.size(26.dp),
                    )
                }
                IconButton(onClick = onToggleRepeat) {
                    Icon(
                        imageVector = if (repeatMode == RepeatMode.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                        contentDescription = "Repeat",
                        tint = if (repeatMode != RepeatMode.OFF) sage else Color(0xFF6A5859),
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

/* =====================================================================
 * 3. R&B — Full-Bleed Artwork, Dual Scrim, Oversized White Type,
 *    Interactive 32-Bar Equalizer Waveform Scrubber
 * ===================================================================== */
@Composable
private fun RnbBoldFullBleedPlayerLayout(
    track: Track,
    metaLine: String,
    genreMode: VelaGenreMode,
    twoLineLyrics: Pair<String, String>?,
    isPlaying: Boolean,
    isBuffering: Boolean,
    isLiked: Boolean,
    isShuffleOn: Boolean,
    repeatMode: RepeatMode,
    displayedPositionMs: Long,
    durationMs: Long,
    progressFraction: Float,
    bottomNavInset: Dp,
    onCycleGenreMode: () -> Unit,
    onBack: () -> Unit,
    onToggleLike: () -> Unit,
    onOpenLyrics: () -> Unit,
    onScrubUpdate: (Float) -> Unit,
    onScrubCommit: (Float) -> Unit,
    onTogglePlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onToggleShuffle: () -> Unit,
    onToggleRepeat: () -> Unit,
) {
    val obsidian = Color(0xFF0C0C0B)

    Box(modifier = Modifier.fillMaxSize().background(obsidian)) {
        if (track.artworkModel != null) {
            AsyncImage(
                model = track.artworkModel,
                contentDescription = track.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.00f to Color(0xD6080808),
                        0.13f to Color(0x80080808),
                        0.28f to Color(0x20080808),
                        0.46f to Color(0x38080808),
                        0.60f to Color(0xB8080808),
                        0.78f to Color(0xEE080808),
                        1.00f to Color(0xFA080808),
                    ),
                ),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(start = 24.dp, end = 24.dp, top = 10.dp, bottom = bottomNavInset),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                VelaCircleButton(
                    size = 40.dp,
                    background = Color(0xB80C0C0C),
                    borderColor = Color.White.copy(alpha = 0.24f),
                    onClick = onBack,
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp),
                    )
                }

                Text(
                    text = if (genreMode == VelaGenreMode.AUTO) "R&B" else "R&B · LOCKED",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 2.sp,
                    color = Color.White,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onCycleGenreMode)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                )

                VelaCircleButton(
                    size = 40.dp,
                    background = if (isLiked) Color.White else Color(0xB80C0C0C),
                    borderColor = if (isLiked) Color.White else Color.White.copy(alpha = 0.24f),
                    onClick = onToggleLike,
                ) {
                    Icon(
                        imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = if (isLiked) "Unlike" else "Like",
                        tint = if (isLiked) obsidian else Color.White,
                        modifier = Modifier.size(19.dp),
                    )
                }
            }

            Spacer(Modifier.weight(1f))

            Text(
                text = track.title,
                fontSize = 42.sp,
                lineHeight = 44.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = track.artist,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFFEFEFEF),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (metaLine.isNotBlank()) {
                Spacer(Modifier.height(3.dp))
                Text(
                    text = metaLine,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFFBDBDBD),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (twoLineLyrics != null) {
                Spacer(Modifier.height(18.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onOpenLyrics)
                        .padding(vertical = 2.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .width(3.dp)
                            .height(44.dp)
                            .background(Color.White),
                    )
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text(
                            text = twoLineLyrics.first,
                            fontSize = 17.sp,
                            lineHeight = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (twoLineLyrics.second.isNotBlank()) {
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = twoLineLyrics.second,
                                fontSize = 14.5.sp,
                                lineHeight = 20.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFFCCCCCC),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(20.dp))

            VelaInteractiveWaveform(
                progress = progressFraction,
                onScrubUpdate = onScrubUpdate,
                onScrubCommit = onScrubCommit,
            )

            Spacer(Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = formatDurationPaddedMs(displayedPositionMs),
                    style = TextStyle(fontFeatureSettings = "tnum"),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFD8D8D8),
                )
                Text(
                    text = formatDurationPaddedMs(durationMs),
                    style = TextStyle(fontFeatureSettings = "tnum"),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFD8D8D8),
                )
            }

            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                IconButton(onClick = onToggleShuffle) {
                    Icon(
                        imageVector = Icons.Rounded.Shuffle,
                        contentDescription = "Shuffle",
                        tint = if (isShuffleOn) Color.White else Color(0xFFB8B8B8),
                        modifier = Modifier.size(20.dp),
                    )
                }
                IconButton(onClick = onPrevious) {
                    Icon(
                        imageVector = Icons.Rounded.SkipPrevious,
                        contentDescription = "Previous",
                        tint = Color.White,
                        modifier = Modifier.size(30.dp),
                    )
                }
                Surface(
                    color = Color.White,
                    shape = RoundedCornerShape(16.dp),
                    onClick = onTogglePlayPause,
                    modifier = Modifier.width(68.dp).height(54.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (isBuffering) {
                            CircularProgressIndicator(
                                color = obsidian,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(22.dp),
                            )
                        } else {
                            Icon(
                                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (isPlaying) "Pause" else "Play",
                                tint = obsidian,
                                modifier = Modifier.size(28.dp),
                            )
                        }
                    }
                }
                IconButton(onClick = onNext) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = "Next",
                        tint = Color.White,
                        modifier = Modifier.size(30.dp),
                    )
                }
                IconButton(onClick = onToggleRepeat) {
                    Icon(
                        imageVector = if (repeatMode == RepeatMode.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                        contentDescription = "Repeat",
                        tint = if (repeatMode != RepeatMode.OFF) Color.White else Color(0xFFB8B8B8),
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun VelaCircleButton(
    size: Dp,
    background: Color,
    borderColor: Color,
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    Surface(
        color = background,
        shape = CircleShape,
        border = if (borderColor != Color.Transparent) BorderStroke(1.dp, borderColor) else null,
        onClick = onClick,
        modifier = Modifier.size(size),
    ) {
        Box(contentAlignment = Alignment.Center) {
            content()
        }
    }
}

@Composable
private fun VelaLinearScrubber(
    progress: Float,
    trackColor: Color,
    fillColor: Color,
    knobColor: Color,
    knobBorderColor: Color?,
    trackHeight: Dp,
    knobRadius: Dp,
    onScrubUpdate: (Float) -> Unit,
    onScrubCommit: (Float) -> Unit,
) {
    var widthPx by remember { mutableFloatStateOf(1f) }
    var dragFrac by remember { mutableFloatStateOf(progress) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(26.dp)
            .onSizeChanged { widthPx = it.width.toFloat().coerceAtLeast(1f) }
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    onScrubCommit((offset.x / widthPx).coerceIn(0f, 1f))
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        dragFrac = (offset.x / widthPx).coerceIn(0f, 1f)
                        onScrubUpdate(dragFrac)
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        dragFrac = (change.position.x / widthPx).coerceIn(0f, 1f)
                        onScrubUpdate(dragFrac)
                    },
                    onDragEnd = { onScrubCommit(dragFrac) },
                    onDragCancel = { onScrubCommit(dragFrac) },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxWidth().height(20.dp)) {
            val cy = size.height / 2f
            val railH = trackHeight.toPx()
            val railTop = cy - railH / 2f
            val corner = CornerRadius(railH / 2f, railH / 2f)

            drawRoundRect(
                color = trackColor,
                topLeft = Offset(0f, railTop),
                size = Size(size.width, railH),
                cornerRadius = corner,
            )

            val fillW = (size.width * progress.coerceIn(0f, 1f)).coerceAtLeast(0f)
            if (fillW > 0f) {
                drawRoundRect(
                    color = fillColor,
                    topLeft = Offset(0f, railTop),
                    size = Size(fillW, railH),
                    cornerRadius = corner,
                )
            }

            val r = knobRadius.toPx()
            val knobX = fillW.coerceIn(r, (size.width - r).coerceAtLeast(r))
            if (knobBorderColor != null) {
                drawCircle(color = knobBorderColor, radius = r + 2.dp.toPx(), center = Offset(knobX, cy))
            }
            drawCircle(color = knobColor, radius = r, center = Offset(knobX, cy))
        }
    }
}

@Composable
private fun VelaInteractiveWaveform(
    progress: Float,
    onScrubUpdate: (Float) -> Unit,
    onScrubCommit: (Float) -> Unit,
) {
    var widthPx by remember { mutableFloatStateOf(1f) }
    var dragFrac by remember { mutableFloatStateOf(progress) }

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(28.dp)
            .onSizeChanged { widthPx = it.width.toFloat().coerceAtLeast(1f) }
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    onScrubCommit((offset.x / widthPx).coerceIn(0f, 1f))
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        dragFrac = (offset.x / widthPx).coerceIn(0f, 1f)
                        onScrubUpdate(dragFrac)
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        dragFrac = (change.position.x / widthPx).coerceIn(0f, 1f)
                        onScrubUpdate(dragFrac)
                    },
                    onDragEnd = { onScrubCommit(dragFrac) },
                    onDragCancel = { onScrubCommit(dragFrac) },
                )
            },
    ) {
        val count = RnbWaveHeights.size
        val gap = 3.dp.toPx()
        val barWidth = ((size.width - gap * (count - 1)) / count).coerceAtLeast(2f)
        val litCount = (progress.coerceIn(0f, 1f) * count).toInt()
        val radius = CornerRadius(2.dp.toPx(), 2.dp.toPx())

        for (i in 0 until count) {
            val h = (size.height * RnbWaveHeights[i]).coerceAtLeast(4.dp.toPx())
            val x = i * (barWidth + gap)
            val y = (size.height - h) / 2f
            drawRoundRect(
                color = if (i < litCount) Color.White else Color.White.copy(alpha = 0.25f),
                topLeft = Offset(x, y),
                size = Size(barWidth, h),
                cornerRadius = radius,
            )
        }
    }
}
