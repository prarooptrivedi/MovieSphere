package com.praropp.moviesphere.presentation.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.praropp.moviesphere.data.local.preferences.AuthPreferences
import com.praropp.moviesphere.domain.usecase.movie.ObservePopularMoviesUseCase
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
    private val observePopularMoviesUseCase: ObservePopularMoviesUseCase,
    private val authPreferences: AuthPreferences,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    private val _sideEffect = Channel<ProfileSideEffect>(Channel.BUFFERED)
    val sideEffect = _sideEffect.receiveAsFlow()

    private var cyclingStarted = false

    init {
        _uiState.update { it.copy(currentUserEmail = authPreferences.getEmail().orEmpty()) }
        observeMovies()
    }

    private fun observeMovies() {
        viewModelScope.launch {
            // Cache emits instantly (empty list on first install). The same Flow
            // re-emits silently when WorkManager / onStart refresh writes new
            // rows — the UI just sees the next movie list and crossfades.
            observePopularMoviesUseCase().collect { movies ->
                _uiState.update { state ->
                    state.copy(
                        movies = movies,
                        // Keep the current backdrop visible during a silent refresh;
                        // clamp the cycle index so it never points past the new list.
                        currentMovieIndex = if (movies.isEmpty()) 0
                        else state.currentMovieIndex.coerceAtMost(movies.size - 1),
                        isLoading = false,
                        error = null,
                    )
                }
                if (movies.isNotEmpty() && !cyclingStarted) {
                    cyclingStarted = true
                    startCycling()
                }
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
            ProfileUiEvent.AddProfile   -> Unit
            ProfileUiEvent.EditProfiles -> Unit
        }
    }
}
