package com.praropp.moviesphere.presentation.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.praropp.moviesphere.domain.usecase.navigation.GetCurrentRouteUseCase
import com.praropp.moviesphere.domain.usecase.navigation.GetNavigationItemsUseCase
import com.praropp.moviesphere.domain.usecase.navigation.UpdateCurrentRouteUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class BottomNavViewModel @Inject constructor(
    private val getNavigationItemsUseCase: GetNavigationItemsUseCase,
    private val updateCurrentRouteUseCase: UpdateCurrentRouteUseCase,
    getCurrentRouteUseCase: GetCurrentRouteUseCase
) : ViewModel() {

    private val _state = MutableStateFlow(BottomNavState())
    val state: StateFlow<BottomNavState> = _state.asStateFlow()

    init {
        loadNavigationItems()
        observeCurrentRoute(getCurrentRouteUseCase())
    }

    private fun loadNavigationItems() {
        _state.update { it.copy(navigationItems = getNavigationItemsUseCase()) }
    }

    private fun observeCurrentRoute(routeFlow: StateFlow<String>) {
        viewModelScope.launch {
            routeFlow.collect { route ->
                _state.update { it.copy(currentRoute = route) }
            }
        }
    }

    fun onNavigationItemClick(route: String) {
        updateCurrentRouteUseCase(route)
    }
}
