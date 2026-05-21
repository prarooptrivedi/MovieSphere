package com.praropp.moviesphere.presentation.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.praropp.moviesphere.domain.model.Movie
import com.praropp.moviesphere.domain.repository.DownloadRepository
import com.praropp.moviesphere.domain.repository.MovieRepository
import com.praropp.moviesphere.domain.usecase.download.CancelDownloadUseCase
import com.praropp.moviesphere.domain.usecase.download.DeleteDownloadUseCase
import com.praropp.moviesphere.domain.usecase.download.DownloadVideoUseCase
import com.praropp.moviesphere.domain.util.Result
import com.praropp.moviesphere.presentation.player.PlayerSampleSources
import com.praropp.moviesphere.presentation.util.CurrentMovieStore
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MovieDetailViewModel @Inject constructor(
    private val movieRepository: MovieRepository,
    private val currentMovieStore: CurrentMovieStore,
    private val downloadVideoUseCase: DownloadVideoUseCase,
    private val downloadRepository: DownloadRepository,
    private val deleteDownloadUseCase: DeleteDownloadUseCase,
    private val cancelDownloadUseCase: CancelDownloadUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(MovieDetailUiState())
    val uiState: StateFlow<MovieDetailUiState> = _uiState.asStateFlow()

    init {
        val movie = currentMovieStore.selectedMovie
        if (movie != null) {
            _uiState.update { it.copy(movie = movie) }
            loadSimilarMovies(movie.id)
            loadCast(movie.id)
            loadAudioAndSubtitles(movie.id)
            loadTrailer(movie.id)
            observeDownloadProgress(movie.id)
        }
    }

    fun toggleWatchlist() {
        _uiState.update { it.copy(isInWatchlist = !it.isInWatchlist) }
    }

    fun onDownloadClick() {
        val movie = _uiState.value.movie ?: return
        val url = resolveDownloadUrl(movie)
        viewModelScope.launch {
            when (val result = downloadVideoUseCase(movie, url)) {
                is Result.Success -> _uiState.update {
                    it.copy(downloadMessage = "Download started — expires in 30 days")
                }
                is Result.Error -> _uiState.update { it.copy(downloadMessage = result.message) }
                Result.Loading -> Unit
            }
        }
    }

    fun onDeleteDownload() {
        val id = _uiState.value.movie?.id ?: return
        viewModelScope.launch { deleteDownloadUseCase(id) }
    }

    fun onCancelDownload() {
        val id = _uiState.value.movie?.id ?: return
        viewModelScope.launch { cancelDownloadUseCase(id) }
    }

    fun consumeDownloadMessage() {
        _uiState.update { it.copy(downloadMessage = null) }
    }

    private fun observeDownloadProgress(movieId: Int) {
        var lastReportedError: String? = null
        viewModelScope.launch {
            downloadRepository.observeProgress(movieId).collect { progress ->
                _uiState.update {
                    it.copy(
                        downloadStatus = progress.status,
                        downloadPercent = progress.percent,
                        downloadBytesDownloaded = progress.bytesDownloaded,
                        downloadBytesTotal = progress.bytesTotal,
                    )
                }
                // Toast the failure cause once per distinct error so the user
                // doesn't have to dig through logcat to learn the download
                // hit (e.g.) HTTP 403 or a timeout.
                val err = progress.errorMessage
                if (err != null && err != lastReportedError) {
                    lastReportedError = err
                    _uiState.update { it.copy(downloadMessage = "Download failed: $err") }
                }
            }
        }
    }

    // The Download button grabs the same content the player streams. The
    // VideoPlayerViewModel uses an HLS master playlist for adaptive playback;
    // HLS is segmented and can't be saved as a single file, so the download
    // pipeline targets the parallel progressive MP4 declared next to it.
    private fun resolveDownloadUrl(movie: Movie): String = PlayerSampleSources.DOWNLOAD_URL

    private fun loadTrailer(movieId: Int) {
        viewModelScope.launch {
            when (val result = movieRepository.getMovieTrailerKey(movieId)) {
                is Result.Success -> _uiState.update { it.copy(trailerKey = result.data) }
                is Result.Error   -> Unit
                Result.Loading    -> Unit
            }
        }
    }

    private fun loadAudioAndSubtitles(movieId: Int) {
        viewModelScope.launch {
            when (val result = movieRepository.getAudioAndSubtitles(movieId)) {
                is Result.Success -> _uiState.update { it.copy(audioSubtitleInfo = result.data) }
                is Result.Error   -> Unit
                Result.Loading    -> Unit
            }
        }
    }

    private fun loadCast(movieId: Int) {
        viewModelScope.launch {
            when (val result = movieRepository.getMovieCredits(movieId)) {
                is Result.Success -> _uiState.update { it.copy(cast = result.data) }
                is Result.Error   -> Unit
                Result.Loading    -> Unit
            }
        }
    }

    private fun loadSimilarMovies(movieId: Int) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingSimilar = true) }
            when (val result = movieRepository.getSimilarMovies(movieId)) {
                is Result.Success -> _uiState.update {
                    it.copy(similarMovies = result.data, isLoadingSimilar = false)
                }
                is Result.Error -> _uiState.update { it.copy(isLoadingSimilar = false) }
                Result.Loading -> Unit
            }
        }
    }
}
