package com.watrooshkadev.musichub.integrations.youtube

data class YouTubeTrack(
    val id: String,
    val title: String,
    val artist: String,
    val durationSeconds: Long,
    val thumbnailUrl: String?,
    val pageUrl: String
)
