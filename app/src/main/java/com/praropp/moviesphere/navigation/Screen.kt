package com.praropp.moviesphere.navigation

sealed class Screen(val route: String) {
    data object Login       : Screen("login")
    data object SignUp      : Screen("signup")
    data object Profile     : Screen("profile")
    data object Dashboard   : Screen("dashboard")
    data object MovieDetail : Screen("movie_detail")
    data object VideoPlayer : Screen("video_player")
    data object Downloads   : Screen("downloads")
}
