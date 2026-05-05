package com.praropp.moviesphere.presentation.profile

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.SentimentSatisfiedAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.praropp.moviesphere.BuildConfig
import com.praropp.moviesphere.domain.model.Movie

// ── Hardcoded profile data ────────────────────────────────────────────────────
private data class UserProfile(
    val id: Int,
    val name: String,
    val color: Color,
)

private val MOCK_PROFILES = listOf(
    UserProfile(2, "Vishal", Color(0xFFE50914)),
    UserProfile(3, "Lalit",  Color(0xFF0A6B7A)),
)

@Composable
fun ProfileScreen(
    uiState: ProfileUiState,
    onEvent: (ProfileUiEvent) -> Unit,
) {
    val currentMovie = uiState.currentMovie

    Box(modifier = Modifier.fillMaxSize()) {

        // ── 1. Cycling movie backdrop ────────────────────────────────────
        AnimatedContent(
            targetState = currentMovie,
            transitionSpec = { fadeIn(tween(1200)) togetherWith fadeOut(tween(1200)) },
            label = "backdrop",
        ) { movie ->
            MovieBackdrop(movie)
        }

        // ── 2. Gradient overlay — transparent top → dark bottom ──────────
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f  to Color(0x33000000),
                            0.45f to Color(0x88000000),
                            0.70f to Color(0xCC000000),
                            1.0f  to Color(0xF2000000),
                        )
                    )
                )
        )

        // ── 3. Main content ──────────────────────────────────────────────
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            // Push movie info down to ~60% of screen
            Spacer(modifier = Modifier.weight(0.55f))

            // Movie title block
            if (currentMovie != null) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = currentMovie.title.uppercase(),
                        color = Color.White,
                        fontWeight = FontWeight.Black,
                        fontSize = 26.sp,
                        letterSpacing = 1.sp,
                        textAlign = TextAlign.Center,
                        lineHeight = 32.sp,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (currentMovie.releaseDate.isNotBlank())
                            "Coming on ${currentMovie.releaseDate.take(7)}" else "Now Trending",
                        color = Color(0xFFCCCCCC),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }

            Spacer(modifier = Modifier.weight(0.1f))

            // ── Profile picker ───────────────────────────────────────────
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = "Choose your profile",
                    color = Color(0xFFAAAAAA),
                    fontSize = 16.sp,
                    letterSpacing = 0.3.sp,
                )

                Spacer(modifier = Modifier.height(20.dp))

                // Row 1: user + mock profiles
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    // Current user profile
                    ProfileAvatar(
                        name  = uiState.currentUserEmail.substringBefore("@").ifBlank { "User" },
                        color = Color(0xFF1565C0),
                        modifier = Modifier.weight(1f),
                        onClick = { onEvent(ProfileUiEvent.ProfileSelected(1)) },
                    )
                    MOCK_PROFILES.forEach { profile ->
                        ProfileAvatar(
                            name    = profile.name,
                            color   = profile.color,
                            modifier = Modifier.weight(1f),
                            onClick  = { onEvent(ProfileUiEvent.ProfileSelected(profile.id)) },
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Row 2: Kids, Add, Edit
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    KidsAvatar(modifier = Modifier.weight(1f))
                    AddAvatar(
                        modifier = Modifier.weight(1f),
                        onClick  = { onEvent(ProfileUiEvent.AddProfile) },
                    )
                    EditAvatar(
                        modifier = Modifier.weight(1f),
                        onClick  = { onEvent(ProfileUiEvent.EditProfiles) },
                    )
                }
            }

            Spacer(modifier = Modifier.weight(0.05f))
        }
    }
}

// ── Movie backdrop ────────────────────────────────────────────────────────────

@Composable
private fun MovieBackdrop(movie: Movie?) {
    if (movie?.backdropPath != null) {
        AsyncImage(
            model = "${BuildConfig.TMDB_IMAGE_BASE}w1280${movie.backdropPath}",
            contentDescription = movie.title,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
        )
    } else {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF1A1A1A))
        )
    }
}

// ── Profile avatar ────────────────────────────────────────────────────────────

@Composable
private fun ProfileAvatar(
    name: String,
    color: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {},
) {
    Column(
        modifier = modifier.clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .aspectRatio(1f)
                .clip(RoundedCornerShape(12.dp))
                .background(color),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Filled.SentimentSatisfiedAlt,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(48.dp),
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = name,
            color = Color(0xFFDDDDDD),
            fontSize = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

// ── Kids avatar ───────────────────────────────────────────────────────────────

@Composable
private fun KidsAvatar(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .aspectRatio(1f)
                .clip(RoundedCornerShape(12.dp))
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            Color(0xFFE53935), Color(0xFFFB8C00),
                            Color(0xFF43A047), Color(0xFF1E88E5),
                            Color(0xFF8E24AA),
                        )
                    )
                ),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "kids",
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.sp,
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Children",
            color = Color(0xFFDDDDDD),
            fontSize = 12.sp,
            textAlign = TextAlign.Center,
        )
    }
}

// ── Add avatar ────────────────────────────────────────────────────────────────

@Composable
private fun AddAvatar(
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {},
) {
    Column(
        modifier = modifier.clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .aspectRatio(1f)
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFF2A2A2A))
                .border(1.dp, Color(0xFF555555), RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Filled.Add,
                contentDescription = "Add profile",
                tint = Color(0xFFAAAAAA),
                modifier = Modifier.size(40.dp),
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Add",
            color = Color(0xFFDDDDDD),
            fontSize = 12.sp,
            textAlign = TextAlign.Center,
        )
    }
}

// ── Edit avatar ───────────────────────────────────────────────────────────────

@Composable
private fun EditAvatar(
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {},
) {
    Column(
        modifier = modifier.clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .aspectRatio(1f)
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFF2A2A2A))
                .border(1.dp, Color(0xFF555555), RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Filled.Edit,
                contentDescription = "Edit profiles",
                tint = Color(0xFFAAAAAA),
                modifier = Modifier.size(36.dp),
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Edit",
            color = Color(0xFFDDDDDD),
            fontSize = 12.sp,
            textAlign = TextAlign.Center,
        )
    }
}
