package com.praropp.moviesphere.presentation.detail

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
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
    val context = LocalContext.current

    LaunchedEffect(uiState.downloadMessage) {
        uiState.downloadMessage?.let { msg ->
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            viewModel.consumeDownloadMessage()
        }
    }

    // Android 13+ requires POST_NOTIFICATIONS for the foreground progress
    // notification. We start the download either way — if the user denies,
    // the system silently suppresses the notification but the work runs.
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ -> viewModel.onDownloadClick() }

    val launchDownload: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            viewModel.onDownloadClick()
        }
    }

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
                downloadStatus = uiState.downloadStatus,
                downloadPercent = uiState.downloadPercent,
                downloadBytesDownloaded = uiState.downloadBytesDownloaded,
                downloadBytesTotal = uiState.downloadBytesTotal,
                onPlayClick = onPlayClick,
                onDownloadClick = launchDownload,
                onCancelDownload = viewModel::onCancelDownload,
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
