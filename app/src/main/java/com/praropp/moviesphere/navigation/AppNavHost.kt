package com.praropp.moviesphere.navigation

import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.rememberNavController
import com.praropp.moviesphere.presentation.util.CurrentMovieStore
import com.praropp.moviesphere.presentation.util.LocalSharedTransitionScope

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun AppNavHost(
    isLoggedIn: Boolean,
    currentMovieStore: CurrentMovieStore,
    modifier: Modifier = Modifier,
) {
    val navController = rememberNavController()
    val startDestination = if (isLoggedIn) Screen.Profile.route else Screen.Login.route

    val navigateToDetail: (com.praropp.moviesphere.domain.model.Movie) -> Unit = { movie ->
        currentMovieStore.selectedMovie = movie
        navController.navigate(Screen.MovieDetail.route)
    }

    SharedTransitionLayout {
        CompositionLocalProvider(LocalSharedTransitionScope provides this) {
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
                dashboardRoute(onMovieClick = navigateToDetail)
                movieDetailRoute(
                    onNavigateBack = { navController.popBackStack() },
                    onMovieClick   = navigateToDetail,
                )
            }
        }
    }
}
