package com.praropp.moviesphere.presentation.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.praropp.moviesphere.domain.usecase.login.LoginUseCase
import com.praropp.moviesphere.domain.util.Result
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * ViewModel for the Login screen.
 *
 * Responsibilities:
 *  - Hold and update [LoginUiState] in response to user events
 *  - Validate input before triggering the network call
 *  - Run [LoginUseCase] and translate the result into state updates or side effects
 *  - Send one-shot [LoginSideEffect] values for navigation / snackbars
 */
@HiltViewModel
class LoginViewModel @Inject constructor(
    private val loginUseCase: LoginUseCase,   // domain use-case that delegates to AuthRepository
) : ViewModel() {

    // Backing mutable state — only the ViewModel writes to this
    private val _uiState = MutableStateFlow(LoginUiState())

    // Exposed as read-only StateFlow so the UI can observe it
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    // Buffered channel so side effects are not dropped if the collector isn't ready yet
    private val _sideEffect = Channel<LoginSideEffect>(Channel.BUFFERED)

    // UI collects this flow inside a LaunchedEffect to handle one-shot events
    val sideEffect = _sideEffect.receiveAsFlow()

    /**
     * Single entry-point for all user interactions.
     * The UI sends a [LoginUiEvent] here instead of calling ViewModel methods directly.
     */
    fun onEvent(event: LoginUiEvent) {
        when (event) {
            // Update email in state and clear any previous error
            is LoginUiEvent.EmailChanged          -> _uiState.update { it.copy(email = event.email, error = null) }

            // Update password in state and clear any previous error
            is LoginUiEvent.PasswordChanged       -> _uiState.update { it.copy(password = event.password, error = null) }

            // Flip the password-visibility flag (shows/hides the eye icon transformation)
            LoginUiEvent.TogglePasswordVisibility -> _uiState.update { it.copy(isPasswordVisible = !it.isPasswordVisible) }

            // User pressed "Continue" — validate then call Firebase
            LoginUiEvent.LoginClicked             -> handleLogin()

            // User tapped "Sign Up" link — emit navigation side effect
            LoginUiEvent.NavigateToSignUp         -> emit(LoginSideEffect.NavigateToSignUp)

            // User tapped back arrow — emit navigation side effect
            LoginUiEvent.NavigateBack             -> emit(LoginSideEffect.NavigateBack)
        }
    }

    /**
     * Validates the form and, if valid, calls [LoginUseCase] on the IO dispatcher.
     *
     * Flow:
     *  1. Guard clause: show error if either field is blank (no network call made)
     *  2. Set isLoading = true to show the spinner and disable the button
     *  3. Invoke [LoginUseCase] — suspends until Firebase responds
     *  4a. Success → emit [LoginSideEffect.NavigateToProfile] (back stack is cleared in NavGraph)
     *  4b. Error   → set error message in state and stop loading spinner
     */
    private fun handleLogin() {
        val state = _uiState.value

        // Client-side validation: both fields must be non-empty
        if (state.email.isBlank() || state.password.isBlank()) {
            _uiState.update { it.copy(error = "Please fill in all fields") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }

            // email.trim() removes accidental leading/trailing spaces before sending to Firebase
            when (val result = loginUseCase(state.email.trim(), state.password)) {
                is Result.Success -> emit(LoginSideEffect.NavigateToProfile)
                is Result.Error   -> _uiState.update { it.copy(isLoading = false, error = result.message) }
                Result.Loading    -> Unit  // LoginUseCase never emits Loading — handled for exhaustiveness
            }
        }
    }

    /**
     * Helper to send a side effect from any coroutine scope.
     * Wraps Channel.send() inside viewModelScope so it never runs on a cancelled scope.
     */
    private fun emit(effect: LoginSideEffect) {
        viewModelScope.launch { _sideEffect.send(effect) }
    }
}
