package com.velamare.music.data.repository

import androidx.compose.runtime.Immutable
import com.velamare.music.data.CatalogSeed
import com.velamare.music.data.local.LibraryDao
import com.velamare.music.data.local.LikedTrackEntity
import com.velamare.music.data.local.PlayHistoryEntity
import com.velamare.music.data.local.PlaylistEntity
import com.velamare.music.data.local.PlaylistTrackCrossRef
import com.velamare.music.data.local.toDomain
import com.velamare.music.data.local.toEntity
import com.velamare.music.domain.model.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

@Immutable
data class PlaylistSummary(
    val id: Long,
    val name: String,
    val description: String,
    val trackCount: Int,
    val coverModel: Any?,
    val updatedAt: Long,
)

@Immutable
data class HistoryEntry(
    val entryId: Long,
    val track: Track,
    val playedAt: Long,
)

class LibraryRepository(
    private val libraryDao: LibraryDao,
) {
    private val seedArtById: Map<String, Int?> by lazy {
        CatalogSeed.initialTracks.associate { it.id to it.artworkResId }
    }

    val likedTracks: Flow<List<Track>> = libraryDao.observeLikedTracks().map { rows ->
        rows.mapNotNull { it.track?.toDomain() }
    }

    val likedTrackIds: Flow<Set<String>> = libraryDao.observeLikedTrackIds().map { it.toSet() }

    val recentHistory: Flow<List<HistoryEntry>> = libraryDao.observeRecentHistory(limit = 60).map { rows ->
        rows.mapNotNull { row ->
            val track = row.track?.toDomain() ?: return@mapNotNull null
            HistoryEntry(
                entryId = row.entry.entryId,
                track = track,
                playedAt = row.entry.playedAt,
            )
        }
    }

    val playlists: Flow<List<PlaylistSummary>> = libraryDao.observePlaylistSummaries().map { rows ->
        rows.map { row ->
            val cover: Any? = row.coverTrackId?.let { seedArtById[it] } ?: row.coverArtworkUrl
            PlaylistSummary(
                id = row.id,
                name = row.name,
                description = row.description,
                trackCount = row.trackCount,
                coverModel = cover,
                updatedAt = row.updatedAt,
            )
        }
    }

    fun observePlaylistTracks(playlistId: Long): Flow<List<Track>> =
        libraryDao.observePlaylistTracks(playlistId).map { rows ->
            rows.mapNotNull { it.track?.toDomain() }
        }

    fun observePlaylistIdsForTrack(trackId: String): Flow<Set<Long>> =
        libraryDao.observePlaylistIdsContainingTrack(trackId).map { it.toSet() }

    suspend fun seedDefaultsIfNeeded() = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        libraryDao.upsertTracks(CatalogSeed.initialTracks.map { it.toEntity(now) })

        if (libraryDao.countLikedTracks() == 0) {
            CatalogSeed.initialLikedIds.forEachIndexed { idx, trackId ->
                libraryDao.insertLike(
                    LikedTrackEntity(
                        trackId = trackId,
                        likedAt = now - idx * 1_000L,
                    ),
                )
            }
        }

        if (libraryDao.countPlaylists() == 0) {
            val lateNightId = libraryDao.insertPlaylist(
                PlaylistEntity(
                    name = "Late Night",
                    description = "Warm tracks for quiet hours",
                    createdAt = now,
                    updatedAt = now,
                ),
            )
            CatalogSeed.initialTracks
                .filter { it.id in setOf("evaluasi", "bestpart", "nights") }
                .forEachIndexed { idx, track ->
                    libraryDao.insertPlaylistTrack(
                        PlaylistTrackCrossRef(
                            playlistId = lateNightId,
                            trackId = track.id,
                            position = idx,
                            addedAt = now,
                        ),
                    )
                }
        }
    }

    suspend fun toggleLike(track: Track): Boolean = withContext(Dispatchers.IO) {
        libraryDao.upsertTrack(track.toEntity())
        val currentlyLiked = libraryDao.isTrackLiked(track.id)
        if (currentlyLiked) {
            libraryDao.deleteLike(track.id)
            false
        } else {
            libraryDao.insertLike(LikedTrackEntity(trackId = track.id))
            true
        }
    }

    suspend fun recordPlay(track: Track) = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        libraryDao.upsertTrack(track.toEntity(now))
        // Keep history tidy: collapse duplicate plays of the exact same track within 60s
        libraryDao.deleteOlderHistoryForTrack(track.id, now - 60_000L)
        libraryDao.insertHistory(PlayHistoryEntity(trackId = track.id, playedAt = now))
        libraryDao.trimHistory(maxEntries = 200)
    }

    suspend fun clearHistory() = withContext(Dispatchers.IO) {
        libraryDao.clearHistory()
    }

    suspend fun createPlaylist(name: String, description: String = ""): Long? = withContext(Dispatchers.IO) {
        val clean = name.trim()
        if (clean.isEmpty()) return@withContext null
        val now = System.currentTimeMillis()
        libraryDao.insertPlaylist(
            PlaylistEntity(
                name = clean,
                description = description.trim(),
                createdAt = now,
                updatedAt = now,
            ),
        )
    }

    suspend fun renamePlaylist(playlistId: Long, newName: String) = withContext(Dispatchers.IO) {
        val clean = newName.trim()
        if (clean.isNotEmpty()) {
            libraryDao.renamePlaylist(playlistId = playlistId, name = clean)
        }
    }

    suspend fun deletePlaylist(playlistId: Long) = withContext(Dispatchers.IO) {
        libraryDao.deletePlaylist(playlistId)
    }

    suspend fun addTrackToPlaylist(playlistId: Long, track: Track) = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        libraryDao.upsertTrack(track.toEntity(now))
        val pos = libraryDao.nextPlaylistPosition(playlistId)
        libraryDao.insertPlaylistTrack(
            PlaylistTrackCrossRef(
                playlistId = playlistId,
                trackId = track.id,
                position = pos,
                addedAt = now,
            ),
        )
        libraryDao.touchPlaylist(playlistId, now)
    }

    suspend fun removeTrackFromPlaylist(playlistId: Long, trackId: String) = withContext(Dispatchers.IO) {
        libraryDao.removePlaylistTrack(playlistId, trackId)
        libraryDao.touchPlaylist(playlistId)
    }
}
