package com.praropp.moviesphere.presentation.profile

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.praropp.moviesphere.BuildConfig
import com.praropp.moviesphere.domain.model.Movie

// ── Profile data ──────────────────────────────────────────────────────────────
private data class ProfileData(val id: Int, val name: String, val color: Color)

@Composable
fun ProfileScreen(
    uiState: ProfileUiState,
    onEvent: (ProfileUiEvent) -> Unit,
) {
    val profiles = listOf(
        ProfileData(1, uiState.currentUserEmail.substringBefore("@").ifBlank { "User" }, Color(0xFF1565C0)),
        ProfileData(2, "Vishal", Color(0xFFCC0000)),
        ProfileData(3, "Lalit",  Color(0xFF00616A)),
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
    ) {

        // ── 1. Cycling movie backdrop ────────────────────────────────────
        // Keyed on the movie itself so the crossfade also fires when a silent
        // background refresh swaps the list under the same index.
        AnimatedContent(
            targetState = uiState.currentMovie,
            transitionSpec = { fadeIn(tween(1400)) togetherWith fadeOut(tween(1400)) },
            contentKey = { it?.id ?: -1 },
            label = "backdrop",
        ) { movie ->
            BackdropImage(movie = movie)
        }

        // ── 2. Dark gradient — light at top, heavy at bottom ─────────────
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.00f to Color(0x1A000000),
                            0.38f to Color(0x44000000),
                            0.62f to Color(0xAA000000),
                            0.78f to Color(0xCC111111),
                            1.00f to Color(0xF0111111),
                        )
                    )
                )
        )

        // ── 3. Content layer ─────────────────────────────────────────────
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            // Push movie title to ~52% down the screen
            Spacer(modifier = Modifier.weight(0.50f))

            // Movie title block
            val movie = uiState.currentMovie
            if (movie != null) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = movie.title.uppercase(),
                        color = Color.White,
                        fontWeight = FontWeight.Black,
                        fontSize = 28.sp,
                        letterSpacing = 1.5.sp,
                        textAlign = TextAlign.Center,
                        lineHeight = 34.sp,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (movie.releaseDate.length >= 7)
                            "Seasons coming on ${formatDate(movie.releaseDate)}"
                        else "Now Trending",
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center,
                    )
                }
            }

            // Small gap between title and profile section
            Spacer(modifier = Modifier.weight(0.07f))

            // ── Profile picker ───────────────────────────────────────────
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 36.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = "Choose your profile",
                    color = Color(0xFFAAAAAA),
                    fontSize = 14.sp,
                    letterSpacing = 0.2.sp,
                )

                Spacer(modifier = Modifier.height(18.dp))

                // Row 1 — named profiles
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    profiles.forEach { profile ->
                        SmileyProfileItem(
                            name      = profile.name,
                            bgColor   = profile.color,
                            modifier  = Modifier.weight(1f),
                            onClick   = { onEvent(ProfileUiEvent.ProfileSelected(profile.id)) },
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Row 2 — Kids / Add / Edit
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    KidsItem(modifier = Modifier.weight(1f))
                    AddItem(
                        modifier = Modifier.weight(1f),
                        onClick  = { onEvent(ProfileUiEvent.AddProfile) },
                    )
                    EditItem(
                        modifier = Modifier.weight(1f),
                        onClick  = { onEvent(ProfileUiEvent.EditProfiles) },
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

// ── Backdrop image ────────────────────────────────────────────────────────────

@Composable
private fun BackdropImage(movie: Movie?) {
    if (movie?.backdropPath != null) {
        AsyncImage(
            model = "${BuildConfig.TMDB_IMAGE_BASE}w1280${movie.backdropPath}",
            contentDescription = movie.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
    } else {
        Box(modifier = Modifier.fillMaxSize().background(Color(0xFF1C1C1C)))
    }
}

// ── Smiley profile item (Canvas-drawn face) ───────────────────────────────────

@Composable
private fun SmileyProfileItem(
    name: String,
    bgColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {},
) {
    Column(
        modifier = modifier.clickable(
            indication = null,
            interactionSource = remember { MutableInteractionSource() },
            onClick = onClick,
        ),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(20.dp))
                .background(bgColor),
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height

                // Left eye
                drawCircle(
                    color  = Color.White,
                    radius = w * 0.082f,
                    center = Offset(w * 0.345f, h * 0.375f),
                )
                // Right eye
                drawCircle(
                    color  = Color.White,
                    radius = w * 0.082f,
                    center = Offset(w * 0.655f, h * 0.375f),
                )
                // Smile arc
                drawArc(
                    color      = Color.White,
                    startAngle = 0f,
                    sweepAngle = 180f,
                    useCenter  = false,
                    topLeft    = Offset(w * 0.215f, h * 0.435f),
                    size       = Size(w * 0.570f, h * 0.330f),
                    style      = Stroke(width = w * 0.068f, cap = StrokeCap.Round),
                )
            }
        }
        Spacer(modifier = Modifier.height(7.dp))
        Text(
            text      = name,
            color     = Color.White,
            fontSize  = 12.sp,
            fontWeight = FontWeight.Normal,
            maxLines  = 1,
            overflow  = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

// ── Kids item ─────────────────────────────────────────────────────────────────

@Composable
private fun KidsItem(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(20.dp))
                .background(
                    Brush.horizontalGradient(
                        colorStops = arrayOf(
                            0.00f to Color(0xFF00BFA5),
                            0.18f to Color(0xFF76FF03),
                            0.36f to Color(0xFFFFD600),
                            0.54f to Color(0xFFFF6D00),
                            0.72f to Color(0xFFE91E63),
                            1.00f to Color(0xFF7B1FA2),
                        )
                    )
                ),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text       = "kids",
                color      = Color.White,
                fontSize   = 22.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 0.5.sp,
            )
        }
        Spacer(modifier = Modifier.height(7.dp))
        Text(
            text      = "Children",
            color     = Color.White,
            fontSize  = 12.sp,
            textAlign = TextAlign.Center,
        )
    }
}

// ── Add item ──────────────────────────────────────────────────────────────────

@Composable
private fun AddItem(
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {},
) {
    Column(
        modifier = modifier.clickable(
            indication = null,
            interactionSource = remember { MutableInteractionSource() },
            onClick = onClick,
        ),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0x55404040))
                .border(1.5.dp, Color(0x88888888), RoundedCornerShape(20.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Filled.Add,
                contentDescription = "Add profile",
                tint = Color(0xFFCCCCCC),
                modifier = Modifier.size(42.dp),
            )
        }
        Spacer(modifier = Modifier.height(7.dp))
        Text(
            text      = "Add",
            color     = Color.White,
            fontSize  = 12.sp,
            textAlign = TextAlign.Center,
        )
    }
}

// ── Edit item ─────────────────────────────────────────────────────────────────

@Composable
private fun EditItem(
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {},
) {
    Column(
        modifier = modifier.clickable(
            indication = null,
            interactionSource = remember { MutableInteractionSource() },
            onClick = onClick,
        ),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0x55404040))
                .border(1.5.dp, Color(0x88888888), RoundedCornerShape(20.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Filled.Edit,
                contentDescription = "Edit profiles",
                tint = Color(0xFFCCCCCC),
                modifier = Modifier.size(36.dp),
            )
        }
        Spacer(modifier = Modifier.height(7.dp))
        Text(
            text      = "Edit",
            color     = Color.White,
            fontSize  = 12.sp,
            textAlign = TextAlign.Center,
        )
    }
}

// ── Helpers ───────────────────────────────────────────────────────────────────

private fun formatDate(releaseDate: String): String {
    // "2024-05-12" → "12 May"
    return try {
        val parts = releaseDate.split("-")
        val monthNames = listOf(
            "Jan","Feb","Mar","Apr","May","Jun",
            "Jul","Aug","Sep","Oct","Nov","Dec"
        )
        val month = parts[1].toInt() - 1
        "${parts[2]} ${monthNames.getOrElse(month) { "" }}"
    } catch (e: Exception) {
        releaseDate.take(7)
    }
}
