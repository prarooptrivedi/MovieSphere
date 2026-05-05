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
    val startDestination = if (isLoggedIn) Screen.Dashboard.route else Screen.Login.route

    NavHost(
        navController    = navController,
        startDestination = startDestination,
        modifier         = modifier,
    ) {
        loginRoute(
            onNavigateToSignUp    = { navController.navigate(Screen.SignUp.route) },
            onNavigateBack        = { navController.popBackStack() },
            onNavigateToDashboard = {
                navController.navigate(Screen.Dashboard.route) {
                    popUpTo(navController.graph.id) { inclusive = true }
                }
            },
        )
        signUpRoute(
            onNavigateBack        = { navController.popBackStack() },
            onNavigateToDashboard = {
                navController.navigate(Screen.Dashboard.route) {
                    popUpTo(navController.graph.id) { inclusive = true }
                }
            },
        )
        dashboardRoute()
    }
}
