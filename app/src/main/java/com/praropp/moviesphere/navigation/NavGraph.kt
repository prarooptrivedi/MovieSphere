package com.praropp.moviesphere.navigation

import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.praropp.moviesphere.domain.model.Movie
import com.praropp.moviesphere.presentation.detail.MovieDetailScreen
import com.praropp.moviesphere.presentation.downloads.DownloadsScreen
import com.praropp.moviesphere.presentation.main.MainScreen
import com.praropp.moviesphere.presentation.player.VideoPlayerScreen
import com.praropp.moviesphere.presentation.login.LoginSideEffect
import com.praropp.moviesphere.presentation.login.LoginScreen
import com.praropp.moviesphere.presentation.login.LoginViewModel
import com.praropp.moviesphere.presentation.profile.ProfileScreen
import com.praropp.moviesphere.presentation.profile.ProfileSideEffect
import com.praropp.moviesphere.presentation.profile.ProfileViewModel
import com.praropp.moviesphere.presentation.signup.SignUpSideEffect
import com.praropp.moviesphere.presentation.signup.SignUpScreen
import com.praropp.moviesphere.presentation.signup.SignUpViewModel
import com.praropp.moviesphere.presentation.util.LocalAnimatedVisibilityScope

fun NavGraphBuilder.loginRoute(
    onNavigateToSignUp: () -> Unit,
    onNavigateBack: () -> Unit,
    onNavigateToProfile: () -> Unit,
) {
    composable(route = Screen.Login.route) {
        val viewModel: LoginViewModel = hiltViewModel()
        val uiState by viewModel.uiState.collectAsStateWithLifecycle()

        LaunchedEffect(Unit) {
            viewModel.sideEffect.collect { effect ->
                when (effect) {
                    LoginSideEffect.NavigateToProfile -> onNavigateToProfile()
                    LoginSideEffect.NavigateToSignUp  -> onNavigateToSignUp()
                    LoginSideEffect.NavigateBack      -> onNavigateBack()
                    is LoginSideEffect.ShowSnackbar   -> Unit
                }
            }
        }

        LoginScreen(uiState = uiState, onEvent = viewModel::onEvent)
    }
}

fun NavGraphBuilder.signUpRoute(
    onNavigateBack: () -> Unit,
    onNavigateToProfile: () -> Unit,
) {
    composable(route = Screen.SignUp.route) {
        val viewModel: SignUpViewModel = hiltViewModel()
        val uiState by viewModel.uiState.collectAsStateWithLifecycle()

        LaunchedEffect(Unit) {
            viewModel.sideEffect.collect { effect ->
                when (effect) {
                    SignUpSideEffect.NavigateToProfile -> onNavigateToProfile()
                    SignUpSideEffect.NavigateBack      -> onNavigateBack()
                    is SignUpSideEffect.ShowSnackbar   -> Unit
                }
            }
        }

        SignUpScreen(uiState = uiState, onEvent = viewModel::onEvent)
    }
}

fun NavGraphBuilder.profileRoute(
    onNavigateToDashboard: () -> Unit,
) {
    composable(route = Screen.Profile.route) {
        val viewModel: ProfileViewModel = hiltViewModel()
        val uiState by viewModel.uiState.collectAsStateWithLifecycle()

        LaunchedEffect(Unit) {
            viewModel.sideEffect.collect { effect ->
                when (effect) {
                    ProfileSideEffect.NavigateToDashboard -> onNavigateToDashboard()
                }
            }
        }

        ProfileScreen(uiState = uiState, onEvent = viewModel::onEvent)
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
fun NavGraphBuilder.dashboardRoute(
    onMovieClick: (Movie) -> Unit,
    onDownloadsClick: () -> Unit,
) {
    composable(route = Screen.Dashboard.route) {
        CompositionLocalProvider(LocalAnimatedVisibilityScope provides this) {
            // Read the tab route here so each recomposition sees the latest
            // value. Capturing it in the outer NavHost builder doesn't work —
            // navigation-compose stores the lambda once and never re-binds the
            // closure, so the inner NavHost never sees subsequent tab clicks.
            MainScreen(
                onMovieClick = onMovieClick,
                onDownloadsClick = onDownloadsClick,
            )
        }
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
fun NavGraphBuilder.movieDetailRoute(
    onNavigateBack: () -> Unit,
    onMovieClick: (Movie) -> Unit,
    onPlayClick: () -> Unit,
) {
    composable(route = Screen.MovieDetail.route) {
        CompositionLocalProvider(LocalAnimatedVisibilityScope provides this) {
            MovieDetailScreen(
                onBack = onNavigateBack,
                onMovieClick = onMovieClick,
                onPlayClick = onPlayClick,
            )
        }
    }
}

fun NavGraphBuilder.videoPlayerRoute(
    onBack: () -> Unit,
) {
    composable(route = Screen.VideoPlayer.route) {
        VideoPlayerScreen(onBack = onBack)
    }
}

fun NavGraphBuilder.downloadsRoute(
    onBack: () -> Unit,
    onPlayDownload: () -> Unit,
) {
    composable(route = Screen.Downloads.route) {
        DownloadsScreen(onBack = onBack, onPlayDownload = onPlayDownload)
    }
}
