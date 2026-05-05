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

@HiltViewModel
class LoginViewModel @Inject constructor(
    private val loginUseCase: LoginUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    private val _sideEffect = Channel<LoginSideEffect>(Channel.BUFFERED)
    val sideEffect = _sideEffect.receiveAsFlow()

    fun onEvent(event: LoginUiEvent) {
        when (event) {
            is LoginUiEvent.EmailChanged          -> _uiState.update { it.copy(email = event.email, error = null) }
            is LoginUiEvent.PasswordChanged       -> _uiState.update { it.copy(password = event.password, error = null) }
            LoginUiEvent.TogglePasswordVisibility -> _uiState.update { it.copy(isPasswordVisible = !it.isPasswordVisible) }
            LoginUiEvent.LoginClicked             -> handleLogin()
            LoginUiEvent.NavigateToSignUp         -> emit(LoginSideEffect.NavigateToSignUp)
            LoginUiEvent.NavigateBack             -> emit(LoginSideEffect.NavigateBack)
        }
    }

    private fun handleLogin() {
        val state = _uiState.value
        if (state.email.isBlank() || state.password.isBlank()) {
            _uiState.update { it.copy(error = "Please fill in all fields") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            when (val result = loginUseCase(state.email.trim(), state.password)) {
                is Result.Success -> emit(LoginSideEffect.NavigateToDashboard)
                is Result.Error   -> _uiState.update { it.copy(isLoading = false, error = result.message) }
                Result.Loading    -> Unit
            }
        }
    }

    private fun emit(effect: LoginSideEffect) {
        viewModelScope.launch { _sideEffect.send(effect) }
    }
}
