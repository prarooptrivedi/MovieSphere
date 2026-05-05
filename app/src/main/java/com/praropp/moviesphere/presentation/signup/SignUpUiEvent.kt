package com.praropp.moviesphere.presentation.signup

sealed class SignUpUiEvent {
    data class EmailChanged(val email: String) : SignUpUiEvent()
    data class MobileNumberChanged(val mobile: String) : SignUpUiEvent()
    data class PasswordChanged(val password: String) : SignUpUiEvent()
    data object TogglePasswordVisibility : SignUpUiEvent()
    data object SignUpClicked : SignUpUiEvent()
    data object NavigateBack : SignUpUiEvent()
}
