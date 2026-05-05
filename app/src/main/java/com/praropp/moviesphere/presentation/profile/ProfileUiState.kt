package com.praropp.moviesphere.presentation.profile

import com.praropp.moviesphere.domain.model.Movie

data class ProfileUiState(
    val movies: List<Movie> = emptyList(),
    val currentMovieIndex: Int = 0,
    val currentUserEmail: String = "",
    val isLoading: Boolean = false,
    val error: String? = null,
) {
    val currentMovie: Movie? get() = movies.getOrNull(currentMovieIndex)
}
