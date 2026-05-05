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
import com.praropp.moviesphere.presentation.signup.SignUpSideEffect
import com.praropp.moviesphere.presentation.signup.SignUpScreen
import com.praropp.moviesphere.presentation.signup.SignUpViewModel

fun NavGraphBuilder.loginRoute(
    onNavigateToSignUp: () -> Unit,
    onNavigateBack: () -> Unit,
    onNavigateToDashboard: () -> Unit,
) {
    composable(route = Screen.Login.route) {
        val viewModel: LoginViewModel = hiltViewModel()
        val uiState by viewModel.uiState.collectAsStateWithLifecycle()

        LaunchedEffect(Unit) {
            viewModel.sideEffect.collect { effect ->
                when (effect) {
                    LoginSideEffect.NavigateToSignUp    -> onNavigateToSignUp()
                    LoginSideEffect.NavigateBack        -> onNavigateBack()
                    LoginSideEffect.NavigateToDashboard -> onNavigateToDashboard()
                    is LoginSideEffect.ShowSnackbar     -> Unit
                }
            }
        }

        LoginScreen(uiState = uiState, onEvent = viewModel::onEvent)
    }
}

fun NavGraphBuilder.signUpRoute(
    onNavigateBack: () -> Unit,
    onNavigateToDashboard: () -> Unit,
) {
    composable(route = Screen.SignUp.route) {
        val viewModel: SignUpViewModel = hiltViewModel()
        val uiState by viewModel.uiState.collectAsStateWithLifecycle()

        LaunchedEffect(Unit) {
            viewModel.sideEffect.collect { effect ->
                when (effect) {
                    SignUpSideEffect.NavigateBack        -> onNavigateBack()
                    SignUpSideEffect.NavigateToDashboard -> onNavigateToDashboard()
                    is SignUpSideEffect.ShowSnackbar     -> Unit
                }
            }
        }

        SignUpScreen(uiState = uiState, onEvent = viewModel::onEvent)
    }
}

fun NavGraphBuilder.dashboardRoute() {
    composable(route = Screen.Dashboard.route) {
        DashboardScreen()
    }
}
