package com.praropp.moviesphere.navigation

import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.praropp.moviesphere.presentation.navigation.BottomNavViewModel
import com.praropp.moviesphere.presentation.navigation.components.BottomNavigationBar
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

    val navigateToPlayer: () -> Unit = {
        navController.navigate(Screen.VideoPlayer.route)
    }

    val navigateToDownloads: () -> Unit = {
        navController.navigate(Screen.Downloads.route)
    }

    val bottomNavViewModel: BottomNavViewModel = hiltViewModel()
    val bottomNavState by bottomNavViewModel.state.collectAsStateWithLifecycle()

    val currentBackStackEntry by navController.currentBackStackEntryAsState()
    val showBottomBar = currentBackStackEntry?.destination?.route == Screen.Dashboard.route

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        Box(modifier = Modifier.weight(1f)) {
            SharedTransitionLayout {
                CompositionLocalProvider(LocalSharedTransitionScope provides this) {
                    NavHost(
                        navController    = navController,
                        startDestination = startDestination,
                        modifier         = Modifier.fillMaxSize(),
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
                        dashboardRoute(
                            onMovieClick = navigateToDetail,
                            onDownloadsClick = navigateToDownloads,
                        )
                        movieDetailRoute(
                            onNavigateBack = { navController.popBackStack() },
                            onMovieClick   = navigateToDetail,
                            onPlayClick    = navigateToPlayer,
                        )
                        videoPlayerRoute(
                            onBack = { navController.popBackStack() },
                        )
                        downloadsRoute(
                            onBack = { navController.popBackStack() },
                            onPlayDownload = navigateToPlayer,
                        )
                    }
                }
            }
        }

        if (showBottomBar) {
            BottomNavigationBar(
                items = bottomNavState.navigationItems,
                currentRoute = bottomNavState.currentRoute,
                onItemClick = bottomNavViewModel::onNavigationItemClick,
            )
        }
    }
}
