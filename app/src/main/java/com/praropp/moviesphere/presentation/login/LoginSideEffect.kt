package com.praropp.moviesphere.presentation.login

/**
 * One-shot effects emitted by LoginViewModel that the UI should react to exactly once.
 * Sent through a Channel so they are never lost on recomposition.
 *
 * Side effects are used for navigation and transient UI (snackbars) because
 * those do not belong in the persistent UiState.
 */
sealed class LoginSideEffect {
    /** Login succeeded — navigate to the Profile selection screen and clear the back stack */
    data object NavigateToProfile : LoginSideEffect()

    /** User tapped "Sign Up" — push the SignUp screen */
    data object NavigateToSignUp  : LoginSideEffect()

    /** User tapped the back arrow — pop the current screen */
    data object NavigateBack      : LoginSideEffect()

    /** Show a transient snackbar message (reserved for future use) */
    data class ShowSnackbar(val message: String) : LoginSideEffect()
}
