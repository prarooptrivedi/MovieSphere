package com.praropp.moviesphere.domain.model

data class DownloadProgress(
    val status: DownloadStatus?,
    val percent: Int?,
    val bytesDownloaded: Long = 0L,
    val bytesTotal: Long = 0L,
    val errorMessage: String? = null,
) {
    val hasKnownSize: Boolean get() = bytesTotal > 0L
    val bytesRemaining: Long get() = (bytesTotal - bytesDownloaded).coerceAtLeast(0L)

    companion object {
        val Idle = DownloadProgress(status = null, percent = null)
    }
}
