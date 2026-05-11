package com.praropp.moviesphere.domain.model

data class ClipVideo(
    val id: Int,
    val thumbnailUrl: String,
    val videoUrl: String,
    val authorName: String,
    val durationSeconds: Int,
)
