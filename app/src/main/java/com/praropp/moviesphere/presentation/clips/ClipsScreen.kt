package com.praropp.moviesphere.presentation.clips

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.praropp.moviesphere.presentation.clips.components.ClipItemOverlay
import com.praropp.moviesphere.presentation.clips.components.ClipPlayer

@Composable
fun ClipsScreen(
    viewModel: ClipsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    val screenHeight = LocalConfiguration.current.screenHeightDp.dp

    val activeIndex by remember { derivedStateOf { listState.firstVisibleItemIndex } }

    LaunchedEffect(activeIndex) {
        viewModel.onVisibleIndexChanged(activeIndex)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
    ) {
        LazyColumn(
            state         = listState,
            flingBehavior = rememberSnapFlingBehavior(listState),
            modifier      = Modifier.fillMaxSize(),
        ) {
            itemsIndexed(
                items = uiState.clips,
                key   = { _, clip -> clip.id },
            ) { index, clip ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(screenHeight),
                ) {
                    ClipPlayer(
                        clip     = clip,
                        isActive = index == activeIndex,
                        isMuted  = uiState.isMuted,
                    )
                    ClipItemOverlay(
                        clip    = clip,
                        isLiked = clip.id in uiState.likedIds,
                        isMuted = uiState.isMuted,
                        onLike  = { viewModel.toggleLike(clip.id) },
                        onMute  = { viewModel.toggleMute() },
                    )
                }
            }

            if (uiState.isLoadingMore) {
                item(key = "loading_more") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(screenHeight)
                            .background(Color.Black),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(color = Color(0xFFE50914))
                    }
                }
            }
        }

        if (uiState.isInitialLoading) {
            Box(
                modifier         = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(color = Color(0xFFE50914))
            }
        }

        if (uiState.errorMessage != null && uiState.clips.isEmpty()) {
            Column(
                modifier            = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text       = "Could not load clips",
                    color      = Color.White,
                    fontSize   = 18.sp,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text      = uiState.errorMessage!!,
                    color     = Color.Gray,
                    fontSize  = 13.sp,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(24.dp))
                Button(
                    onClick = viewModel::retry,
                    colors  = ButtonDefaults.buttonColors(containerColor = Color(0xFFE50914)),
                ) {
                    Text("Retry", color = Color.White)
                }
            }
        }
    }
}
