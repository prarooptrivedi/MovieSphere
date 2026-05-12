package com.praropp.moviesphere.presentation.detail.composables

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.praropp.moviesphere.domain.model.Movie
import com.praropp.moviesphere.presentation.util.LocalAnimatedVisibilityScope
import com.praropp.moviesphere.presentation.util.LocalSharedTransitionScope
import timber.log.Timber

private const val TMDB_BACKDROP_BASE = "https://image.tmdb.org/t/p/w1280"
private const val TMDB_POSTER_BASE = "https://image.tmdb.org/t/p/w780"

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun DetailBackdrop(
    movie: Movie,
    onBack: () -> Unit,
    trailerKey: String?,
    modifier: Modifier = Modifier,
) {
    val backdropHeight = (LocalConfiguration.current.screenHeightDp * 0.55f).dp

    val imageUrl = remember(movie.id) {
        movie.backdropPath?.let { "$TMDB_BACKDROP_BASE$it" }
            ?: movie.posterPath?.let { "$TMDB_POSTER_BASE$it" }
    }

    val sts = LocalSharedTransitionScope.current
    val avs = LocalAnimatedVisibilityScope.current

    val sharedModifier = if (sts != null && avs != null) {
        with(sts) {
            Modifier.sharedBounds(
                sharedContentState = rememberSharedContentState("movie_${movie.id}"),
                animatedVisibilityScope = avs,
            )
        }
    } else Modifier

    val context = LocalContext.current

    Box(
        modifier = modifier
            .then(sharedModifier)
            .fillMaxWidth()
            .height(backdropHeight)
            .background(Color(0xFF111111))
    ) {
        // ── Backdrop image ──────────────────────────────────────────────────
        AsyncImage(
            model = ImageRequest.Builder(context)
                .data(imageUrl)
                .crossfade(true)
                .build(),
            contentDescription = movie.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // Gradient: transparent top → solid black bottom
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.00f to Color.Black.copy(alpha = 0.30f),
                            0.40f to Color.Transparent,
                            0.75f to Color.Black.copy(alpha = 0.70f),
                            1.00f to Color.Black
                        )
                    )
                )
        )

        // Play button — opens YouTube in browser/app
        if (trailerKey != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable {
                        val url = "https://www.youtube.com/watch?v=$trailerKey"
                        Timber.d("DetailBackdrop: opening trailer → $url")
                        context.startActivity(
                            Intent(Intent.ACTION_VIEW, Uri.parse(url))
                        )
                    },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .background(Color.Black.copy(alpha = 0.55f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = "Play trailer",
                        tint = Color.White,
                        modifier = Modifier.size(40.dp)
                    )
                }
            }
        }

        // Back button
        IconButton(
            onClick = onBack,
            modifier = Modifier
                .align(Alignment.TopStart)
                .statusBarsPadding()
                .padding(8.dp)
                .size(40.dp)
                .background(Color.Black.copy(alpha = 0.50f), CircleShape)
        ) {
            Icon(
                imageVector = Icons.Filled.ArrowBack,
                contentDescription = "Back",
                tint = Color.White,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}
