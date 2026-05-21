package com.praropp.moviesphere.presentation.detail

import com.praropp.moviesphere.domain.model.AudioSubtitleInfo
import com.praropp.moviesphere.domain.model.Cast
import com.praropp.moviesphere.domain.model.DownloadStatus
import com.praropp.moviesphere.domain.model.Movie

data class MovieDetailUiState(
    val movie: Movie? = null,
    val cast: List<Cast> = emptyList(),
    val audioSubtitleInfo: AudioSubtitleInfo? = null,
    val similarMovies: List<Movie> = emptyList(),
    val isLoadingSimilar: Boolean = false,
    val isInWatchlist: Boolean = false,
    val trailerKey: String? = null,
    val downloadStatus: DownloadStatus? = null,
    val downloadPercent: Int? = null,
    val downloadBytesDownloaded: Long = 0L,
    val downloadBytesTotal: Long = 0L,
    val downloadMessage: String? = null,
)
