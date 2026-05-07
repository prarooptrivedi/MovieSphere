package com.praropp.moviesphere.domain.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.ui.graphics.vector.ImageVector

sealed class NavigationItem(
    val route: String,
    val title: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector
) {
    data object Home : NavigationItem(
        route = "home",
        title = "Home",
        icon = Icons.Outlined.Home,
        selectedIcon = Icons.Filled.Home
    )

    data object Clips : NavigationItem(
        route = "clips",
        title = "Clips",
        icon = Icons.Outlined.VideoLibrary,
        selectedIcon = Icons.Filled.VideoLibrary
    )

    data object Search : NavigationItem(
        route = "search",
        title = "Search",
        icon = Icons.Outlined.Search,
        selectedIcon = Icons.Filled.Search
    )

    data object MyNetflix : NavigationItem(
        route = "my_netflix",
        title = "My Netflix",
        icon = Icons.Outlined.AccountCircle,
        selectedIcon = Icons.Filled.AccountCircle
    )

    companion object {
        fun getAllItems(): List<NavigationItem> = listOf(
            Home, Clips, Search, MyNetflix
        )
    }
}
