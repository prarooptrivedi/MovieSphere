package com.praropp.moviesphere.presentation.login

/**
 * All user interactions on the Login screen are expressed as events.
 * The UI sends these to LoginViewModel.onEvent() — it never calls ViewModel functions directly.
 */
sealed class LoginUiEvent {
    /** Fired on every keystroke in the email/phone field */
    data class EmailChanged(val email: String) : LoginUiEvent()

    /** Fired on every keystroke in the password field */
    data class PasswordChanged(val password: String) : LoginUiEvent()

    /** Toggles the eye icon — shows or hides the password characters */
    data object TogglePasswordVisibility : LoginUiEvent()

    /** User tapped the "Continue" button — triggers the login network call */
    data object LoginClicked : LoginUiEvent()

    /** User tapped "Sign Up" link at the bottom — navigate to SignUp screen */
    data object NavigateToSignUp : LoginUiEvent()

    /** User tapped the back arrow in the top-left corner */
    data object NavigateBack : LoginUiEvent()
}
