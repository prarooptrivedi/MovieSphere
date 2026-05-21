package com.praropp.moviesphere.presentation.downloads

import com.praropp.moviesphere.domain.model.DownloadedVideo

data class DownloadsUiState(
    val downloads: List<DownloadedVideo> = emptyList(),
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
)
