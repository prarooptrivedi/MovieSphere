package com.praropp.moviesphere.presentation.player.components

import android.view.ViewGroup
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView

@Composable
fun PlayerSurface(
    player: ExoPlayer,
    onAdViewGroupReady: (ViewGroup?) -> Unit,
    modifier: Modifier = Modifier,
) {
    AndroidView(
        factory = { ctx ->
            PlayerView(ctx).apply {
                useController = false
                resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                this.player = player
                onAdViewGroupReady(adViewGroup)
            }
        },
        update = { view ->
            view.player = player
        },
        onRelease = { view ->
            view.player = null
            onAdViewGroupReady(null)
        },
        modifier = modifier.fillMaxSize(),
    )
}
