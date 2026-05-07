package com.praropp.moviesphere.domain.usecase.navigation

import com.praropp.moviesphere.domain.repository.NavigationRepository
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

class GetCurrentRouteUseCase @Inject constructor(
    private val navigationRepository: NavigationRepository
) {
    operator fun invoke(): StateFlow<String> {
        return navigationRepository.currentRoute
    }
}
