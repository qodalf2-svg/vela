package com.velamare.music.domain.model

import androidx.annotation.DrawableRes
import androidx.compose.runtime.Immutable

enum class SourceType {
    CATALOG,
    YOUTUBE_MUSIC,
    LOCAL_DEVICE,
}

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

enum class HomeFilter(val label: String) {
    ALL("All"),
    LATE_NIGHT("Late Night"),
    FOCUS("Focus"),
    DOWNLOADS("Downloads"),
}

enum class RepeatMode {
    OFF,
    ALL,
    ONE,
}

enum class NavTabId(val index: Int, val label: String) {
    HOME(0, "Home"),
    SEARCH(1, "Search"),
    LIBRARY(2, "Library"),
    PROFILE(3, "Profile"),
}

@Immutable
data class Track(
    val id: String,
    val title: String,
    val artist: String,
    val album: String = "",
    val year: Int? = null,
    val durationMs: Long = 0L,
    val artworkUrl: String? = null,
    @DrawableRes val artworkResId: Int? = null,
    val sourceType: SourceType = SourceType.YOUTUBE_MUSIC,
    val streamUri: String? = null,
    val videoId: String? = null,
    val moodTags: Set<HomeFilter> = setOf(HomeFilter.ALL),
    val genreHint: VelaGenreTheme? = null,
) {
    val artworkModel: Any?
        get() = artworkResId ?: artworkUrl

    fun metaLine(fallbackDurationMs: Long = durationMs): String {
        val effectiveDuration = if (fallbackDurationMs > 0L) fallbackDurationMs else durationMs
        return listOfNotNull(
            album.takeIf { it.isNotBlank() },
            year?.toString(),
            formatDurationMs(effectiveDuration).takeIf { effectiveDuration > 0L },
        ).joinToString(" · ")
    }

    fun shortMetaLine(fallbackDurationMs: Long = durationMs): String {
        val effectiveDuration = if (fallbackDurationMs > 0L) fallbackDurationMs else durationMs
        return listOfNotNull(
            artist.takeIf { it.isNotBlank() },
            year?.toString(),
            formatDurationMs(effectiveDuration).takeIf { effectiveDuration > 0L },
        ).joinToString(" · ")
    }
}

@Immutable
data class LyricLine(
    val timeMs: Long,
    val text: String,
)

fun formatDurationMs(ms: Long): String {
    val totalSec = (ms.coerceAtLeast(0L)) / 1000L
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    val sStr = if (secs < 10L) "0$secs" else "$secs"
    return "$mins:$sStr"
}

fun formatDurationPaddedMs(ms: Long): String {
    val totalSec = (ms.coerceAtLeast(0L)) / 1000L
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    val mStr = if (mins < 10L) "0$mins" else "$mins"
    val sStr = if (secs < 10L) "0$secs" else "$secs"
    return "$mStr:$sStr"
}

private val RomanceKeywords = listOf(
    "best part", "daniel caesar", "h.e.r", "freudian", "romance", "love", "valentine",
    "kiss", "sweet", "honey", "lover", "heart", "sayang", "cinta", "kasih", "romantis",
    "hati", "selamanya", "laufey", "keshi", "niki", "tulus", "yura", "pamungkas",
    "rizky febian", "mahalini", "tiara andini", "lyodra", "raisa", "afgan",
)

private val RnbKeywords = listOf(
    "frank ocean", "nights", "blonde", "sza", "weeknd", "brent faiyaz", "giveon",
    "summer walker", "bryson tiller", "partynextdoor", "khalid", "r&b", "rnb",
    "midnight", "after hours", "snooze", "kill bill", "timeless", "drake",
    "kendrick", "tyler", "childish gambino", "jhene aiko", "kehlani", "kali uchis",
    "miguel", "usher", "chris brown", "alicia keys",
)

private val FolkKeywords = listOf(
    "sorai", "nadin", "amizah", "folk", "acoustic", "hindia", "feast", "fourtwnty",
    "banda neira", "payung teduh", "danilla", "sal priadi", "kunto aji", "fiersa",
    "bon iver", "phoebe bridgers", "fleet foxes", "indie", "mellow", "hujan", "senja",
    "pagi", "sepi", "pelan", "berteduh", "lullaby", "ballad",
)

fun resolveGenreTheme(track: Track?, mode: VelaGenreMode): VelaGenreTheme {
    when (mode) {
        VelaGenreMode.MELLOW_FOLK -> return VelaGenreTheme.MELLOW_FOLK
        VelaGenreMode.ROMANCE -> return VelaGenreTheme.ROMANCE
        VelaGenreMode.RNB -> return VelaGenreTheme.RNB
        VelaGenreMode.AUTO -> Unit
    }
    if (track == null) return VelaGenreTheme.MELLOW_FOLK
    track.genreHint?.let { return it }

    val haystack = "${track.title} ${track.artist} ${track.album}".lowercase()
    return when {
        RomanceKeywords.any { haystack.contains(it) } -> VelaGenreTheme.ROMANCE
        FolkKeywords.any { haystack.contains(it) } -> VelaGenreTheme.MELLOW_FOLK
        RnbKeywords.any { haystack.contains(it) } -> VelaGenreTheme.RNB
        else -> {
            when ((track.id.hashCode() and Int.MAX_VALUE) % 3) {
                0 -> VelaGenreTheme.MELLOW_FOLK
                1 -> VelaGenreTheme.ROMANCE
                else -> VelaGenreTheme.RNB
            }
        }
    }
}

fun nextGenreMode(current: VelaGenreMode): VelaGenreMode =
    when (current) {
        VelaGenreMode.AUTO -> VelaGenreMode.MELLOW_FOLK
        VelaGenreMode.MELLOW_FOLK -> VelaGenreMode.ROMANCE
        VelaGenreMode.ROMANCE -> VelaGenreMode.RNB
        VelaGenreMode.RNB -> VelaGenreMode.AUTO
    }
