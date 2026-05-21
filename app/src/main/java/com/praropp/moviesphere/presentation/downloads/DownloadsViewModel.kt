package com.praropp.moviesphere.presentation.downloads

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.praropp.moviesphere.domain.model.DownloadedVideo
import com.praropp.moviesphere.domain.usecase.download.DeleteDownloadUseCase
import com.praropp.moviesphere.domain.usecase.download.GetDownloadsUseCase
import com.praropp.moviesphere.presentation.util.CurrentMovieStore
import com.praropp.moviesphere.domain.model.Movie
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class DownloadsViewModel @Inject constructor(
    private val getDownloadsUseCase: GetDownloadsUseCase,
    private val deleteDownloadUseCase: DeleteDownloadUseCase,
    private val currentMovieStore: CurrentMovieStore,
) : ViewModel() {

    private val _uiState = MutableStateFlow(DownloadsUiState())
    val uiState: StateFlow<DownloadsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            getDownloadsUseCase().collect { items ->
                _uiState.update { it.copy(downloads = items, isLoading = false) }
            }
        }
    }

    /**
     * Stages the chosen download for playback. The downloaded entry only holds
     * id/title/poster — the player needs a Movie, so we synthesise a minimal one
     * from the download metadata and flip the "play from download" flag.
     */
    fun selectForPlayback(download: DownloadedVideo) {
        currentMovieStore.selectedMovie = Movie(
            id = download.movieId,
            title = download.title,
            backdropPath = null,
            posterPath = download.posterPath,
            overview = "",
            releaseDate = "",
            voteAverage = 0.0,
            genreIds = emptyList(),
        )
        currentMovieStore.playFromDownloadMovieId = download.movieId
    }

    fun delete(download: DownloadedVideo) {
        viewModelScope.launch { deleteDownloadUseCase(download.movieId) }
    }
}
