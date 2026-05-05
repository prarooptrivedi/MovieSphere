package com.praropp.moviesphere.presentation.signup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.praropp.moviesphere.domain.usecase.signup.SignUpUseCase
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
class SignUpViewModel @Inject constructor(
    private val signUpUseCase: SignUpUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SignUpUiState())
    val uiState: StateFlow<SignUpUiState> = _uiState.asStateFlow()

    private val _sideEffect = Channel<SignUpSideEffect>(Channel.BUFFERED)
    val sideEffect = _sideEffect.receiveAsFlow()

    fun onEvent(event: SignUpUiEvent) {
        when (event) {
            is SignUpUiEvent.EmailChanged          -> _uiState.update { it.copy(email = event.email, error = null) }
            is SignUpUiEvent.MobileNumberChanged   -> _uiState.update { it.copy(mobileNumber = event.mobile, error = null) }
            is SignUpUiEvent.PasswordChanged       -> _uiState.update { it.copy(password = event.password, error = null) }
            SignUpUiEvent.TogglePasswordVisibility -> _uiState.update { it.copy(isPasswordVisible = !it.isPasswordVisible) }
            SignUpUiEvent.SignUpClicked            -> handleSignUp()
            SignUpUiEvent.NavigateBack             -> emit(SignUpSideEffect.NavigateBack)
        }
    }

    private fun handleSignUp() {
        val state = _uiState.value
        when {
            state.email.isBlank() || state.mobileNumber.isBlank() || state.password.isBlank() -> {
                _uiState.update { it.copy(error = "Please fill in all fields") }
                return
            }
            state.password.length < 6 -> {
                _uiState.update { it.copy(error = "Password must be at least 6 characters") }
                return
            }
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            when (val result = signUpUseCase(state.email.trim(), state.password)) {
                is Result.Success -> emit(SignUpSideEffect.NavigateToDashboard)
                is Result.Error   -> _uiState.update { it.copy(isLoading = false, error = result.message) }
                Result.Loading    -> Unit
            }
        }
    }

    private fun emit(effect: SignUpSideEffect) {
        viewModelScope.launch { _sideEffect.send(effect) }
    }
}
