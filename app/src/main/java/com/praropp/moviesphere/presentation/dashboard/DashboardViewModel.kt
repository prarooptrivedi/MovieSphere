package com.praropp.moviesphere.presentation.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.praropp.moviesphere.domain.usecase.movie.GetPopularMoviesUseCase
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
    private val getPopularMoviesUseCase: GetPopularMoviesUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(DashboardUiState())
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

    init {
        fetchBannerMovie()
    }

    private fun fetchBannerMovie() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            when (val result = getPopularMoviesUseCase()) {
                is Result.Success -> _uiState.update {
                    it.copy(
                        bannerMovie = result.data.firstOrNull(),
                        isLoading = false
                    )
                }
                is Result.Error -> _uiState.update {
                    it.copy(errorMessage = result.message, isLoading = false)
                }
                Result.Loading -> Unit
            }
        }
    }
}
