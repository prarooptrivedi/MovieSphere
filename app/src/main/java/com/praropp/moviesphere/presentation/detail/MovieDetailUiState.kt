package com.praropp.moviesphere.presentation.detail

import com.praropp.moviesphere.domain.model.Movie

data class MovieDetailUiState(
    val movie: Movie? = null,
    val similarMovies: List<Movie> = emptyList(),
    val isLoadingSimilar: Boolean = false,
    val isInWatchlist: Boolean = false,
)
