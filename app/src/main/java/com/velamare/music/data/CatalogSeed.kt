package com.velamare.music.data

import com.velamare.music.R
import com.velamare.music.domain.model.HomeFilter
import com.velamare.music.domain.model.LyricLine
import com.velamare.music.domain.model.SourceType
import com.velamare.music.domain.model.Track
import com.velamare.music.domain.model.VelaGenreTheme

object CatalogSeed {
    val initialTracks: List<Track> = listOf(
        Track(
            id = "evaluasi",
            title = "Evaluasi",
            artist = "Hindia",
            album = "Menari Dengan Bayangan",
            year = 2019,
            durationMs = 194_000L,
            artworkResId = R.drawable.art_hero,
            sourceType = SourceType.CATALOG,
            moodTags = setOf(HomeFilter.ALL, HomeFilter.LATE_NIGHT, HomeFilter.FOCUS),
            genreHint = VelaGenreTheme.MELLOW_FOLK,
        ),
        Track(
            id = "sorai",
            title = "Sorai",
            artist = "Nadin Amizah",
            album = "Sorai (Single)",
            year = 2019,
            durationMs = 278_000L,
            artworkResId = R.drawable.art_pine,
            sourceType = SourceType.CATALOG,
            moodTags = setOf(HomeFilter.ALL, HomeFilter.FOCUS),
            genreHint = VelaGenreTheme.MELLOW_FOLK,
        ),
        Track(
            id = "bestpart",
            title = "Best Part",
            artist = "Daniel Caesar, H.E.R.",
            album = "Freudian",
            year = 2017,
            durationMs = 209_000L,
            artworkResId = R.drawable.art_coffee,
            sourceType = SourceType.CATALOG,
            moodTags = setOf(HomeFilter.ALL, HomeFilter.LATE_NIGHT),
            genreHint = VelaGenreTheme.ROMANCE,
        ),
        Track(
            id = "nights",
            title = "Nights",
            artist = "Frank Ocean",
            album = "Blonde",
            year = 2016,
            durationMs = 307_000L,
            artworkResId = R.drawable.art_rnb,
            sourceType = SourceType.CATALOG,
            moodTags = setOf(HomeFilter.ALL, HomeFilter.LATE_NIGHT),
            genreHint = VelaGenreTheme.RNB,
        ),
        Track(
            id = "secukupnya",
            title = "Secukupnya",
            artist = "Hindia",
            album = "Menari Dengan Bayangan",
            year = 2019,
            durationMs = 205_000L,
            artworkResId = R.drawable.art_amber,
            sourceType = SourceType.CATALOG,
            moodTags = setOf(HomeFilter.ALL, HomeFilter.FOCUS),
            genreHint = VelaGenreTheme.MELLOW_FOLK,
        ),
    )

    val initialLikedIds: Set<String> = setOf("evaluasi", "sorai", "bestpart", "nights")

    val fallbackLyrics: Map<String, List<LyricLine>> = mapOf(
        "evaluasi" to listOf(
            LyricLine(0L, "Bilas semua yang pernah kau sesali,"),
            LyricLine(6_000L, "yang masih kau simpan rapi di dalam hati."),
            LyricLine(14_000L, "Esok masih ada, mari kita coba lagi."),
        ),
        "sorai" to listOf(
            LyricLine(0L, "Langit dan laut saling membantu,"),
            LyricLine(6_000L, "mencipta awan hujan pun turun."),
            LyricLine(14_000L, "Ketika dunia tak lagi berpihak,"),
            LyricLine(21_000L, "kau dan aku tetap punya jalan pulang."),
        ),
        "bestpart" to listOf(
            LyricLine(0L, "You're the coffee that I need in the morning"),
            LyricLine(5_000L, "You're my sunshine in the rain when it's pouring"),
            LyricLine(12_000L, "Won't you give yourself to me"),
            LyricLine(18_000L, "Give it all, oh"),
        ),
        "nights" to listOf(
            LyricLine(0L, "'Round your city, 'round the clock"),
            LyricLine(5_000L, "Everybody needs you"),
            LyricLine(12_000L, "No, you can't make everybody equal"),
            LyricLine(18_000L, "Although you got beaucoup family"),
        ),
        "secukupnya" to listOf(
            LyricLine(0L, "Kapan terakhir kali kamu dapat tertidur tenang?"),
            LyricLine(7_000L, "Tak perlu memikirkan tentang apa yang akan datang."),
        ),
    )
}
