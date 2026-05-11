package com.praropp.moviesphere.presentation.main

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.praropp.moviesphere.domain.model.Movie
import com.praropp.moviesphere.presentation.clips.ClipsScreen
import com.praropp.moviesphere.presentation.dashboard.DashboardScreen
import com.praropp.moviesphere.presentation.navigation.BottomNavViewModel
import com.praropp.moviesphere.presentation.navigation.components.BottomNavigationBar
import com.praropp.moviesphere.presentation.search.SearchScreen

@Composable
fun MainScreen(
    onMovieClick: (Movie) -> Unit = {},
    viewModel: BottomNavViewModel = hiltViewModel(),
    navController: NavHostController = rememberNavController(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(state.currentRoute) {
        if (navController.currentBackStackEntry?.destination?.route != state.currentRoute) {
            navController.navigate(state.currentRoute) {
                popUpTo(navController.graph.startDestinationId) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    Scaffold(
        bottomBar = {
            BottomNavigationBar(
                items = state.navigationItems,
                currentRoute = state.currentRoute,
                onItemClick = viewModel::onNavigationItemClick
            )
        }
    ) { paddingValues ->
        NavHost(
            navController = navController,
            startDestination = "home",
            modifier = Modifier.padding(
                top = paddingValues.calculateTopPadding(),
                bottom = paddingValues.calculateBottomPadding()
                // start/end intentionally 0 — content must reach screen edges
            )
        ) {
            composable("home") { DashboardScreen(onMovieClick = onMovieClick) }
            composable("clips") { ClipsScreen() }
            composable("search") { SearchScreen() }
            composable("my_netflix") { PlaceholderScreen("My Netflix") }
        }
    }
}

@Composable
private fun PlaceholderScreen(title: String) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = title,
            color = Color.White,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold
        )
    }
}
