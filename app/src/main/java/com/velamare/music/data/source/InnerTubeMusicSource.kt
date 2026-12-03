package com.velamare.music.data.source

import com.velamare.music.domain.model.HomeFilter
import com.velamare.music.domain.model.SourceType
import com.velamare.music.domain.model.Track
import io.ktor.client.HttpClient
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject

/**
 * Isolated YouTube Music InnerTube source module.
 * Decoupled from Player & UI so client version / endpoint changes require editing only this file.
 */
class InnerTubeMusicSource(
    private val httpClient: HttpClient,
    private val json: Json,
) : MusicSource {

    override val name: String = "YouTube Music"

    override suspend fun search(query: String): List<Track> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return@withContext emptyList()

        val payload = buildJsonObject {
            putJsonObject("context") {
                putJsonObject("client") {
                    put("clientName", "WEB_REMIX")
                    put("clientVersion", "1.20250219.01.00")
                    put("hl", "en")
                    put("gl", "US")
                }
            }
            put("query", trimmed)
            // Filter: Songs on YouTube Music
            put("params", "EgWKAQIIAWoMEAMQBBAJEAoQBRAV")
        }

        val raw = httpClient.post("https://music.youtube.com/youtubei/v1/search?prettyPrint=false") {
            contentType(ContentType.Application.Json)
            header("User-Agent", WEB_USER_AGENT)
            header("Origin", "https://music.youtube.com")
            header("Referer", "https://music.youtube.com/")
            setBody(payload.toString())
        }.bodyAsText()

        val root = json.parseToJsonElement(raw).jsonObject
        val items = mutableListOf<JsonObject>()
        collectMusicItems(root, items)

        items.mapNotNull { parseTrack(it) }.distinctBy { it.videoId ?: it.id }
    }

    override suspend fun resolveStreamUrl(track: Track): String? = withContext(Dispatchers.IO) {
        if (!track.streamUri.isNullOrBlank()) return@withContext track.streamUri

        val resolvedVideoId = track.videoId?.takeIf { it.isNotBlank() }
            ?: runCatching { search("${track.title} ${track.artist}").firstOrNull()?.videoId }.getOrNull()
            ?: return@withContext null

        val clients = listOf(
            PlayerClientConfig(
                clientName = "ANDROID_VR",
                clientVersion = "1.61.48",
                userAgent = "com.google.android.apps.youtube.vr.oculus/1.61.48 (Linux; U; Android 12L; eureka-user Build/SQ3A.220605.009.A1) gzip",
                androidSdkVersion = 32,
            ),
            PlayerClientConfig(
                clientName = "IOS",
                clientVersion = "19.45.4",
                userAgent = "com.google.ios.youtube/19.45.4 (iPhone16,2; U; CPU iOS 18_1_0 like Mac OS X;)",
                deviceModel = "iPhone16,2",
                osVersion = "18.1.0.22B83",
            ),
            PlayerClientConfig(
                clientName = "ANDROID_MUSIC",
                clientVersion = "7.27.52",
                userAgent = "com.google.android.apps.youtube.music/7.27.52 (Linux; U; Android 14) gzip",
                androidSdkVersion = 34,
            ),
        )

        for (client in clients) {
            val url = runCatching { fetchAudioStream(resolvedVideoId, client) }.getOrNull()
            if (!url.isNullOrBlank()) return@withContext url
        }
        null
    }

    private suspend fun fetchAudioStream(videoId: String, cfg: PlayerClientConfig): String? {
        val payload = buildJsonObject {
            putJsonObject("context") {
                putJsonObject("client") {
                    put("clientName", cfg.clientName)
                    put("clientVersion", cfg.clientVersion)
                    put("hl", "en")
                    put("gl", "US")
                    cfg.androidSdkVersion?.let { put("androidSdkVersion", it) }
                    cfg.deviceModel?.let { put("deviceModel", it) }
                    cfg.osVersion?.let { put("osVersion", it) }
                }
            }
            put("videoId", videoId)
            put("contentCheckOk", true)
            put("racyCheckOk", true)
        }

        val raw = httpClient.post("https://www.youtube.com/youtubei/v1/player?prettyPrint=false") {
            contentType(ContentType.Application.Json)
            header("User-Agent", cfg.userAgent)
            setBody(payload.toString())
        }.bodyAsText()

        val root = json.parseToJsonElement(raw).jsonObject
        val streamingData = root["streamingData"]?.jsonObject ?: return null
        val adaptive = streamingData["adaptiveFormats"]?.jsonArray ?: JsonArray(emptyList())
        val formats = streamingData["formats"]?.jsonArray ?: JsonArray(emptyList())

        val candidates = (adaptive + formats).mapNotNull { el ->
            val obj = el as? JsonObject ?: return@mapNotNull null
            val url = obj["url"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
            val mime = obj["mimeType"]?.jsonPrimitive?.contentOrNull.orEmpty()
            val bitrate = obj["bitrate"]?.jsonPrimitive?.intOrNull ?: 0
            val isAudioOnly = mime.startsWith("audio/")
            val isMp4Audio = mime.startsWith("audio/mp4")
            StreamCandidate(url = url, isAudioOnly = isAudioOnly, isMp4Audio = isMp4Audio, bitrate = bitrate)
        }

        // Prefer highest-bitrate M4A audio-only, then any audio-only, then muxed fallback
        return candidates
            .sortedWith(
                compareByDescending<StreamCandidate> { it.isAudioOnly }
                    .thenByDescending { it.isMp4Audio }
                    .thenByDescending { it.bitrate },
            )
            .firstOrNull()
            ?.url
    }

    private fun collectMusicItems(element: JsonElement, out: MutableList<JsonObject>) {
        when (element) {
            is JsonObject -> {
                val renderer = element["musicResponsiveListItemRenderer"] as? JsonObject
                if (renderer != null) {
                    out.add(renderer)
                }
                element.values.forEach { collectMusicItems(it, out) }
            }
            is JsonArray -> element.forEach { collectMusicItems(it, out) }
            is JsonPrimitive -> Unit
        }
    }

    private fun parseTrack(renderer: JsonObject): Track? {
        val videoId = renderer["playlistItemData"]?.jsonObject?.get("videoId")?.jsonPrimitive?.contentOrNull
            ?: findVideoIdDeep(renderer)
            ?: return null

        val flexColumns = renderer["flexColumns"]?.jsonArray ?: return null
        val title = flexColumns.getOrNull(0)?.let { extractRunsText(it) }?.takeIf { it.isNotBlank() }
            ?: return null

        val secondaryParts = flexColumns.getOrNull(1)?.let { extractRunsList(it) }.orEmpty()
            .map { it.trim() }
            .filter { it.isNotBlank() && it != "•" && it != "·" && it != "Song" && it != "Video" }

        var durationMs = 0L
        var artist = "Unknown Artist"
        var album = ""

        val filteredMeta = mutableListOf<String>()
        for (part in secondaryParts) {
            val parsedDuration = parseClockToMs(part)
            if (parsedDuration != null) {
                durationMs = parsedDuration
            } else if (!part.endsWith("plays", ignoreCase = true) && !part.endsWith("views", ignoreCase = true)) {
                filteredMeta.add(part)
            }
        }

        if (filteredMeta.isNotEmpty()) {
            artist = filteredMeta[0]
        }
        if (filteredMeta.size >= 2) {
            album = filteredMeta[1]
        }

        val thumbUrl = renderer["thumbnail"]
            ?.jsonObject?.get("musicThumbnailRenderer")
            ?.jsonObject?.get("thumbnail")
            ?.jsonObject?.get("thumbnails")
            ?.jsonArray
            ?.lastOrNull()
            ?.jsonObject?.get("url")
            ?.jsonPrimitive?.contentOrNull
            ?.replace(Regex("=w\\d+-h\\d+"), "=w720-h720")

        return Track(
            id = "ytm_$videoId",
            title = title,
            artist = artist,
            album = album,
            durationMs = durationMs,
            artworkUrl = thumbUrl,
            sourceType = SourceType.YOUTUBE_MUSIC,
            videoId = videoId,
            moodTags = setOf(HomeFilter.ALL),
        )
    }

    private fun findVideoIdDeep(element: JsonElement): String? =
        when (element) {
            is JsonObject -> {
                element["videoId"]?.jsonPrimitive?.contentOrNull?.takeIf { it.length in 8..16 }
                    ?: element.values.firstNotNullOfOrNull { findVideoIdDeep(it) }
            }
            is JsonArray -> element.firstNotNullOfOrNull { findVideoIdDeep(it) }
            is JsonPrimitive -> null
        }

    private fun extractRunsText(element: JsonElement): String =
        extractRunsList(element).joinToString("")

    private fun extractRunsList(element: JsonElement): List<String> {
        val runs = mutableListOf<String>()
        fun walk(el: JsonElement) {
            when (el) {
                is JsonObject -> {
                    val runsArr = el["runs"] as? JsonArray
                    if (runsArr != null) {
                        runsArr.forEach { r ->
                            (r as? JsonObject)?.get("text")?.jsonPrimitive?.contentOrNull?.let { runs.add(it) }
                        }
                    } else {
                        el.values.forEach { walk(it) }
                    }
                }
                is JsonArray -> el.forEach { walk(it) }
                is JsonPrimitive -> Unit
            }
        }
        walk(element)
        return runs
    }

    private fun parseClockToMs(text: String): Long? {
        val parts = text.split(":")
        if (parts.size !in 2..3) return null
        val nums = parts.map { it.toLongOrNull() ?: return null }
        return when (nums.size) {
            2 -> (nums[0] * 60L + nums[1]) * 1000L
            3 -> (nums[0] * 3600L + nums[1] * 60L + nums[2]) * 1000L
            else -> null
        }
    }

    private data class PlayerClientConfig(
        val clientName: String,
        val clientVersion: String,
        val userAgent: String,
        val androidSdkVersion: Int? = null,
        val deviceModel: String? = null,
        val osVersion: String? = null,
    )

    private data class StreamCandidate(
        val url: String,
        val isAudioOnly: Boolean,
        val isMp4Audio: Boolean,
        val bitrate: Int,
    )

    companion object {
        private const val WEB_USER_AGENT =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
    }
}
