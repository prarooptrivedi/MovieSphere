package com.praropp.moviesphere.presentation.profile

sealed class ProfileUiEvent {
    data class ProfileSelected(val profileId: Int) : ProfileUiEvent()
    data object AddProfile : ProfileUiEvent()
    data object EditProfiles : ProfileUiEvent()
}
