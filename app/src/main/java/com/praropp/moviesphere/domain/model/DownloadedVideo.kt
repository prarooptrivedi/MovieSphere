package com.praropp.moviesphere.domain.model

data class DownloadedVideo(
    val movieId: Int,
    val title: String,
    val posterPath: String?,
    val localPath: String,
    val sizeBytes: Long,
    val downloadedAt: Long,
    val expiresAt: Long,
    val status: DownloadStatus,
) {
    val isExpired: Boolean get() = System.currentTimeMillis() >= expiresAt
    val daysUntilExpiry: Long
        get() = ((expiresAt - System.currentTimeMillis()) / DAY_MS).coerceAtLeast(0)

    private companion object {
        const val DAY_MS = 24L * 60L * 60L * 1000L
    }
}
