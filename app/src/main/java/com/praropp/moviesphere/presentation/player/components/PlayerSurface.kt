@file:OptIn(androidx.media3.common.util.UnstableApi::class)

package com.praropp.moviesphere.presentation.player.components

import android.graphics.Color as AndroidColor
import android.graphics.Typeface
import android.view.ViewGroup
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.CaptionStyleCompat
import androidx.media3.ui.PlayerView
import androidx.media3.ui.SubtitleView

@Composable
fun PlayerSurface(
    player: ExoPlayer,
    subtitlesActive: Boolean,
    onAdViewGroupReady: (ViewGroup?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val playerViewRef = remember { mutableStateOf<PlayerView?>(null) }

    LaunchedEffect(subtitlesActive) {
        if (!subtitlesActive) {
            playerViewRef.value?.subtitleView?.setCues(null)
        }
    }

    AndroidView(
        factory = { ctx ->
            PlayerView(ctx).apply {
                useController = false
                resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                this.player = player
                subtitleView?.apply {
                    setApplyEmbeddedStyles(false)
                    setApplyEmbeddedFontSizes(false)
                    setStyle(
                        CaptionStyleCompat(
                            AndroidColor.WHITE,
                            AndroidColor.argb(160, 0, 0, 0),
                            AndroidColor.TRANSPARENT,
                            CaptionStyleCompat.EDGE_TYPE_OUTLINE,
                            AndroidColor.BLACK,
                            Typeface.DEFAULT_BOLD,
                        )
                    )
                    setFractionalTextSize(SubtitleView.DEFAULT_TEXT_SIZE_FRACTION * 1.1f)
                    setBottomPaddingFraction(0.12f)
                }
                playerViewRef.value = this
                onAdViewGroupReady(adViewGroup)
            }
        },
        update = { view ->
            view.player = player
            if (!subtitlesActive) {
                view.subtitleView?.setCues(null)
            }
        },
        onRelease = { view ->
            view.player = null
            playerViewRef.value = null
            onAdViewGroupReady(null)
        },
        modifier = modifier.fillMaxSize(),
    )
}
