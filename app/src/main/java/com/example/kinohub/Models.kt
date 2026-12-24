package com.example.kinohub

import java.io.Serializable

enum class MediaType {
    MOVIE, SERIES, CHANNEL
}

data class Episode(
    val number: Int,
    val title: String,
    val streamUrl: String
) : Serializable

data class MediaItem(
    val id: String,
    val title: String,
    val type: MediaType,
    val year: Int,
    val rating: Double,
    val genre: String,
    val country: String,
    val duration: String,
    val quality: String,
    val description: String,
    val posterUrl: String = "",
    val streamUrl: String = "",
    val episodes: List<Episode> = emptyList(),
    val accentHex: String = "#2563EB"
) : Serializable {
    fun primaryStreamUrl(): String =
        if (streamUrl.isNotBlank()) streamUrl else episodes.firstOrNull()?.streamUrl.orEmpty()
}

data class WatchEntry(
    val itemId: String,
    val episodeNumber: Int,
    val positionMs: Long,
    val durationMs: Long,
    val updatedAt: Long
)
