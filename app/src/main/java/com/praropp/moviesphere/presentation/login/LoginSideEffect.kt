package com.praropp.moviesphere.presentation.login

sealed class LoginSideEffect {
    data object NavigateToProfile : LoginSideEffect()
    data object NavigateToSignUp  : LoginSideEffect()
    data object NavigateBack      : LoginSideEffect()
    data class ShowSnackbar(val message: String) : LoginSideEffect()
}
