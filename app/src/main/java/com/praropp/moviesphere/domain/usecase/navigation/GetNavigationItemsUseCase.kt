package com.praropp.moviesphere.domain.usecase.navigation

import com.praropp.moviesphere.domain.model.NavigationItem
import com.praropp.moviesphere.domain.repository.NavigationRepository
import javax.inject.Inject

class GetNavigationItemsUseCase @Inject constructor(
    private val navigationRepository: NavigationRepository
) {
    operator fun invoke(): List<NavigationItem> {
        return navigationRepository.getNavigationItems()
    }
}
