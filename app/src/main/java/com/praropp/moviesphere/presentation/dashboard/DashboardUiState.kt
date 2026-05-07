package com.praropp.moviesphere.presentation.dashboard

import com.praropp.moviesphere.domain.model.Movie

data class DashboardUiState(
    val bannerMovie: Movie? = null,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,

    val upcomingMovies: List<Movie> = emptyList(),
    val upcomingPage: Int = 0,
    val upcomingTotalPages: Int = 1,
    val isLoadingMoreUpcoming: Boolean = false,

    val popularMovies: List<Movie> = emptyList(),
    val popularPage: Int = 0,
    val popularTotalPages: Int = 1,
    val isLoadingMorePopular: Boolean = false,

    val topRatedMovies: List<Movie> = emptyList(),
    val topRatedPage: Int = 0,
    val topRatedTotalPages: Int = 1,
    val isLoadingMoreTopRated: Boolean = false,
)
