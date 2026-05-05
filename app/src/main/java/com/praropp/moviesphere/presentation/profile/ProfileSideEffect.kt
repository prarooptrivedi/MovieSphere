package com.praropp.moviesphere.presentation.profile

sealed class ProfileSideEffect {
    data object NavigateToDashboard : ProfileSideEffect()
}
