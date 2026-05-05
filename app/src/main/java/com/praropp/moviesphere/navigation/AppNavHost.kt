package com.praropp.moviesphere.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.rememberNavController

@Composable
fun AppNavHost(
    isLoggedIn: Boolean,
    modifier: Modifier = Modifier,
) {
    val navController = rememberNavController()
    // Logged-in users skip auth and land directly on Profile
    val startDestination = if (isLoggedIn) Screen.Profile.route else Screen.Login.route

    NavHost(
        navController    = navController,
        startDestination = startDestination,
        modifier         = modifier,
    ) {
        loginRoute(
            onNavigateToSignUp  = { navController.navigate(Screen.SignUp.route) },
            onNavigateBack      = { navController.popBackStack() },
            onNavigateToProfile = {
                navController.navigate(Screen.Profile.route) {
                    popUpTo(navController.graph.id) { inclusive = true }
                }
            },
        )
        signUpRoute(
            onNavigateBack      = { navController.popBackStack() },
            onNavigateToProfile = {
                navController.navigate(Screen.Profile.route) {
                    popUpTo(navController.graph.id) { inclusive = true }
                }
            },
        )
        profileRoute(
            onNavigateToDashboard = {
                navController.navigate(Screen.Dashboard.route) {
                    popUpTo(Screen.Profile.route) { inclusive = true }
                }
            },
        )
        dashboardRoute()
    }
}
