package com.velamare.music.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import com.velamare.music.domain.model.HomeFilter
import com.velamare.music.domain.model.SourceType

@Entity(tableName = "tracks")
data class TrackEntity(
    @PrimaryKey val id: String,
    val title: String,
    val artist: String,
    val album: String = "",
    val year: Int? = null,
    val durationMs: Long = 0L,
    val artworkUrl: String? = null,
    val sourceType: String = SourceType.YOUTUBE_MUSIC.name,
    val streamUri: String? = null,
    val videoId: String? = null,
    val moodTagsCsv: String = HomeFilter.ALL.name,
    val genreHint: String? = null,
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "liked_tracks")
data class LikedTrackEntity(
    @PrimaryKey val trackId: String,
    val likedAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "play_history",
    indices = [
        Index(value = ["trackId"]),
        Index(value = ["playedAt"]),
    ],
)
data class PlayHistoryEntity(
    @PrimaryKey(autoGenerate = true) val entryId: Long = 0L,
    val trackId: String,
    val playedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val description: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "playlist_tracks",
    primaryKeys = ["playlistId", "trackId"],
    foreignKeys = [
        ForeignKey(
            entity = PlaylistEntity::class,
            parentColumns = ["id"],
            childColumns = ["playlistId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["playlistId"]),
        Index(value = ["trackId"]),
    ],
)
data class PlaylistTrackCrossRef(
    val playlistId: Long,
    val trackId: String,
    val position: Int = 0,
    val addedAt: Long = System.currentTimeMillis(),
)

enum class DownloadState {
    QUEUED,
    DOWNLOADING,
    COMPLETED,
    FAILED,
}

@Entity(tableName = "downloaded_tracks")
data class DownloadedTrackEntity(
    @PrimaryKey val trackId: String,
    val localFilePath: String,
    val fileSizeBytes: Long = 0L,
    val status: String = DownloadState.QUEUED.name,
    val progress: Float = 0f,
    val downloadedAt: Long = System.currentTimeMillis(),
    val errorMessage: String? = null,
)

data class LikedTrackWithMeta(
    @Embedded val liked: LikedTrackEntity,
    @Relation(parentColumn = "trackId", entityColumn = "id")
    val track: TrackEntity?,
)

data class HistoryWithTrack(
    @Embedded val entry: PlayHistoryEntity,
    @Relation(parentColumn = "trackId", entityColumn = "id")
    val track: TrackEntity?,
)

data class PlaylistTrackWithMeta(
    @Embedded val ref: PlaylistTrackCrossRef,
    @Relation(parentColumn = "trackId", entityColumn = "id")
    val track: TrackEntity?,
)

data class DownloadedTrackWithMeta(
    @Embedded val download: DownloadedTrackEntity,
    @Relation(parentColumn = "trackId", entityColumn = "id")
    val track: TrackEntity?,
)

data class PlaylistSummaryRow(
    val id: Long,
    val name: String,
    val description: String,
    val createdAt: Long,
    val updatedAt: Long,
    val trackCount: Int,
    val coverTrackId: String?,
    val coverArtworkUrl: String?,
)
