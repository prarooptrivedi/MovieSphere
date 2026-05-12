package com.praropp.moviesphere.presentation.search

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.praropp.moviesphere.presentation.search.composables.RecommendedMovieItem
import com.praropp.moviesphere.presentation.search.composables.SearchBar
import com.praropp.moviesphere.presentation.search.composables.SearchHeader
import com.praropp.moviesphere.presentation.search.composables.SearchMovieItem
import com.praropp.moviesphere.presentation.search.composables.SmartSearchSection

// ── Hardcoded data ────────────────────────────────────────────────────────────

private val allMovies = listOf(
    SearchMovieItem(
        id = 1, title = "The Roast of Kevin Hart",
        thumbnailGradient = listOf(Color(0xFF3D1C0E), Color(0xFF1A0A06)),
    ),
    SearchMovieItem(
        id = 2, title = "Biker",
        thumbnailGradient = listOf(Color(0xFF1A2C0E), Color(0xFF0D1A06)),
        topRank = 10,
    ),
    SearchMovieItem(
        id = 3, title = "Eko",
        thumbnailGradient = listOf(Color(0xFF0E2C1A), Color(0xFF061A0D)),
    ),
    SearchMovieItem(
        id = 4, title = "Vertical Limit",
        thumbnailGradient = listOf(Color(0xFF0E1A2C), Color(0xFF060D1A)),
    ),
    SearchMovieItem(
        id = 5, title = "Stranger Things",
        thumbnailGradient = listOf(Color(0xFF1C0E28), Color(0xFF0D0614)),
        isRecentlyAdded = false,
    ),
    SearchMovieItem(
        id = 6, title = "The Crown",
        thumbnailGradient = listOf(Color(0xFF1E1A0A), Color(0xFF121005)),
        isRecentlyAdded = false,
    ),
    SearchMovieItem(
        id = 7, title = "Ozark",
        thumbnailGradient = listOf(Color(0xFF0A1520), Color(0xFF050B10)),
        isRecentlyAdded = false,
    ),
    SearchMovieItem(
        id = 8, title = "Money Heist",
        thumbnailGradient = listOf(Color(0xFF2C0E0E), Color(0xFF1A0606)),
    ),
    SearchMovieItem(
        id = 9, title = "Dark",
        thumbnailGradient = listOf(Color(0xFF0A0A20), Color(0xFF050510)),
        isRecentlyAdded = false,
    ),
    SearchMovieItem(
        id = 10, title = "Squid Game",
        thumbnailGradient = listOf(Color(0xFF1A2010), Color(0xFF0D1008)),
        topRank = 1,
    ),
    SearchMovieItem(
        id = 11, title = "Wednesday",
        thumbnailGradient = listOf(Color(0xFF141414), Color(0xFF0A0A0A)),
    ),
    SearchMovieItem(
        id = 12, title = "The Witcher",
        thumbnailGradient = listOf(Color(0xFF1A1008), Color(0xFF0D0804)),
        isRecentlyAdded = false,
    ),
)

// ── Screen ────────────────────────────────────────────────────────────────────

private val HEADER_HEIGHT = 72.dp

@Composable
fun SearchScreen(modifier: Modifier = Modifier) {
    var query by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    // Hide header once the user has scrolled past the very top
    val isHeaderVisible by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset < 10
        }
    }

    val displayedMovies = remember(query) {
        if (query.isBlank()) allMovies
        else allMovies.filter { it.title.contains(query, ignoreCase = true) }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .statusBarsPadding()
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
        ) {
            // Space so content starts below the floating header
            item { Spacer(modifier = Modifier.height(HEADER_HEIGHT)) }

            // Search bar
            item {
                SearchBar(
                    query = query,
                    onQueryChange = { query = it },
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }

            // Smart search section — hidden while the user is actively searching
            if (query.isBlank()) {
                item {
                    Spacer(modifier = Modifier.height(20.dp))
                    SmartSearchSection(
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            }

            // Section title
            item {
                Spacer(modifier = Modifier.height(28.dp))
                Text(
                    text = if (query.isBlank()) "Recommended Shows & Movies"
                           else "Results for \"$query\"",
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                Spacer(modifier = Modifier.height(8.dp))
            }

            if (displayedMovies.isEmpty()) {
                item {
                    Text(
                        text = "No results found",
                        color = Color(0xFF808080),
                        fontSize = 14.sp,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 24.dp),
                    )
                }
            } else {
                items(items = displayedMovies, key = { it.id }) { item ->
                    RecommendedMovieItem(
                        item = item,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                    )
                    HorizontalDivider(
                        color = Color(0xFF1E1E1E),
                        thickness = 0.5.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(32.dp)) }
        }

        // Floating header that hides on scroll
        AnimatedVisibility(
            visible = isHeaderVisible,
            enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
            exit  = slideOutVertically(targetOffsetY  = { -it }) + fadeOut(),
            modifier = Modifier.align(Alignment.TopStart),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.Black)
            ) {
                SearchHeader()
            }
        }
    }
}
