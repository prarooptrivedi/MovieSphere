package com.praropp.moviesphere.presentation.dashboard

import com.praropp.moviesphere.domain.model.Movie

data class DashboardUiState(
    val bannerMovie: Movie? = null,
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)
