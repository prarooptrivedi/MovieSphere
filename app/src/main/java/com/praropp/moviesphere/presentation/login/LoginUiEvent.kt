package com.praropp.moviesphere.presentation.login

sealed class LoginUiEvent {
    data class EmailChanged(val email: String) : LoginUiEvent()
    data class PasswordChanged(val password: String) : LoginUiEvent()
    data object TogglePasswordVisibility : LoginUiEvent()
    data object LoginClicked : LoginUiEvent()
    data object NavigateToSignUp : LoginUiEvent()
    data object NavigateBack : LoginUiEvent()
}
