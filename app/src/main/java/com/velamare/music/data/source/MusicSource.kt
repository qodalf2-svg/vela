package com.velamare.music.data.source

import com.velamare.music.domain.model.Track

interface MusicSource {
    val name: String
    suspend fun search(query: String): List<Track>
    suspend fun resolveStreamUrl(track: Track): String?
}
