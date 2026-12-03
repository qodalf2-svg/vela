package com.velamare.music.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface LibraryDao {

    // --- Tracks cache ---

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTrack(track: TrackEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTracks(tracks: List<TrackEntity>)

    @Query("SELECT * FROM tracks WHERE id = :trackId LIMIT 1")
    suspend fun getTrackById(trackId: String): TrackEntity?

    // --- Liked Songs ---

    @Transaction
    @Query("SELECT * FROM liked_tracks ORDER BY likedAt DESC")
    fun observeLikedTracks(): Flow<List<LikedTrackWithMeta>>

    @Query("SELECT trackId FROM liked_tracks")
    fun observeLikedTrackIds(): Flow<List<String>>

    @Query("SELECT COUNT(*) FROM liked_tracks")
    suspend fun countLikedTracks(): Int

    @Query("SELECT EXISTS(SELECT 1 FROM liked_tracks WHERE trackId = :trackId)")
    suspend fun isTrackLiked(trackId: String): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLike(entity: LikedTrackEntity)

    @Query("DELETE FROM liked_tracks WHERE trackId = :trackId")
    suspend fun deleteLike(trackId: String)

    // --- Play History ---

    @Transaction
    @Query("SELECT * FROM play_history ORDER BY playedAt DESC LIMIT :limit")
    fun observeRecentHistory(limit: Int = 50): Flow<List<HistoryWithTrack>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHistory(entry: PlayHistoryEntity)

    @Query("DELETE FROM play_history WHERE trackId = :trackId AND playedAt < :cutoffMs")
    suspend fun deleteOlderHistoryForTrack(trackId: String, cutoffMs: Long)

    @Query("DELETE FROM play_history WHERE entryId NOT IN (SELECT entryId FROM play_history ORDER BY playedAt DESC LIMIT :maxEntries)")
    suspend fun trimHistory(maxEntries: Int = 200)

    @Query("DELETE FROM play_history")
    suspend fun clearHistory()

    // --- Playlists ---

    @Query(
        """
        SELECT p.id, p.name, p.description, p.createdAt, p.updatedAt,
               COUNT(pt.trackId) AS trackCount,
               (SELECT pt2.trackId FROM playlist_tracks pt2
                WHERE pt2.playlistId = p.id
                ORDER BY pt2.position ASC, pt2.addedAt ASC LIMIT 1) AS coverTrackId,
               (SELECT t.artworkUrl FROM playlist_tracks pt3
                INNER JOIN tracks t ON t.id = pt3.trackId
                WHERE pt3.playlistId = p.id
                ORDER BY pt3.position ASC, pt3.addedAt ASC LIMIT 1) AS coverArtworkUrl
        FROM playlists p
        LEFT JOIN playlist_tracks pt ON p.id = pt.playlistId
        GROUP BY p.id
        ORDER BY p.updatedAt DESC
        """,
    )
    fun observePlaylistSummaries(): Flow<List<PlaylistSummaryRow>>

    @Transaction
    @Query("SELECT * FROM playlist_tracks WHERE playlistId = :playlistId ORDER BY position ASC, addedAt ASC")
    fun observePlaylistTracks(playlistId: Long): Flow<List<PlaylistTrackWithMeta>>

    @Query("SELECT playlistId FROM playlist_tracks WHERE trackId = :trackId")
    fun observePlaylistIdsContainingTrack(trackId: String): Flow<List<Long>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylist(playlist: PlaylistEntity): Long

    @Query("UPDATE playlists SET name = :name, updatedAt = :updatedAt WHERE id = :playlistId")
    suspend fun renamePlaylist(playlistId: Long, name: String, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE playlists SET updatedAt = :updatedAt WHERE id = :playlistId")
    suspend fun touchPlaylist(playlistId: Long, updatedAt: Long = System.currentTimeMillis())

    @Query("DELETE FROM playlists WHERE id = :playlistId")
    suspend fun deletePlaylist(playlistId: Long)

    @Query("SELECT COALESCE(MAX(position), -1) + 1 FROM playlist_tracks WHERE playlistId = :playlistId")
    suspend fun nextPlaylistPosition(playlistId: Long): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertPlaylistTrack(ref: PlaylistTrackCrossRef)

    @Query("DELETE FROM playlist_tracks WHERE playlistId = :playlistId AND trackId = :trackId")
    suspend fun removePlaylistTrack(playlistId: Long, trackId: String)

    @Query("SELECT COUNT(*) FROM playlists")
    suspend fun countPlaylists(): Int
}
