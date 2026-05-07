package com.praropp.moviesphere.presentation.navigation

import com.praropp.moviesphere.domain.model.NavigationItem

data class BottomNavState(
    val currentRoute: String = "home",
    val navigationItems: List<NavigationItem> = emptyList()
)
