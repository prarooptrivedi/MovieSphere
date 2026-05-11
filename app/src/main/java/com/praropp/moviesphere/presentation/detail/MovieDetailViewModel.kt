package com.praropp.moviesphere.presentation.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.praropp.moviesphere.domain.repository.MovieRepository
import com.praropp.moviesphere.domain.util.Result
import com.praropp.moviesphere.presentation.util.CurrentMovieStore
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MovieDetailViewModel @Inject constructor(
    private val movieRepository: MovieRepository,
    private val currentMovieStore: CurrentMovieStore,
) : ViewModel() {

    private val _uiState = MutableStateFlow(MovieDetailUiState())
    val uiState: StateFlow<MovieDetailUiState> = _uiState.asStateFlow()

    init {
        val movie = currentMovieStore.selectedMovie
        if (movie != null) {
            _uiState.update { it.copy(movie = movie) }
            loadSimilarMovies(movie.id)
        }
    }

    fun toggleWatchlist() {
        _uiState.update { it.copy(isInWatchlist = !it.isInWatchlist) }
    }

    private fun loadSimilarMovies(movieId: Int) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingSimilar = true) }
            when (val result = movieRepository.getSimilarMovies(movieId)) {
                is Result.Success -> _uiState.update {
                    it.copy(similarMovies = result.data, isLoadingSimilar = false)
                }
                is Result.Error -> _uiState.update { it.copy(isLoadingSimilar = false) }
                Result.Loading -> Unit
            }
        }
    }
}
