package com.praropp.moviesphere.presentation.signup

sealed class SignUpSideEffect {
    data object NavigateToProfile : SignUpSideEffect()
    data object NavigateBack      : SignUpSideEffect()
    data class ShowSnackbar(val message: String) : SignUpSideEffect()
}
