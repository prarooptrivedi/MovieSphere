package com.praropp.moviesphere.presentation.clips

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.praropp.moviesphere.domain.usecase.clips.GetPopularClipsUseCase
import com.praropp.moviesphere.domain.util.Result
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

private const val PER_PAGE = 15
private const val LOAD_MORE_THRESHOLD = 4

@HiltViewModel
class ClipsViewModel @Inject constructor(
    private val getPopularClipsUseCase: GetPopularClipsUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ClipsUiState())
    val uiState: StateFlow<ClipsUiState> = _uiState.asStateFlow()

    init {
        loadInitial()
    }

    private fun loadInitial() {
        viewModelScope.launch {
            _uiState.update { it.copy(isInitialLoading = true, errorMessage = null) }
            when (val result = getPopularClipsUseCase(page = 1, perPage = PER_PAGE)) {
                is Result.Success -> _uiState.update {
                    it.copy(
                        clips            = result.data,
                        currentPage      = 1,
                        isInitialLoading = false,
                    )
                }
                is Result.Error -> _uiState.update {
                    it.copy(isInitialLoading = false, errorMessage = result.message)
                }
                Result.Loading -> Unit
            }
        }
    }

    fun loadMore() {
        val state = _uiState.value
        if (state.isLoadingMore || state.isInitialLoading) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMore = true) }
            val nextPage = state.currentPage + 1
            when (val result = getPopularClipsUseCase(page = nextPage, perPage = PER_PAGE)) {
                is Result.Success -> _uiState.update {
                    it.copy(
                        clips         = it.clips + result.data,
                        currentPage   = nextPage,
                        isLoadingMore = false,
                    )
                }
                is Result.Error -> _uiState.update { it.copy(isLoadingMore = false) }
                Result.Loading  -> Unit
            }
        }
    }

    fun onVisibleIndexChanged(index: Int) {
        val state = _uiState.value
        if (index >= state.clips.size - LOAD_MORE_THRESHOLD && !state.isLoadingMore) {
            loadMore()
        }
    }

    fun toggleMute() {
        _uiState.update { it.copy(isMuted = !it.isMuted) }
    }

    fun toggleLike(clipId: Int) {
        _uiState.update { state ->
            val newLiked = if (clipId in state.likedIds)
                state.likedIds - clipId
            else
                state.likedIds + clipId
            state.copy(likedIds = newLiked)
        }
    }

    fun retry() = loadInitial()
}
