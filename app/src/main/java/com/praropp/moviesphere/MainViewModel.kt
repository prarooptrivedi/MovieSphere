package com.praropp.moviesphere

import androidx.lifecycle.ViewModel
import com.praropp.moviesphere.domain.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class MainViewModel @Inject constructor(
    authRepository: AuthRepository,
) : ViewModel() {

    val isLoggedIn: Boolean = authRepository.isLoggedIn()
}
