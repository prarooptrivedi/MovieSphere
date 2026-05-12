package com.praropp.moviesphere.presentation.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.praropp.moviesphere.domain.model.Movie
import com.praropp.moviesphere.domain.model.MovieCategory
import com.praropp.moviesphere.presentation.components.CategoryChips
import com.praropp.moviesphere.presentation.components.HomeHeader
import com.praropp.moviesphere.presentation.components.MovieBanner
import com.praropp.moviesphere.presentation.components.MovieBannerError
import com.praropp.moviesphere.presentation.components.MovieBannerLoading
import com.praropp.moviesphere.presentation.components.MovieSection

@Composable
fun DashboardScreen(
    onMovieClick: (Movie) -> Unit = {},
    viewModel: DashboardViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var selectedCategory by remember { mutableStateOf(MovieCategory.Popular) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
    ) {
        HomeHeader(
            title = "Home",
            notificationCount = 1
        )

        CategoryChips(
            categories = MovieCategory.getAllCategories(),
            selectedCategory = selectedCategory,
            onCategorySelected = { selectedCategory = it }
        )

        // ── Hero banner ───────────────────────────────────────────────────
        val bannerModifier = Modifier.padding(horizontal = 16.dp)
        when {
            uiState.isLoading            -> MovieBannerLoading(modifier = bannerModifier)
            uiState.bannerMovie != null  -> MovieBanner(
                movie = uiState.bannerMovie!!,
                onMoreInfoClick = { onMovieClick(uiState.bannerMovie!!) },
                modifier = bannerModifier,
            )
            uiState.errorMessage != null -> MovieBannerError(message = uiState.errorMessage!!, modifier = bannerModifier)
        }

        Spacer(modifier = Modifier.height(28.dp))

        // ── Only On MovieSphere ───────────────────────────────────────────
        if (uiState.upcomingMovies.isNotEmpty() || uiState.isLoadingMoreUpcoming) {
            MovieSection(
                title = "Only On MovieSphere",
                movies = uiState.upcomingMovies,
                isLoadingMore = uiState.isLoadingMoreUpcoming,
                hasMorePages = uiState.upcomingPage < uiState.upcomingTotalPages,
                onLoadMore = viewModel::loadMoreUpcoming,
                onMovieClick = onMovieClick,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            Spacer(modifier = Modifier.height(28.dp))
        }

        // ── Popular ───────────────────────────────────────────────────────
        if (uiState.popularMovies.isNotEmpty() || uiState.isLoadingMorePopular) {
            MovieSection(
                title = "Popular",
                movies = uiState.popularMovies,
                isLoadingMore = uiState.isLoadingMorePopular,
                hasMorePages = uiState.popularPage < uiState.popularTotalPages,
                onLoadMore = viewModel::loadMorePopular,
                onMovieClick = onMovieClick,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            Spacer(modifier = Modifier.height(28.dp))
        }

        // ── Upcoming ──────────────────────────────────────────────────────
        if (uiState.upcomingMovies.isNotEmpty() || uiState.isLoadingMoreUpcoming) {
            MovieSection(
                title = "Upcoming",
                movies = uiState.upcomingMovies,
                isLoadingMore = uiState.isLoadingMoreUpcoming,
                hasMorePages = uiState.upcomingPage < uiState.upcomingTotalPages,
                onLoadMore = viewModel::loadMoreUpcoming,
                onMovieClick = onMovieClick,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            Spacer(modifier = Modifier.height(28.dp))
        }

        // ── Top Rated ─────────────────────────────────────────────────────
        if (uiState.topRatedMovies.isNotEmpty() || uiState.isLoadingMoreTopRated) {
            MovieSection(
                title = "Top Rated",
                movies = uiState.topRatedMovies,
                isLoadingMore = uiState.isLoadingMoreTopRated,
                hasMorePages = uiState.topRatedPage < uiState.topRatedTotalPages,
                onLoadMore = viewModel::loadMoreTopRated,
                onMovieClick = onMovieClick,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }

        // Bottom padding so list content never sits under the bottom nav (nav height ~80dp + system nav insets)
        Spacer(modifier = Modifier
            .height(80.dp)
            .navigationBarsPadding()
        )
    }
}
