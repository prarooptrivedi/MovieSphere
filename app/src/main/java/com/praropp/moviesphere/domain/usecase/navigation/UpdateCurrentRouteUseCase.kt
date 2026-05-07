package com.praropp.moviesphere.domain.usecase.navigation

import com.praropp.moviesphere.domain.repository.NavigationRepository
import javax.inject.Inject

class UpdateCurrentRouteUseCase @Inject constructor(
    private val navigationRepository: NavigationRepository
) {
    operator fun invoke(route: String) {
        navigationRepository.updateCurrentRoute(route)
    }
}
