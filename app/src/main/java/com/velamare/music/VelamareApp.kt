package com.velamare.music

import android.app.Application
import com.velamare.music.data.local.VelamareDatabase
import com.velamare.music.data.offline.AudioCacheManager
import com.velamare.music.data.offline.AudioDownloadManager
import com.velamare.music.data.repository.LibraryRepository
import com.velamare.music.data.source.InnerTubeMusicSource
import com.velamare.music.data.source.LocalMediaSource
import com.velamare.music.data.source.LrclibLyricsSource
import com.velamare.music.player.VelamarePlayerController
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpTimeout
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient

class VelamareApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}

class AppContainer(appContext: Application) {
    val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    val json: Json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    val httpClient: HttpClient = HttpClient(OkHttp) {
        engine {
            preconfigured = okHttpClient
        }
        install(HttpTimeout) {
            requestTimeoutMillis = 15_000
            connectTimeoutMillis = 10_000
            socketTimeoutMillis = 15_000
        }
    }

    val database: VelamareDatabase = VelamareDatabase.getInstance(appContext)
    val libraryRepository = LibraryRepository(database.libraryDao())

    val innerTubeSource = InnerTubeMusicSource(httpClient, json)
    val localSource = LocalMediaSource(appContext)
    val lyricsSource = LrclibLyricsSource(httpClient, json)

    val audioCacheManager = AudioCacheManager(appContext, okHttpClient)
    val audioDownloadManager = AudioDownloadManager(
        context = appContext,
        okHttpClient = okHttpClient,
        innerTubeSource = innerTubeSource,
        localSource = localSource,
        libraryDao = database.libraryDao(),
        downloadDao = database.downloadDao(),
    )

    val playerController = VelamarePlayerController(
        context = appContext,
        innerTubeSource = innerTubeSource,
        localSource = localSource,
        offlineUriResolver = { trackId -> audioDownloadManager.getOfflineUri(trackId) },
    )
}
