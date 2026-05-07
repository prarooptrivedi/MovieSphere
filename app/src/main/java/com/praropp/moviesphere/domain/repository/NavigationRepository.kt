package com.praropp.moviesphere.domain.repository

import com.praropp.moviesphere.domain.model.NavigationItem
import kotlinx.coroutines.flow.StateFlow

interface NavigationRepository {
    val currentRoute: StateFlow<String>
    fun updateCurrentRoute(route: String)
    fun getNavigationItems(): List<NavigationItem>
}
