package com.velamare.music.data.source

import com.velamare.music.data.CatalogSeed
import com.velamare.music.domain.model.LyricLine
import com.velamare.music.domain.model.Track
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.statement.bodyAsText
import io.ktor.http.isSuccess
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

class LrclibLyricsSource(
    private val httpClient: HttpClient,
    private val json: Json,
) {
    private val cache = mutableMapOf<String, List<LyricLine>>()

    suspend fun fetchLyrics(track: Track): List<LyricLine> = withContext(Dispatchers.IO) {
        cache[track.id]?.let { return@withContext it }

        val remote = runCatching {
            val response = httpClient.get("https://lrclib.net/api/get") {
                header("User-Agent", "Velamare/0.1.0 (Android)")
                parameter("track_name", track.title)
                parameter("artist_name", track.artist)
                if (track.album.isNotBlank()) parameter("album_name", track.album)
                if (track.durationMs > 0L) parameter("duration", (track.durationMs / 1000L).toInt())
            }
            if (response.status.isSuccess()) {
                parseResponseObject(json.parseToJsonElement(response.bodyAsText()).jsonObject)
            } else {
                searchFallback(track)
            }
        }.getOrNull().orEmpty()

        val resolved = remote.ifEmpty { CatalogSeed.fallbackLyrics[track.id].orEmpty() }
        if (resolved.isNotEmpty()) {
            cache[track.id] = resolved
        }
        resolved
    }

    private suspend fun searchFallback(track: Track): List<LyricLine> {
        val response = httpClient.get("https://lrclib.net/api/search") {
            header("User-Agent", "Velamare/0.1.0 (Android)")
            parameter("q", "${track.title} ${track.artist}")
        }
        if (!response.status.isSuccess()) return emptyList()
        val arr = json.parseToJsonElement(response.bodyAsText()).jsonArray
        for (el in arr) {
            val obj = el as? JsonObject ?: continue
            val lines = parseResponseObject(obj)
            if (lines.isNotEmpty()) return lines
        }
        return emptyList()
    }

    private fun parseResponseObject(obj: JsonObject): List<LyricLine> {
        val synced = obj["syncedLyrics"]?.jsonPrimitive?.contentOrNull
        if (!synced.isNullOrBlank()) {
            val parsed = parseLrc(synced)
            if (parsed.isNotEmpty()) return parsed
        }
        val plain = obj["plainLyrics"]?.jsonPrimitive?.contentOrNull
        if (!plain.isNullOrBlank()) {
            return plain.lines()
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .mapIndexed { idx, line -> LyricLine(timeMs = idx * 4_500L, text = line) }
        }
        return emptyList()
    }

    private fun parseLrc(lrc: String): List<LyricLine> {
        val regex = Regex("""\[(\d{1,2}):(\d{2})(?:\.(\d{1,3}))?]""")
        val entries = mutableListOf<LyricLine>()
        for (rawLine in lrc.lines()) {
            val matches = regex.findAll(rawLine).toList()
            if (matches.isEmpty()) continue
            val text = rawLine.replace(regex, "").trim()
            if (text.isBlank()) continue
            for (m in matches) {
                val mins = m.groupValues[1].toLongOrNull() ?: continue
                val secs = m.groupValues[2].toLongOrNull() ?: continue
                val fracRaw = m.groupValues[3]
                val millis = when (fracRaw.length) {
                    0 -> 0L
                    1 -> (fracRaw.toLongOrNull() ?: 0L) * 100L
                    2 -> (fracRaw.toLongOrNull() ?: 0L) * 10L
                    else -> fracRaw.take(3).toLongOrNull() ?: 0L
                }
                val timeMs = (mins * 60_000L) + (secs * 1_000L) + millis
                entries.add(LyricLine(timeMs = timeMs, text = text))
            }
        }
        return entries.sortedBy { it.timeMs }
    }
}
