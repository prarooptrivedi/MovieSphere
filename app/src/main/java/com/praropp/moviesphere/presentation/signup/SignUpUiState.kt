package com.praropp.moviesphere.presentation.signup

data class SignUpUiState(
    val email: String = "",
    val mobileNumber: String = "",
    val password: String = "",
    val isPasswordVisible: Boolean = false,
    val isLoading: Boolean = false,
    val error: String? = null,
)
