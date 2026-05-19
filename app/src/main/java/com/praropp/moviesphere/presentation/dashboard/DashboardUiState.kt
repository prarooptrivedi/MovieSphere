package com.praropp.moviesphere.presentation.dashboard

import com.praropp.moviesphere.domain.model.Movie

data class DashboardUiState(
    val isLoading: Boolean = false,
    val errorMessage: String? = null,

    // Page 1 of each section comes from the Room cache via Flow and is
    // refreshed silently in the background. Extras hold pages 2+ that the
    // user lazy-loads via pagination (network-only, in-memory).
    val popularPage1: List<Movie> = emptyList(),
    val popularExtras: List<Movie> = emptyList(),
    val popularPage: Int = 1,
    val popularTotalPages: Int = Int.MAX_VALUE,
    val isLoadingMorePopular: Boolean = false,

    val upcomingPage1: List<Movie> = emptyList(),
    val upcomingExtras: List<Movie> = emptyList(),
    val upcomingPage: Int = 1,
    val upcomingTotalPages: Int = Int.MAX_VALUE,
    val isLoadingMoreUpcoming: Boolean = false,

    val topRatedPage1: List<Movie> = emptyList(),
    val topRatedExtras: List<Movie> = emptyList(),
    val topRatedPage: Int = 1,
    val topRatedTotalPages: Int = Int.MAX_VALUE,
    val isLoadingMoreTopRated: Boolean = false,
) {
    val popularMovies: List<Movie>  get() = popularPage1 + popularExtras
    val upcomingMovies: List<Movie> get() = upcomingPage1 + upcomingExtras
    val topRatedMovies: List<Movie> get() = topRatedPage1 + topRatedExtras
    val bannerMovie: Movie?         get() = popularPage1.firstOrNull()
}
