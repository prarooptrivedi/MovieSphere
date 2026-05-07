package com.praropp.moviesphere.data.repository

import com.praropp.moviesphere.domain.model.NavigationItem
import com.praropp.moviesphere.domain.repository.NavigationRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class NavigationRepositoryImpl : NavigationRepository {

    private val _currentRoute = MutableStateFlow("home")
    override val currentRoute: StateFlow<String> = _currentRoute.asStateFlow()

    override fun updateCurrentRoute(route: String) {
        _currentRoute.value = route
    }

    override fun getNavigationItems(): List<NavigationItem> {
        return NavigationItem.getAllItems()
    }
}
