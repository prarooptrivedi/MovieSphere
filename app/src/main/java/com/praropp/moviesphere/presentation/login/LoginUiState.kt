package com.praropp.moviesphere.presentation.login

/**
 * Represents the current state of the Login screen.
 * This is the single source of truth that the UI renders from.
 *
 * @param email           Text currently typed in the email/phone field
 * @param password        Text currently typed in the password field
 * @param isPasswordVisible Whether the password is shown as plain text (true) or dots (false)
 * @param isLoading       True while the login network call is in-flight — disables the button and shows a spinner
 * @param error           Non-null error message to display below the fields when login fails
 */
data class LoginUiState(
    val email: String = "",
    val password: String = "",
    val isPasswordVisible: Boolean = false,
    val isLoading: Boolean = false,
    val error: String? = null,
)
