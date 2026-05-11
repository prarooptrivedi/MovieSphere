package com.praropp.moviesphere.presentation.clips

import com.praropp.moviesphere.domain.model.ClipVideo

data class ClipsUiState(
    val clips: List<ClipVideo>    = emptyList(),
    val isInitialLoading: Boolean = false,
    val isLoadingMore: Boolean    = false,
    val errorMessage: String?     = null,
    val currentPage: Int          = 0,
    val isMuted: Boolean          = false,
    val likedIds: Set<Int>        = emptySet(),
)
