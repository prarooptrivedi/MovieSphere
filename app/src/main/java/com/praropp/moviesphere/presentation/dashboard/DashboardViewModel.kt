package com.praropp.moviesphere.presentation.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.praropp.moviesphere.domain.model.Movie
import com.praropp.moviesphere.domain.usecase.movie.GetPopularMoviesSectionUseCase
import com.praropp.moviesphere.domain.usecase.movie.GetTopRatedMoviesUseCase
import com.praropp.moviesphere.domain.usecase.movie.GetUpcomingMoviesUseCase
import com.praropp.moviesphere.domain.usecase.movie.ObservePopularMoviesUseCase
import com.praropp.moviesphere.domain.usecase.movie.ObserveTopRatedMoviesUseCase
import com.praropp.moviesphere.domain.usecase.movie.ObserveUpcomingMoviesUseCase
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
    private val observePopularMoviesUseCase: ObservePopularMoviesUseCase,
    private val observeUpcomingMoviesUseCase: ObserveUpcomingMoviesUseCase,
    private val observeTopRatedMoviesUseCase: ObserveTopRatedMoviesUseCase,
    private val getPopularMoviesSectionUseCase: GetPopularMoviesSectionUseCase,
    private val getUpcomingMoviesUseCase: GetUpcomingMoviesUseCase,
    private val getTopRatedMoviesUseCase: GetTopRatedMoviesUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(DashboardUiState())
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

    init {
        observePopularPageOne()
        observeUpcomingPageOne()
        observeTopRatedPageOne()
    }

    // ── Cached page 1 (Flow, silent refresh) ─────────────────────────────────

    private fun observePopularPageOne() {
        viewModelScope.launch {
            observePopularMoviesUseCase().collect { page1 ->
                _uiState.update { it.copy(popularPage1 = page1, isLoading = false) }
            }
        }
    }

    private fun observeUpcomingPageOne() {
        viewModelScope.launch {
            observeUpcomingMoviesUseCase().collect { page1 ->
                _uiState.update { it.copy(upcomingPage1 = page1) }
            }
        }
    }

    private fun observeTopRatedPageOne() {
        viewModelScope.launch {
            observeTopRatedMoviesUseCase().collect { page1 ->
                _uiState.update { it.copy(topRatedPage1 = page1) }
            }
        }
    }

    // ── Pagination (network only, in-memory extras) ──────────────────────────

    fun loadMorePopular() {
        val state = _uiState.value
        if (state.isLoadingMorePopular) return
        if (state.popularPage >= state.popularTotalPages) return
        fetchPopularPage(state.popularPage + 1)
    }

    fun loadMoreUpcoming() {
        val state = _uiState.value
        if (state.isLoadingMoreUpcoming) return
        if (state.upcomingPage >= state.upcomingTotalPages) return
        fetchUpcomingPage(state.upcomingPage + 1)
    }

    fun loadMoreTopRated() {
        val state = _uiState.value
        if (state.isLoadingMoreTopRated) return
        if (state.topRatedPage >= state.topRatedTotalPages) return
        fetchTopRatedPage(state.topRatedPage + 1)
    }

    private fun fetchPopularPage(page: Int) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMorePopular = true) }
            when (val result = getPopularMoviesSectionUseCase(page)) {
                is Result.Success -> _uiState.update { state ->
                    state.copy(
                        popularExtras = appendUnique(state.popularExtras, result.data.movies, state.popularPage1),
                        popularPage = result.data.currentPage,
                        popularTotalPages = result.data.totalPages,
                        isLoadingMorePopular = false,
                    )
                }
                is Result.Error -> _uiState.update {
                    it.copy(isLoadingMorePopular = false, errorMessage = result.message)
                }
                Result.Loading -> Unit
            }
        }
    }

    private fun fetchUpcomingPage(page: Int) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMoreUpcoming = true) }
            when (val result = getUpcomingMoviesUseCase(page)) {
                is Result.Success -> _uiState.update { state ->
                    state.copy(
                        upcomingExtras = appendUnique(state.upcomingExtras, result.data.movies, state.upcomingPage1),
                        upcomingPage = result.data.currentPage,
                        upcomingTotalPages = result.data.totalPages,
                        isLoadingMoreUpcoming = false,
                    )
                }
                is Result.Error -> _uiState.update {
                    it.copy(isLoadingMoreUpcoming = false, errorMessage = result.message)
                }
                Result.Loading -> Unit
            }
        }
    }

    private fun fetchTopRatedPage(page: Int) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMoreTopRated = true) }
            when (val result = getTopRatedMoviesUseCase(page)) {
                is Result.Success -> _uiState.update { state ->
                    state.copy(
                        topRatedExtras = appendUnique(state.topRatedExtras, result.data.movies, state.topRatedPage1),
                        topRatedPage = result.data.currentPage,
                        topRatedTotalPages = result.data.totalPages,
                        isLoadingMoreTopRated = false,
                    )
                }
                is Result.Error -> _uiState.update {
                    it.copy(isLoadingMoreTopRated = false, errorMessage = result.message)
                }
                Result.Loading -> Unit
            }
        }
    }

    // Skip movies whose id already appears in the cached page 1 or earlier
    // extras — guards against duplicates if page 1 has shifted since cache.
    private fun appendUnique(
        currentExtras: List<Movie>,
        newPage: List<Movie>,
        page1: List<Movie>,
    ): List<Movie> {
        val seen = (page1.asSequence() + currentExtras.asSequence()).map { it.id }.toHashSet()
        val deduped = newPage.filter { seen.add(it.id) }
        return currentExtras + deduped
    }
}
