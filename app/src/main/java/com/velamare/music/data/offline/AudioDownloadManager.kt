package com.velamare.music.data.offline

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.Immutable
import com.velamare.music.data.local.DownloadDao
import com.velamare.music.data.local.DownloadState
import com.velamare.music.data.local.DownloadedTrackEntity
import com.velamare.music.data.local.LibraryDao
import com.velamare.music.data.local.toDomain
import com.velamare.music.data.local.toEntity
import com.velamare.music.data.source.InnerTubeMusicSource
import com.velamare.music.data.source.LocalMediaSource
import com.velamare.music.domain.model.SourceType
import com.velamare.music.domain.model.Track
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

@Immutable
data class DownloadedTrackItem(
    val track: Track,
    val localFilePath: String,
    val fileSizeBytes: Long,
    val state: DownloadState,
    val progress: Float,
    val downloadedAt: Long,
    val errorMessage: String? = null,
)

/**
 * Downloads audio tracks to app-private offline storage and tracks state in Room.
 * Playback resolves offline files first so downloaded songs play with zero mobile data.
 */
class AudioDownloadManager(
    private val context: Context,
    private val okHttpClient: OkHttpClient,
    private val innerTubeSource: InnerTubeMusicSource,
    private val localSource: LocalMediaSource,
    private val libraryDao: LibraryDao,
    private val downloadDao: DownloadDao,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val activeJobs = ConcurrentHashMap<String, Job>()

    private val offlineDir: File = File(context.filesDir, "offline_audio").apply {
        mkdirs()
    }

    private val _activeProgress = MutableStateFlow<Map<String, Float>>(emptyMap())
    val activeProgress: StateFlow<Map<String, Float>> = _activeProgress.asStateFlow()

    val downloads: Flow<List<DownloadedTrackItem>> = downloadDao.observeAllDownloads().map { rows ->
        rows.mapNotNull { row ->
            val track = row.track?.toDomain() ?: return@mapNotNull null
            val parsedState = runCatching { DownloadState.valueOf(row.download.status) }
                .getOrDefault(DownloadState.FAILED)
            DownloadedTrackItem(
                track = track,
                localFilePath = row.download.localFilePath,
                fileSizeBytes = row.download.fileSizeBytes,
                state = parsedState,
                progress = row.download.progress,
                downloadedAt = row.download.downloadedAt,
                errorMessage = row.download.errorMessage,
            )
        }
    }

    val downloadedTrackIds: Flow<Set<String>> = downloadDao.observeCompletedTrackIds().map { it.toSet() }

    val totalDownloadedBytes: Flow<Long> = downloadDao.observeTotalDownloadedBytes()

    suspend fun getOfflineUri(trackId: String): String? = withContext(Dispatchers.IO) {
        val entry = downloadDao.getByTrackId(trackId) ?: return@withContext null
        if (entry.status != DownloadState.COMPLETED.name) return@withContext null
        val file = File(entry.localFilePath)
        if (file.exists() && file.length() > 0L) {
            Uri.fromFile(file).toString()
        } else {
            downloadDao.deleteByTrackId(trackId)
            null
        }
    }

    fun downloadTrack(track: Track) {
        if (track.sourceType == SourceType.LOCAL_DEVICE) return
        if (activeJobs[track.id]?.isActive == true) return

        val job = scope.launch {
            val targetFile = File(offlineDir, "${sanitizeFileName(track.id)}.m4a")
            val partFile = File(offlineDir, "${sanitizeFileName(track.id)}.m4a.part")
            try {
                libraryDao.upsertTrack(track.toEntity())
                downloadDao.upsert(
                    DownloadedTrackEntity(
                        trackId = track.id,
                        localFilePath = targetFile.absolutePath,
                        fileSizeBytes = 0L,
                        status = DownloadState.QUEUED.name,
                        progress = 0f,
                        downloadedAt = System.currentTimeMillis(),
                        errorMessage = null,
                    ),
                )
                setProgress(track.id, 0.02f)

                val streamUrl = when (track.sourceType) {
                    SourceType.LOCAL_DEVICE -> localSource.resolveStreamUrl(track)
                    SourceType.YOUTUBE_MUSIC, SourceType.CATALOG -> innerTubeSource.resolveStreamUrl(track)
                }

                if (streamUrl.isNullOrBlank()) {
                    markFailed(track.id, targetFile.absolutePath, "Could not resolve audio stream")
                    return@launch
                }

                downloadDao.updateProgress(track.id, DownloadState.DOWNLOADING.name, 0.05f, null)
                setProgress(track.id, 0.05f)

                val request = Request.Builder()
                    .url(streamUrl)
                    .header("User-Agent", DOWNLOAD_USER_AGENT)
                    .build()

                okHttpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        markFailed(track.id, targetFile.absolutePath, "HTTP ${response.code}")
                        return@launch
                    }
                    val body = response.body ?: run {
                        markFailed(track.id, targetFile.absolutePath, "Empty audio response")
                        return@launch
                    }

                    val contentLength = body.contentLength()
                    var downloadedBytes = 0L
                    var lastEmittedStep = -1

                    body.byteStream().use { input ->
                        FileOutputStream(partFile).use { output ->
                            val buffer = ByteArray(16 * 1024)
                            while (true) {
                                if (!isActive) throw CancellationException("Download cancelled")
                                val read = input.read(buffer)
                                if (read == -1) break
                                output.write(buffer, 0, read)
                                downloadedBytes += read

                                if (contentLength > 0L) {
                                    val fraction = (downloadedBytes.toFloat() / contentLength.toFloat()).coerceIn(0.05f, 0.99f)
                                    val step = (fraction * 20).toInt()
                                    if (step != lastEmittedStep) {
                                        lastEmittedStep = step
                                        setProgress(track.id, fraction)
                                        downloadDao.updateProgress(track.id, DownloadState.DOWNLOADING.name, fraction, null)
                                    }
                                }
                            }
                            output.flush()
                        }
                    }

                    if (downloadedBytes <= 0L) {
                        partFile.delete()
                        markFailed(track.id, targetFile.absolutePath, "Downloaded file was empty")
                        return@launch
                    }

                    if (targetFile.exists()) targetFile.delete()
                    if (!partFile.renameTo(targetFile)) {
                        partFile.copyTo(targetFile, overwrite = true)
                        partFile.delete()
                    }

                    downloadDao.upsert(
                        DownloadedTrackEntity(
                            trackId = track.id,
                            localFilePath = targetFile.absolutePath,
                            fileSizeBytes = targetFile.length(),
                            status = DownloadState.COMPLETED.name,
                            progress = 1f,
                            downloadedAt = System.currentTimeMillis(),
                            errorMessage = null,
                        ),
                    )
                    clearProgress(track.id)
                }
            } catch (ce: CancellationException) {
                partFile.delete()
                clearProgress(track.id)
                downloadDao.deleteByTrackId(track.id)
                throw ce
            } catch (t: Throwable) {
                partFile.delete()
                markFailed(track.id, targetFile.absolutePath, t.message ?: "Download error")
            } finally {
                activeJobs.remove(track.id)
            }
        }
        activeJobs[track.id] = job
    }

    fun cancelDownload(trackId: String) {
        activeJobs.remove(trackId)?.cancel()
        clearProgress(trackId)
    }

    suspend fun deleteDownload(trackId: String) = withContext(Dispatchers.IO) {
        cancelDownload(trackId)
        val entry = downloadDao.getByTrackId(trackId)
        if (entry != null) {
            runCatching { File(entry.localFilePath).delete() }
            runCatching { File("${entry.localFilePath}.part").delete() }
        }
        downloadDao.deleteByTrackId(trackId)
    }

    suspend fun clearAllDownloads() = withContext(Dispatchers.IO) {
        activeJobs.keys.toList().forEach { cancelDownload(it) }
        downloadDao.getAllSnapshot().forEach { entry ->
            runCatching { File(entry.localFilePath).delete() }
            runCatching { File("${entry.localFilePath}.part").delete() }
        }
        offlineDir.listFiles()?.forEach { runCatching { it.delete() } }
        downloadDao.deleteAll()
    }

    private suspend fun markFailed(trackId: String, filePath: String, message: String) {
        clearProgress(trackId)
        downloadDao.upsert(
            DownloadedTrackEntity(
                trackId = trackId,
                localFilePath = filePath,
                fileSizeBytes = 0L,
                status = DownloadState.FAILED.name,
                progress = 0f,
                downloadedAt = System.currentTimeMillis(),
                errorMessage = message,
            ),
        )
    }

    private fun setProgress(trackId: String, fraction: Float) {
        _activeProgress.update { it + (trackId to fraction) }
    }

    private fun clearProgress(trackId: String) {
        _activeProgress.update { it - trackId }
    }

    private fun sanitizeFileName(raw: String): String =
        raw.replace(Regex("[^a-zA-Z0-9._-]"), "_").take(80)

    companion object {
        private const val DOWNLOAD_USER_AGENT =
            "com.google.android.apps.youtube.vr.oculus/1.61.48 (Linux; U; Android 12L) gzip"
    }
}

fun formatStorageSize(bytes: Long): String {
    if (bytes <= 0L) return "0 B"
    val kb = bytes / 1024.0
    if (kb < 1024.0) return String.format(Locale.US, "%.0f KB", kb)
    val mb = kb / 1024.0
    if (mb < 1024.0) return String.format(Locale.US, "%.1f MB", mb)
    val gb = mb / 1024.0
    return String.format(Locale.US, "%.2f GB", gb)
}
