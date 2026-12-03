package com.velamare.music.data.offline

import android.content.Context
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.datasource.okhttp.OkHttpDataSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import java.io.File

/**
 * Manages Media3 SimpleCache for automatic stream audio caching.
 * Replayed songs load directly from disk cache, saving mobile data.
 */
@OptIn(UnstableApi::class)
class AudioCacheManager(
    private val context: Context,
    private val okHttpClient: OkHttpClient,
    private val maxCacheBytes: Long = DEFAULT_MAX_CACHE_BYTES,
) {
    private val cacheDir: File = File(context.cacheDir, "velamare_audio_cache").apply {
        mkdirs()
    }

    private val databaseProvider by lazy {
        StandaloneDatabaseProvider(context.applicationContext)
    }

    private val lock = Any()
    private var simpleCache: SimpleCache? = null

    private val _cacheSizeBytes = MutableStateFlow(0L)
    val cacheSizeBytes: StateFlow<Long> = _cacheSizeBytes.asStateFlow()

    private fun getOrCreateCache(): SimpleCache = synchronized(lock) {
        simpleCache ?: SimpleCache(
            cacheDir,
            LeastRecentlyUsedCacheEvictor(maxCacheBytes),
            databaseProvider,
        ).also { created ->
            simpleCache = created
            _cacheSizeBytes.value = created.cacheSpace
        }
    }

    fun buildCachedDataSourceFactory(): DataSource.Factory {
        val httpFactory = OkHttpDataSource.Factory(okHttpClient)
            .setUserAgent(STREAM_USER_AGENT)

        val cacheFactory = CacheDataSource.Factory()
            .setCache(getOrCreateCache())
            .setUpstreamDataSourceFactory(httpFactory)
            .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)

        // DefaultDataSource serves local file:// & content:// directly, and delegates http(s):// to cacheFactory
        return DefaultDataSource.Factory(context.applicationContext, cacheFactory)
    }

    suspend fun refreshCacheSize(): Long = withContext(Dispatchers.IO) {
        val bytes = runCatching { getOrCreateCache().cacheSpace }.getOrDefault(0L)
        _cacheSizeBytes.value = bytes
        bytes
    }

    suspend fun clearStreamCache() = withContext(Dispatchers.IO) {
        runCatching {
            val cache = getOrCreateCache()
            cache.keys.toList().forEach { key ->
                cache.removeResource(key)
            }
            _cacheSizeBytes.value = cache.cacheSpace
        }
    }

    fun release() = synchronized(lock) {
        runCatching { simpleCache?.release() }
        simpleCache = null
    }

    companion object {
        const val DEFAULT_MAX_CACHE_BYTES: Long = 256L * 1024L * 1024L // 256 MB LRU stream cache
        private const val STREAM_USER_AGENT =
            "com.google.android.apps.youtube.vr.oculus/1.61.48 (Linux; U; Android 12L) gzip"
    }
}
