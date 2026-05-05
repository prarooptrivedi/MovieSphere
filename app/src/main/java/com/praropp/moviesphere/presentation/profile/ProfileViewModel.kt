package com.praropp.moviesphere.presentation.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.praropp.moviesphere.data.local.preferences.AuthPreferences
import com.praropp.moviesphere.domain.usecase.movie.GetPopularMoviesUseCase
import com.praropp.moviesphere.domain.util.Result
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val getPopularMoviesUseCase: GetPopularMoviesUseCase,
    private val authPreferences: AuthPreferences,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    private val _sideEffect = Channel<ProfileSideEffect>(Channel.BUFFERED)
    val sideEffect = _sideEffect.receiveAsFlow()

    init {
        _uiState.update { it.copy(currentUserEmail = authPreferences.getEmail().orEmpty()) }
        loadMovies()
    }

    private fun loadMovies() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            when (val result = getPopularMoviesUseCase()) {
                is Result.Success -> {
                    _uiState.update { it.copy(movies = result.data, isLoading = false) }
                    startCycling()
                }
                is Result.Error -> _uiState.update { it.copy(isLoading = false, error = result.message) }
                Result.Loading  -> Unit
            }
        }
    }

    private fun startCycling() {
        viewModelScope.launch {
            while (true) {
                delay(10_000L)
                _uiState.update { state ->
                    if (state.movies.isEmpty()) return@update state
                    state.copy(currentMovieIndex = (state.currentMovieIndex + 1) % state.movies.size)
                }
            }
        }
    }

    fun onEvent(event: ProfileUiEvent) {
        when (event) {
            is ProfileUiEvent.ProfileSelected -> viewModelScope.launch {
                _sideEffect.send(ProfileSideEffect.NavigateToDashboard)
            }
            ProfileUiEvent.AddProfile   -> Unit // future: navigate to add profile
            ProfileUiEvent.EditProfiles -> Unit // future: navigate to edit profiles
        }
    }
}
