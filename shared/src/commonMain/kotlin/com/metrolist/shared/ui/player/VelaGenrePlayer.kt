package com.metrolist.shared.ui.player

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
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
import com.metrolist.shared.api.lyrics.LyricsUtils
import com.metrolist.shared.model.LyricsEntry
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.viewmodels.PlayerViewModel

enum class VelaGenreTheme(
    val displayLabel: String,
    val lightStatusBars: Boolean,
) {
    MELLOW_FOLK("Mellow Folk", true),
    ROMANCE("Romance", true),
    RNB("R&B", false),
}

enum class VelaGenreMode(val label: String) {
    AUTO("Auto"),
    MELLOW_FOLK("Mellow Folk"),
    ROMANCE("Romance"),
    RNB("R&B"),
}

private val RomanceKeywords = listOf(
    "best part", "daniel caesar", "h.e.r", "freudian", "romance", "love", "valentine",
    "kiss", "sweet", "honey", "lover", "heart", "sayang", "cinta", "kasih", "romantis",
    "hati", "selamanya", "laufey", "keshi", "niki", "tulus", "yura", "pamungkas",
    "rizky febian", "mahalini", "tiara andini", "lyodra", "raisa", "isiana", "afgan",
)

private val RnbKeywords = listOf(
    "frank ocean", "nights", "blonde", "sza", "weeknd", "brent faiyaz", "giveon",
    "summer walker", "bryson tiller", "partynextdoor", "khalid", "r&b", "rnb",
    "midnight", "after hours", "snooze", "kill bill", "timeless", "carti", "travis",
    "drake", "kendrick", "tyler", "childish gambino", "jhene aiko", "kehlani",
    "kali uchis", "miguel", "usher", "chris brown", "alicia keys",
)

private val FolkKeywords = listOf(
    "sorai", "nadin", "amizah", "folk", "acoustic", "hindia", "feast", "fourtwnty",
    "banda neira", "payung teduh", "danilla", "sal priadi", "kunto aji", "fiersa",
    "bon iver", "phoebe bridgers", "fleet foxes", "indie", "mellow", "hujan", "senja",
    "pagi", "sepi", "pelan", "berteduh", "lullaby", "ballad",
)

fun resolveVelaGenreTheme(
    song: PlayerViewModel.SongUiModel?,
    mode: VelaGenreMode,
): VelaGenreTheme {
    when (mode) {
        VelaGenreMode.MELLOW_FOLK -> return VelaGenreTheme.MELLOW_FOLK
        VelaGenreMode.ROMANCE -> return VelaGenreTheme.ROMANCE
        VelaGenreMode.RNB -> return VelaGenreTheme.RNB
        VelaGenreMode.AUTO -> Unit
    }
    if (song == null) return VelaGenreTheme.RNB
    val haystack = buildString {
        append(song.title.lowercase())
        append(' ')
        append(song.artists.joinToString(" ") { it.name.lowercase() })
        append(' ')
        append(song.album.orEmpty().lowercase())
    }
    return when {
        RomanceKeywords.any { haystack.contains(it) } -> VelaGenreTheme.ROMANCE
        FolkKeywords.any { haystack.contains(it) } -> VelaGenreTheme.MELLOW_FOLK
        RnbKeywords.any { haystack.contains(it) } -> VelaGenreTheme.RNB
        else -> {
            val bucket = (song.id.hashCode() and Int.MAX_VALUE) % 3
            when (bucket) {
                0 -> VelaGenreTheme.MELLOW_FOLK
                1 -> VelaGenreTheme.ROMANCE
                else -> VelaGenreTheme.RNB
            }
        }
    }
}

fun nextVelaGenreMode(current: VelaGenreMode): VelaGenreMode =
    when (current) {
        VelaGenreMode.AUTO -> VelaGenreMode.MELLOW_FOLK
        VelaGenreMode.MELLOW_FOLK -> VelaGenreMode.ROMANCE
        VelaGenreMode.ROMANCE -> VelaGenreMode.RNB
        VelaGenreMode.RNB -> VelaGenreMode.AUTO
    }

private fun formatVelaDuration(ms: Long): String {
    val totalSec = (ms.coerceAtLeast(0L)) / 1000L
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    val mStr = if (mins < 10) "0$mins" else "$mins"
    val sStr = if (secs < 10) "0$secs" else "$secs"
    return "$mStr:$sStr"
}

private fun extractTwoLyricLines(
    lyrics: List<LyricsEntry>,
    positionMs: Long,
): Pair<String, String>? {
    val sung = lyrics.filter { !it.isBackground && it.text.isNotBlank() }
    if (sung.isEmpty()) return null
    val idx =
        if (LyricsUtils.hasPlaybackTiming(lyrics)) {
            val rawIdx = LyricsUtils.findCurrentLineIndex(lyrics, positionMs)
            val currentRaw = lyrics.getOrNull(rawIdx)
            val matched = if (currentRaw != null) sung.indexOfFirst { it.time == currentRaw.time && it.text == currentRaw.text } else -1
            if (matched >= 0) matched else 0
        } else {
            0
        }
    val line1 = sung.getOrNull(idx)?.text?.trim().orEmpty()
    val line2 = sung.getOrNull(idx + 1)?.text?.trim().orEmpty()
    if (line1.isBlank()) return null
    return line1 to line2
}

private val RnbWaveHeights = floatArrayOf(
    0.30f, 0.58f, 0.40f, 0.82f, 0.64f, 0.94f, 0.48f, 0.74f,
    0.38f, 0.88f, 0.66f, 0.44f, 0.92f, 0.60f, 0.42f, 0.78f,
    1.00f, 0.66f, 0.44f, 0.84f, 0.54f, 0.70f, 0.86f, 0.60f,
    0.44f, 0.72f, 0.56f, 0.34f, 0.64f, 0.46f, 0.32f, 0.48f,
)

@Composable
internal fun VelaGenrePlayer(
    song: PlayerViewModel.SongUiModel,
    genreTheme: VelaGenreTheme,
    genreMode: VelaGenreMode,
    onCycleGenreMode: () -> Unit,
    viewModel: PlayerViewModel,
    isPlaying: Boolean,
    isLiked: Boolean,
    isShuffleOn: Boolean,
    repeatMode: Int,
    durationMs: Long,
    lyrics: List<LyricsEntry>,
    onBack: () -> Unit,
    onToggleLike: () -> Unit,
    onOpenQueue: () -> Unit,
    onOpenLyrics: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val livePositionMs by viewModel.currentPosition.collectAsState()
    var scrubFraction by remember(song.id) { mutableStateOf<Float?>(null) }
    val effectiveDurationMs = durationMs.coerceAtLeast(1L)
    val displayedPositionMs = scrubFraction?.let { (it * effectiveDurationMs).toLong() } ?: livePositionMs.coerceIn(0L, effectiveDurationMs)
    val progressFraction = (displayedPositionMs.toFloat() / effectiveDurationMs.toFloat()).coerceIn(0f, 1f)

    val artistText = remember(song.artists) {
        song.artists.joinToString(", ") { it.name }.ifBlank { "Unknown Artist" }
    }
    val metaLine = remember(song.album, durationMs) {
        listOfNotNull(
            song.album?.takeIf { it.isNotBlank() },
            formatVelaDuration(durationMs).takeIf { durationMs > 0L },
        ).joinToString(" · ")
    }
    val twoLineLyrics by remember(lyrics, displayedPositionMs) {
        derivedStateOf { extractTwoLyricLines(lyrics, displayedPositionMs) }
    }

    val onScrubUpdate: (Float) -> Unit = { frac ->
        scrubFraction = frac.coerceIn(0f, 1f)
    }
    val onScrubCommit: (Float) -> Unit = { frac ->
        val clamped = frac.coerceIn(0f, 1f)
        scrubFraction = null
        viewModel.seekToPosition((clamped * effectiveDurationMs).toLong())
    }

    AnimatedContent(
        targetState = genreTheme,
        transitionSpec = { fadeIn(tween(280)) togetherWith fadeOut(tween(240)) },
        label = "VelaGenreThemeMorph",
        modifier = modifier.fillMaxSize(),
    ) { activeTheme ->
        when (activeTheme) {
            VelaGenreTheme.MELLOW_FOLK -> MellowFolkPlayerLayout(
                song = song,
                artistText = artistText,
                metaLine = metaLine,
                genreMode = genreMode,
                onCycleGenreMode = onCycleGenreMode,
                twoLineLyrics = twoLineLyrics,
                isPlaying = isPlaying,
                isLiked = isLiked,
                isShuffleOn = isShuffleOn,
                repeatMode = repeatMode,
                displayedPositionMs = displayedPositionMs,
                durationMs = durationMs,
                progressFraction = progressFraction,
                onBack = onBack,
                onToggleLike = onToggleLike,
                onOpenQueue = onOpenQueue,
                onOpenLyrics = onOpenLyrics,
                onScrubUpdate = onScrubUpdate,
                onScrubCommit = onScrubCommit,
                onTogglePlayPause = viewModel::togglePlayPause,
                onPrevious = viewModel::previous,
                onNext = viewModel::next,
                onToggleShuffle = viewModel::toggleShuffle,
                onToggleRepeat = viewModel::toggleRepeat,
            )

            VelaGenreTheme.ROMANCE -> RomanceLoveLetterPlayerLayout(
                song = song,
                artistText = artistText,
                metaLine = metaLine,
                genreMode = genreMode,
                onCycleGenreMode = onCycleGenreMode,
                twoLineLyrics = twoLineLyrics,
                isPlaying = isPlaying,
                isLiked = isLiked,
                isShuffleOn = isShuffleOn,
                repeatMode = repeatMode,
                displayedPositionMs = displayedPositionMs,
                durationMs = durationMs,
                progressFraction = progressFraction,
                onBack = onBack,
                onToggleLike = onToggleLike,
                onOpenLyrics = onOpenLyrics,
                onScrubUpdate = onScrubUpdate,
                onScrubCommit = onScrubCommit,
                onTogglePlayPause = viewModel::togglePlayPause,
                onPrevious = viewModel::previous,
                onNext = viewModel::next,
                onToggleShuffle = viewModel::toggleShuffle,
                onToggleRepeat = viewModel::toggleRepeat,
            )

            VelaGenreTheme.RNB -> RnbBoldFullBleedPlayerLayout(
                song = song,
                artistText = artistText,
                metaLine = metaLine,
                genreMode = genreMode,
                onCycleGenreMode = onCycleGenreMode,
                twoLineLyrics = twoLineLyrics,
                isPlaying = isPlaying,
                isLiked = isLiked,
                isShuffleOn = isShuffleOn,
                repeatMode = repeatMode,
                displayedPositionMs = displayedPositionMs,
                durationMs = durationMs,
                progressFraction = progressFraction,
                onBack = onBack,
                onToggleLike = onToggleLike,
                onOpenLyrics = onOpenLyrics,
                onScrubUpdate = onScrubUpdate,
                onScrubCommit = onScrubCommit,
                onTogglePlayPause = viewModel::togglePlayPause,
                onPrevious = viewModel::previous,
                onNext = viewModel::next,
                onToggleShuffle = viewModel::toggleShuffle,
                onToggleRepeat = viewModel::toggleRepeat,
            )
        }
    }
}

/* =====================================================================
 * 1. MELLOW FOLK — Calm warm white space, large photo on top, small lyrics
 * ===================================================================== */
@Composable
private fun MellowFolkPlayerLayout(
    song: PlayerViewModel.SongUiModel,
    artistText: String,
    metaLine: String,
    genreMode: VelaGenreMode,
    onCycleGenreMode: () -> Unit,
    twoLineLyrics: Pair<String, String>?,
    isPlaying: Boolean,
    isLiked: Boolean,
    isShuffleOn: Boolean,
    repeatMode: Int,
    displayedPositionMs: Long,
    durationMs: Long,
    progressFraction: Float,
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
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 24.dp, vertical = 10.dp),
    ) {
        // Top Bar: Back, Mellow Folk switcher, Queue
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
                    imageVector = MetrolistIcons.AutoMirrored.Filled.ArrowBack,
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
                    imageVector = MetrolistIcons.AutoMirrored.Outlined.QueueMusic,
                    contentDescription = "Queue",
                    tint = ink,
                    modifier = Modifier.size(19.dp),
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        // Large calm framed photograph on top
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(276.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0xFFE4E1D9))
                .border(1.dp, ink.copy(alpha = 0.08f), RoundedCornerShape(20.dp)),
        ) {
            AsyncImage(
                model = song.displayThumbnail,
                contentDescription = song.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }

        Spacer(Modifier.height(26.dp))

        // Track Title + Artist + Real Album/Duration + Clear Like Button
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                Text(
                    text = song.title,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    color = ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = artistText,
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
                    imageVector = if (isLiked) MetrolistIcons.Rounded.Favorite else MetrolistIcons.Rounded.FavoriteBorder,
                    contentDescription = if (isLiked) "Unlike" else "Like",
                    tint = if (isLiked) sage else muted,
                    modifier = Modifier.size(20.dp),
                )
            }
        }

        // Small understated 2-line lyrics with generous breathing white space
        if (twoLineLyrics != null) {
            Spacer(Modifier.height(24.dp))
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

        // Minimal Hairline Scrubber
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
                text = formatVelaDuration(displayedPositionMs),
                style = TextStyle(fontFeatureSettings = "tnum"),
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF5E6A5F),
            )
            Text(
                text = formatVelaDuration(durationMs),
                style = TextStyle(fontFeatureSettings = "tnum"),
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF5E6A5F),
            )
        }

        Spacer(Modifier.height(14.dp))

        // Calm High-Contrast Transport Row
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            IconButton(onClick = onToggleShuffle) {
                Icon(
                    imageVector = MetrolistIcons.Rounded.Shuffle,
                    contentDescription = "Shuffle",
                    tint = if (isShuffleOn) sage else Color(0xFF6B776C),
                    modifier = Modifier.size(20.dp),
                )
            }
            IconButton(onClick = onPrevious) {
                Icon(
                    imageVector = MetrolistIcons.Rounded.SkipPrevious,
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
                Icon(
                    imageVector = if (isPlaying) MetrolistIcons.Rounded.Pause else MetrolistIcons.Rounded.PlayArrow,
                    contentDescription = if (isPlaying) "Pause" else "Play",
                    tint = bg,
                    modifier = Modifier.size(28.dp),
                )
            }
            IconButton(onClick = onNext) {
                Icon(
                    imageVector = MetrolistIcons.Rounded.SkipNext,
                    contentDescription = "Next",
                    tint = ink,
                    modifier = Modifier.size(28.dp),
                )
            }
            IconButton(onClick = onToggleRepeat) {
                Icon(
                    imageVector = if (repeatMode == 1) MetrolistIcons.Rounded.RepeatOne else MetrolistIcons.Rounded.Repeat,
                    contentDescription = "Repeat",
                    tint = if (repeatMode != 0) sage else Color(0xFF6B776C),
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

/* =====================================================================
 * 2. ROMANCE — Love-letter stationery card, circular center photo,
 *    BIG Deep Espresso Play button, locked Sakura Pink & Sage Green
 * ===================================================================== */
@Composable
private fun RomanceLoveLetterPlayerLayout(
    song: PlayerViewModel.SongUiModel,
    artistText: String,
    metaLine: String,
    genreMode: VelaGenreMode,
    onCycleGenreMode: () -> Unit,
    twoLineLyrics: Pair<String, String>?,
    isPlaying: Boolean,
    isLiked: Boolean,
    isShuffleOn: Boolean,
    repeatMode: Int,
    displayedPositionMs: Long,
    durationMs: Long,
    progressFraction: Float,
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
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        // Top Bar: Back, italic serif Romance switcher, Sage Like button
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
                    imageVector = MetrolistIcons.AutoMirrored.Filled.ArrowBack,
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
                    imageVector = if (isLiked) MetrolistIcons.Rounded.Favorite else MetrolistIcons.Rounded.FavoriteBorder,
                    contentDescription = if (isLiked) "Unlike" else "Like",
                    tint = if (isLiked) letterPaper else sage,
                    modifier = Modifier.size(19.dp),
                )
            }
        }

        // Love-Letter Stationery Card with Circular Center Photo
        Surface(
            color = letterPaper,
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, sage.copy(alpha = 0.26f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 24.dp),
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
                    Spacer(Modifier.height(16.dp))
                }

                // Centered Circular Photo with Double Sage/Pink Ring
                Box(
                    modifier = Modifier
                        .size(196.dp)
                        .clip(CircleShape)
                        .background(sakuraPink)
                        .border(1.5.dp, sage.copy(alpha = 0.42f), CircleShape)
                        .padding(5.dp),
                ) {
                    AsyncImage(
                        model = song.displayThumbnail,
                        contentDescription = song.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().clip(CircleShape),
                    )
                }

                Spacer(Modifier.height(16.dp))

                Text(
                    text = song.title,
                    fontFamily = FontFamily.Serif,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Bold,
                    color = espresso,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = artistText,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF5E4C4D),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                if (twoLineLyrics != null) {
                    Spacer(Modifier.height(14.dp))
                    Box(
                        modifier = Modifier
                            .width(48.dp)
                            .height(1.dp)
                            .background(sage.copy(alpha = 0.34f)),
                    )
                    Spacer(Modifier.height(12.dp))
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
                            fontSize = 15.5.sp,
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
                                fontSize = 15.sp,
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

        // Bottom Scrubber + BIG Prominent Deep Espresso Play Button
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 6.dp)) {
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
                    text = formatVelaDuration(displayedPositionMs),
                    style = TextStyle(fontFeatureSettings = "tnum"),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF544344),
                )
                Text(
                    text = formatVelaDuration(durationMs),
                    style = TextStyle(fontFeatureSettings = "tnum"),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF544344),
                )
            }

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                IconButton(onClick = onToggleShuffle) {
                    Icon(
                        imageVector = MetrolistIcons.Rounded.Shuffle,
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
                        imageVector = MetrolistIcons.Rounded.SkipPrevious,
                        contentDescription = "Previous",
                        tint = espresso,
                        modifier = Modifier.size(26.dp),
                    )
                }
                // BIG High-Contrast Deep Espresso Play/Pause Button with subtle Sage ring
                Box(
                    modifier = Modifier
                        .size(82.dp)
                        .clip(CircleShape)
                        .background(sage.copy(alpha = 0.18f))
                        .padding(4.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    VelaCircleButton(
                        size = 74.dp,
                        background = espresso,
                        borderColor = Color.Transparent,
                        onClick = onTogglePlayPause,
                    ) {
                        Icon(
                            imageVector = if (isPlaying) MetrolistIcons.Rounded.Pause else MetrolistIcons.Rounded.PlayArrow,
                            contentDescription = if (isPlaying) "Pause" else "Play",
                            tint = letterPaper,
                            modifier = Modifier.size(32.dp),
                        )
                    }
                }
                VelaCircleButton(
                    size = 44.dp,
                    background = letterPaper.copy(alpha = 0.72f),
                    borderColor = Color.Transparent,
                    onClick = onNext,
                ) {
                    Icon(
                        imageVector = MetrolistIcons.Rounded.SkipNext,
                        contentDescription = "Next",
                        tint = espresso,
                        modifier = Modifier.size(26.dp),
                    )
                }
                IconButton(onClick = onToggleRepeat) {
                    Icon(
                        imageVector = if (repeatMode == 1) MetrolistIcons.Rounded.RepeatOne else MetrolistIcons.Rounded.Repeat,
                        contentDescription = "Repeat",
                        tint = if (repeatMode != 0) sage else Color(0xFF6A5859),
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

/* =====================================================================
 * 3. R&B — Dark & Bold, Full-Screen Background Photo, Top Scrim,
 *    Bold White Typography, Interactive 32-Bar Waveform Scrubber
 * ===================================================================== */
@Composable
private fun RnbBoldFullBleedPlayerLayout(
    song: PlayerViewModel.SongUiModel,
    artistText: String,
    metaLine: String,
    genreMode: VelaGenreMode,
    onCycleGenreMode: () -> Unit,
    twoLineLyrics: Pair<String, String>?,
    isPlaying: Boolean,
    isLiked: Boolean,
    isShuffleOn: Boolean,
    repeatMode: Int,
    displayedPositionMs: Long,
    durationMs: Long,
    progressFraction: Float,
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
        // Full-Screen Background Photo
        AsyncImage(
            model = song.displayThumbnail,
            contentDescription = song.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )

        // Dual-Edge Scrim: strong top scrim for status bar/topbar + deep bottom scrim for bold white text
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
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 24.dp, vertical = 10.dp),
        ) {
            // Top Bar over dark top scrim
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
                        imageVector = MetrolistIcons.AutoMirrored.Filled.ArrowBack,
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
                        imageVector = if (isLiked) MetrolistIcons.Rounded.Favorite else MetrolistIcons.Rounded.FavoriteBorder,
                        contentDescription = if (isLiked) "Unlike" else "Like",
                        tint = if (isLiked) obsidian else Color.White,
                        modifier = Modifier.size(19.dp),
                    )
                }
            }

            Spacer(Modifier.weight(1f))

            // Oversized Bold White Typography
            Text(
                text = song.title,
                fontSize = 42.sp,
                lineHeight = 44.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = artistText,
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

            // Bold White 2-Line Lyrics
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

            Spacer(Modifier.height(22.dp))

            // Interactive 32-Bar Equalizer Waveform Scrubber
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
                    text = formatVelaDuration(displayedPositionMs),
                    style = TextStyle(fontFeatureSettings = "tnum"),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFD8D8D8),
                )
                Text(
                    text = formatVelaDuration(durationMs),
                    style = TextStyle(fontFeatureSettings = "tnum"),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFD8D8D8),
                )
            }

            Spacer(Modifier.height(14.dp))

            // Bold High-Contrast Transport Row
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                IconButton(onClick = onToggleShuffle) {
                    Icon(
                        imageVector = MetrolistIcons.Rounded.Shuffle,
                        contentDescription = "Shuffle",
                        tint = if (isShuffleOn) Color.White else Color(0xFFB8B8B8),
                        modifier = Modifier.size(20.dp),
                    )
                }
                IconButton(onClick = onPrevious) {
                    Icon(
                        imageVector = MetrolistIcons.Rounded.SkipPrevious,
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
                        Icon(
                            imageVector = if (isPlaying) MetrolistIcons.Rounded.Pause else MetrolistIcons.Rounded.PlayArrow,
                            contentDescription = if (isPlaying) "Pause" else "Play",
                            tint = obsidian,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                }
                IconButton(onClick = onNext) {
                    Icon(
                        imageVector = MetrolistIcons.Rounded.SkipNext,
                        contentDescription = "Next",
                        tint = Color.White,
                        modifier = Modifier.size(30.dp),
                    )
                }
                IconButton(onClick = onToggleRepeat) {
                    Icon(
                        imageVector = if (repeatMode == 1) MetrolistIcons.Rounded.RepeatOne else MetrolistIcons.Rounded.Repeat,
                        contentDescription = "Repeat",
                        tint = if (repeatMode != 0) Color.White else Color(0xFFB8B8B8),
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
