package com.praropp.moviesphere.presentation.components

import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.praropp.moviesphere.domain.model.Movie
import com.praropp.moviesphere.presentation.util.LocalAnimatedVisibilityScope
import com.praropp.moviesphere.presentation.util.LocalSharedTransitionScope

private const val POSTER_BASE = "https://image.tmdb.org/t/p/w500"

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun MovieCard(
    movie: Movie,
    rank: Int? = null,
    onClick: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val imageUrl = remember(movie.id) {
        movie.posterPath?.let { "$POSTER_BASE$it" }
            ?: movie.backdropPath?.let { "https://image.tmdb.org/t/p/w780$it" }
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

    Box(
        modifier = modifier
            .then(sharedModifier)
            .width(135.dp)
            .height(200.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF1C1C1C))
            .clickable(onClick = onClick)
    ) {
        AsyncImage(
            model = ImageRequest.Builder(LocalContext.current)
                .data(imageUrl)
                .crossfade(true)
                .build(),
            contentDescription = movie.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // Bottom gradient scrim
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.50f to Color.Transparent,
                            1.00f to Color.Black.copy(alpha = 0.90f)
                        )
                    )
                )
        )

        Text(
            text = movie.title,
            color = Color.White,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            lineHeight = 16.sp,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(horizontal = 8.dp, vertical = 8.dp)
        )

        if (rank != null && rank <= 10) {
            Column(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xFFE50914))
                    .padding(horizontal = 5.dp, vertical = 3.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "TOP",
                    color = Color.White,
                    fontSize = 7.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.5.sp,
                )
                Text(
                    text = "$rank",
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                )
            }
        }
    }
}
