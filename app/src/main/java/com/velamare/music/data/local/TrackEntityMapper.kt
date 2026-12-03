package com.velamare.music.data.local

import com.velamare.music.data.CatalogSeed
import com.velamare.music.domain.model.HomeFilter
import com.velamare.music.domain.model.SourceType
import com.velamare.music.domain.model.Track
import com.velamare.music.domain.model.VelaGenreTheme

private val seedArtworkById: Map<String, Int?> by lazy {
    CatalogSeed.initialTracks.associate { it.id to it.artworkResId }
}

fun Track.toEntity(nowMs: Long = System.currentTimeMillis()): TrackEntity = TrackEntity(
    id = id,
    title = title,
    artist = artist,
    album = album,
    year = year,
    durationMs = durationMs,
    artworkUrl = artworkUrl,
    sourceType = sourceType.name,
    streamUri = streamUri,
    videoId = videoId,
    moodTagsCsv = moodTags.joinToString(",") { it.name },
    genreHint = genreHint?.name,
    updatedAt = nowMs,
)

fun TrackEntity.toDomain(): Track {
    val parsedSource = runCatching { SourceType.valueOf(sourceType) }
        .getOrDefault(SourceType.YOUTUBE_MUSIC)
    val parsedMoods = moodTagsCsv
        .split(",")
        .mapNotNull { token ->
            val trimmed = token.trim()
            if (trimmed.isEmpty()) null else runCatching { HomeFilter.valueOf(trimmed) }.getOrNull()
        }
        .toSet()
        .ifEmpty { setOf(HomeFilter.ALL) }
    val parsedGenre = genreHint?.let { name ->
        runCatching { VelaGenreTheme.valueOf(name) }.getOrNull()
    }

    return Track(
        id = id,
        title = title,
        artist = artist,
        album = album,
        year = year,
        durationMs = durationMs,
        artworkUrl = artworkUrl,
        artworkResId = seedArtworkById[id],
        sourceType = parsedSource,
        streamUri = streamUri,
        videoId = videoId,
        moodTags = parsedMoods,
        genreHint = parsedGenre,
    )
}
