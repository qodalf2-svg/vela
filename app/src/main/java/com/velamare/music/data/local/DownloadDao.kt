package com.velamare.music.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface DownloadDao {

    @Transaction
    @Query("SELECT * FROM downloaded_tracks ORDER BY downloadedAt DESC")
    fun observeAllDownloads(): Flow<List<DownloadedTrackWithMeta>>

    @Query("SELECT trackId FROM downloaded_tracks WHERE status = 'COMPLETED'")
    fun observeCompletedTrackIds(): Flow<List<String>>

    @Query("SELECT COALESCE(SUM(fileSizeBytes), 0) FROM downloaded_tracks WHERE status = 'COMPLETED'")
    fun observeTotalDownloadedBytes(): Flow<Long>

    @Query("SELECT * FROM downloaded_tracks WHERE trackId = :trackId LIMIT 1")
    suspend fun getByTrackId(trackId: String): DownloadedTrackEntity?

    @Query("SELECT * FROM downloaded_tracks")
    suspend fun getAllSnapshot(): List<DownloadedTrackEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: DownloadedTrackEntity)

    @Query("UPDATE downloaded_tracks SET status = :status, progress = :progress, errorMessage = :errorMessage WHERE trackId = :trackId")
    suspend fun updateProgress(
        trackId: String,
        status: String,
        progress: Float,
        errorMessage: String? = null,
    )

    @Query("DELETE FROM downloaded_tracks WHERE trackId = :trackId")
    suspend fun deleteByTrackId(trackId: String)

    @Query("DELETE FROM downloaded_tracks")
    suspend fun deleteAll()
}
