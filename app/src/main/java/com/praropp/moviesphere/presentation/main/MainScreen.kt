package com.praropp.moviesphere.presentation.main

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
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

    // ── Hide-on-scroll bottom nav ─────────────────────────────────────────
    var bottomBarVisible by remember { mutableStateOf(true) }
    val nestedScrollConnection = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                val delta = available.y
                if (delta < -1f) bottomBarVisible = false      // scrolling down
                else if (delta > 1f) bottomBarVisible = true   // scrolling up
                return Offset.Zero
            }
        }
    }

    LaunchedEffect(state.currentRoute) {
        // Always restore the nav bar visibility when leaving clips
        if (state.currentRoute != "clips") bottomBarVisible = true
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

    // Nav bar is also always hidden on clips (full-screen reels)
    val showBottomBar = bottomBarVisible && state.currentRoute != "clips"

    Box(modifier = Modifier
        .fillMaxSize()
        .background(Color.Black)
    ) {
        // ── Screen content — each screen manages its own top insets ──────
        Box(
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(nestedScrollConnection)
        ) {
            NavHost(
                navController = navController,
                startDestination = "home",
            ) {
                composable("home") { DashboardScreen(onMovieClick = onMovieClick) }
                composable("clips") { ClipsScreen() }
                composable("search") { SearchScreen() }
                composable("my_netflix") { PlaceholderScreen("My Netflix") }
            }
        }

        // ── Bottom nav — opaque overlay; hidden on clips and on scroll-down ──
        AnimatedVisibility(
            visible = showBottomBar,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = slideInVertically(initialOffsetY = { it }),
            exit = slideOutVertically(targetOffsetY = { it }),
        ) {
            Box(modifier = Modifier.background(Color.Black)) {
                BottomNavigationBar(
                    items = state.navigationItems,
                    currentRoute = state.currentRoute,
                    onItemClick = viewModel::onNavigationItemClick,
                )
            }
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
