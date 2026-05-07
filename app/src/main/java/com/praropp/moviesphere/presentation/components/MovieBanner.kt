package com.praropp.moviesphere.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.praropp.moviesphere.domain.model.Movie

private const val TMDB_IMAGE_BASE = "https://image.tmdb.org/t/p/"

private val tmdbGenreMap = mapOf(
    28 to "Action", 12 to "Adventure", 16 to "Animation", 35 to "Comedy",
    80 to "Crime", 99 to "Documentary", 18 to "Drama", 10751 to "Family",
    14 to "Fantasy", 36 to "History", 27 to "Horror", 10402 to "Music",
    9648 to "Mystery", 10749 to "Romance", 878 to "Sci-Fi",
    53 to "Thriller", 10752 to "War", 37 to "Western"
)

@Composable
fun MovieBanner(
    movie: Movie,
    onPlayClick: () -> Unit = {},
    onMoreInfoClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    // Responsive height: 68 % of screen height
    val bannerHeight = (LocalConfiguration.current.screenHeightDp * 0.68f).dp

    // Prefer backdrop (landscape) → poster (portrait) as fallback
    val imageUrl = remember(movie.id) {
        movie.backdropPath?.let { "${TMDB_IMAGE_BASE}w1280$it" }
            ?: movie.posterPath?.let { "${TMDB_IMAGE_BASE}w780$it" }
    }

    val genreText = remember(movie.genreIds) {
        movie.genreIds.take(3).mapNotNull { tmdbGenreMap[it] }.joinToString("  ·  ")
    }

    // If no genres available fall back to rating + year
    val infoLine = genreText.ifEmpty {
        "★ ${"%.1f".format(movie.voteAverage)}  ·  ${movie.releaseDate.take(4)}"
    }

    // ── Outer box: clipped to rounded corners, all children stay inside ───
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(bannerHeight)
            .clip(RoundedCornerShape(12.dp))   // rounds all four corners
            .background(Color(0xFF111111))      // placeholder while image loads
    ) {

        // ── 1. Backdrop image — fills the box completely ───────────────────
        AsyncImage(
            model = ImageRequest.Builder(LocalContext.current)
                .data(imageUrl)
                .crossfade(true)
                .build(),
            contentDescription = movie.title,
            contentScale = ContentScale.Crop,    // crop to fill, no black bars
            modifier = Modifier.fillMaxSize()    // fills from top-start to bottom-end
        )

        // ── 2. Gradient scrim — single overlay for the whole box ──────────
        //   • 0 %   – very subtle black (top edge readable)
        //   • 20 %  – transparent  (image shows clearly)
        //   • 55 %  – transparent  (image still showing)
        //   • 78 %  – starting to darken
        //   • 100 % – solid black  (bottom edge merges into screen bg)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.00f to Color.Black.copy(alpha = 0.20f),
                            0.20f to Color.Transparent,
                            0.55f to Color.Transparent,
                            0.78f to Color.Black.copy(alpha = 0.60f),
                            0.90f to Color.Black.copy(alpha = 0.90f),
                            1.00f to Color.Black
                        )
                    )
                )
        )

        // ── 3. Content — fills the full Box, items packed to the bottom ────
        // fillMaxSize() constrains the column to exactly the Box height,
        // so no child can ever render outside the banner image.
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.Bottom,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Netflix "N" stamp
            Text(
                text = "N",
                color = Color(0xFFE50914),
                fontSize = 17.sp,
                fontWeight = FontWeight.ExtraBold,
                fontStyle = FontStyle.Italic
            )

            Spacer(modifier = Modifier.height(4.dp))

            // Genre / rating info
            Text(
                text = infoLine,
                color = Color.White.copy(alpha = 0.85f),
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
                letterSpacing = 0.6.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Movie title — largest element
            Text(
                text = movie.title,
                color = Color.White,
                fontSize = 32.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                lineHeight = 38.sp,
                letterSpacing = (-0.5).sp
            )

            // Overview — max 2 lines
            if (movie.overview.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = movie.overview,
                    color = Color.White.copy(alpha = 0.70f),
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 17.sp
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            // ── Buttons ────────────────────────────────────────────────────
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Play — white solid, black text
                Button(
                    onClick = onPlayClick,
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = Color.Black
                    ),
                    shape = RoundedCornerShape(4.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Play",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                }

                // More Info — dark gray, white text
                Button(
                    onClick = onMoreInfoClick,
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF2B2B2B),
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(4.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "More Info",
                        fontWeight = FontWeight.Medium,
                        fontSize = 15.sp
                    )
                }
            }
        }
    }
}

// ── Loading placeholder ────────────────────────────────────────────────────
@Composable
fun MovieBannerLoading(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height((LocalConfiguration.current.screenHeightDp * 0.68f).dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF111111)),
        contentAlignment = Alignment.Center
    ) {
        CircularProgressIndicator(
            color = Color(0xFFE50914),
            strokeWidth = 3.dp
        )
    }
}

// ── Error placeholder ──────────────────────────────────────────────────────
@Composable
fun MovieBannerError(
    message: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height((LocalConfiguration.current.screenHeightDp * 0.68f).dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF111111)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = message,
            color = Color(0xFF8C8C8C),
            fontSize = 14.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 32.dp)
        )
    }
}
