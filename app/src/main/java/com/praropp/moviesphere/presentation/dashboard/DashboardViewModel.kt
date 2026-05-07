package com.praropp.moviesphere.presentation.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.praropp.moviesphere.domain.usecase.movie.GetPopularMoviesSectionUseCase
import com.praropp.moviesphere.domain.usecase.movie.GetPopularMoviesUseCase
import com.praropp.moviesphere.domain.usecase.movie.GetTopRatedMoviesUseCase
import com.praropp.moviesphere.domain.usecase.movie.GetUpcomingMoviesUseCase
import com.praropp.moviesphere.domain.util.Result
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val getPopularMoviesUseCase: GetPopularMoviesUseCase,
    private val getPopularMoviesSectionUseCase: GetPopularMoviesSectionUseCase,
    private val getUpcomingMoviesUseCase: GetUpcomingMoviesUseCase,
    private val getTopRatedMoviesUseCase: GetTopRatedMoviesUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(DashboardUiState())
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

    init {
        fetchBannerMovie()
        fetchUpcomingMovies(page = 1)
        fetchPopularMovies(page = 1)
        fetchTopRatedMovies(page = 1)
    }

    fun loadMoreUpcoming() {
        val state = _uiState.value
        if (state.isLoadingMoreUpcoming) return
        if (state.upcomingPage >= state.upcomingTotalPages) return
        fetchUpcomingMovies(page = state.upcomingPage + 1)
    }

    fun loadMorePopular() {
        val state = _uiState.value
        if (state.isLoadingMorePopular) return
        if (state.popularPage >= state.popularTotalPages) return
        fetchPopularMovies(page = state.popularPage + 1)
    }

    fun loadMoreTopRated() {
        val state = _uiState.value
        if (state.isLoadingMoreTopRated) return
        if (state.topRatedPage >= state.topRatedTotalPages) return
        fetchTopRatedMovies(page = state.topRatedPage + 1)
    }

    private fun fetchBannerMovie() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            when (val result = getPopularMoviesUseCase()) {
                is Result.Success -> _uiState.update {
                    it.copy(bannerMovie = result.data.firstOrNull(), isLoading = false)
                }
                is Result.Error -> _uiState.update {
                    it.copy(errorMessage = result.message, isLoading = false)
                }
                Result.Loading -> Unit
            }
        }
    }

    private fun fetchUpcomingMovies(page: Int) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMoreUpcoming = true) }
            when (val result = getUpcomingMoviesUseCase(page)) {
                is Result.Success -> _uiState.update { state ->
                    val movies = if (page == 1) result.data.movies
                    else state.upcomingMovies + result.data.movies
                    state.copy(
                        upcomingMovies = movies,
                        upcomingPage = result.data.currentPage,
                        upcomingTotalPages = result.data.totalPages,
                        isLoadingMoreUpcoming = false,
                    )
                }
                is Result.Error -> _uiState.update { it.copy(isLoadingMoreUpcoming = false) }
                Result.Loading -> Unit
            }
        }
    }

    private fun fetchPopularMovies(page: Int) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMorePopular = true) }
            when (val result = getPopularMoviesSectionUseCase(page)) {
                is Result.Success -> _uiState.update { state ->
                    val movies = if (page == 1) result.data.movies
                    else state.popularMovies + result.data.movies
                    state.copy(
                        popularMovies = movies,
                        popularPage = result.data.currentPage,
                        popularTotalPages = result.data.totalPages,
                        isLoadingMorePopular = false,
                    )
                }
                is Result.Error -> _uiState.update { it.copy(isLoadingMorePopular = false) }
                Result.Loading -> Unit
            }
        }
    }

    private fun fetchTopRatedMovies(page: Int) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMoreTopRated = true) }
            when (val result = getTopRatedMoviesUseCase(page)) {
                is Result.Success -> _uiState.update { state ->
                    val movies = if (page == 1) result.data.movies
                    else state.topRatedMovies + result.data.movies
                    state.copy(
                        topRatedMovies = movies,
                        topRatedPage = result.data.currentPage,
                        topRatedTotalPages = result.data.totalPages,
                        isLoadingMoreTopRated = false,
                    )
                }
                is Result.Error -> _uiState.update { it.copy(isLoadingMoreTopRated = false) }
                Result.Loading -> Unit
            }
        }
    }
}
