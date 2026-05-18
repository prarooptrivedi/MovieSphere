package com.praropp.moviesphere.presentation.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.praropp.moviesphere.domain.model.Movie
import com.praropp.moviesphere.presentation.detail.composables.DetailActionButtons
import com.praropp.moviesphere.presentation.detail.composables.DetailAudioSubtitleSection
import com.praropp.moviesphere.presentation.detail.composables.DetailBackdrop
import com.praropp.moviesphere.presentation.detail.composables.DetailCastSection
import com.praropp.moviesphere.presentation.detail.composables.DetailHeaderInfo
import com.praropp.moviesphere.presentation.detail.composables.DetailSimilarMovies

@Composable
fun MovieDetailScreen(
    onBack: () -> Unit,
    onMovieClick: (Movie) -> Unit,
    onPlayClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: MovieDetailViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val movie = uiState.movie ?: return

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .navigationBarsPadding()
    ) {
        // ── Backdrop image with gradient + back button ──────────────────────
        item {
            DetailBackdrop(
                movie = movie,
                onBack = onBack,
                trailerKey = uiState.trailerKey,
            )
        }

        // ── Title, rating, genres ───────────────────────────────────────────
        item {
            DetailHeaderInfo(
                movie = movie,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
            )
        }

        // ── Play, Download, Watchlist, Share ────────────────────────────────
        item {
            DetailActionButtons(
                isInWatchlist = uiState.isInWatchlist,
                onPlayClick = onPlayClick,
                onDownloadClick = {},
                onWatchlistClick = viewModel::toggleWatchlist,
                modifier = Modifier.padding(horizontal = 20.dp),
            )
        }

        // ── Overview ────────────────────────────────────────────────────────
        if (movie.overview.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(20.dp))
                Text(
                    text = movie.overview,
                    color = Color(0xFFB3B3B3),
                    fontSize = 13.sp,
                    lineHeight = 20.sp,
                    maxLines = 6,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
            }
        }

        // ── Cast ────────────────────────────────────────────────────────────
        if (uiState.cast.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(28.dp))
                DetailCastSection(
                    cast = uiState.cast,
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
            }
        }

        // ── Audio & Subtitles ───────────────────────────────────────────────
        uiState.audioSubtitleInfo?.let { info ->
            val hasAudio     = info.audioLanguages.isNotEmpty()
            val hasSubtitles = info.subtitleLanguages.isNotEmpty()
            if (hasAudio || hasSubtitles) {
                item {
                    Spacer(modifier = Modifier.height(28.dp))
                    DetailAudioSubtitleSection(
                        audioLanguages    = info.audioLanguages,
                        subtitleLanguages = info.subtitleLanguages,
                        modifier          = Modifier.padding(horizontal = 20.dp),
                    )
                }
            }
        }

        // ── Similar movies ──────────────────────────────────────────────────
        if (uiState.similarMovies.isNotEmpty() || uiState.isLoadingSimilar) {
            item {
                Spacer(modifier = Modifier.height(28.dp))
                DetailSimilarMovies(
                    movies = uiState.similarMovies,
                    isLoading = uiState.isLoadingSimilar,
                    onMovieClick = onMovieClick,
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
            }
        }

        item { Spacer(modifier = Modifier.height(40.dp)) }
    }
}
