package com.praropp.moviesphere.navigation

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.praropp.moviesphere.presentation.dashboard.DashboardScreen
import com.praropp.moviesphere.presentation.login.LoginSideEffect
import com.praropp.moviesphere.presentation.login.LoginScreen
import com.praropp.moviesphere.presentation.login.LoginViewModel
import com.praropp.moviesphere.presentation.profile.ProfileScreen
import com.praropp.moviesphere.presentation.profile.ProfileSideEffect
import com.praropp.moviesphere.presentation.profile.ProfileViewModel
import com.praropp.moviesphere.presentation.signup.SignUpSideEffect
import com.praropp.moviesphere.presentation.signup.SignUpScreen
import com.praropp.moviesphere.presentation.signup.SignUpViewModel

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

fun NavGraphBuilder.dashboardRoute() {
    composable(route = Screen.Dashboard.route) {
        DashboardScreen()
    }
}
