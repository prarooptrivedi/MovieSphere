package com.praropp.moviesphere.presentation.player

import android.app.Activity
import android.app.PictureInPictureParams
import android.content.Context
import android.content.pm.ActivityInfo
import android.media.AudioManager
import android.os.Build
import android.util.Rational
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.C
import com.praropp.moviesphere.presentation.player.components.ActiveSheetHost
import com.praropp.moviesphere.presentation.player.components.BrightnessSlider
import com.praropp.moviesphere.presentation.player.components.LockedOverlay
import com.praropp.moviesphere.presentation.player.components.PlayerControlsOverlay
import com.praropp.moviesphere.presentation.player.components.PlayerGestureLayer
import com.praropp.moviesphere.presentation.player.components.PlayerSurface
import com.praropp.moviesphere.presentation.player.components.SkipRippleIndicator
import com.praropp.moviesphere.presentation.player.components.SwipeIndicator
import com.praropp.moviesphere.presentation.player.components.SwipeKind
import com.praropp.moviesphere.presentation.player.components.SwipeSide
import com.praropp.moviesphere.presentation.util.PipState
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@EntryPoint
@InstallIn(SingletonComponent::class)
interface PipStateEntryPoint {
    fun pipState(): PipState
}

@Composable
fun VideoPlayerScreen(
    onBack: () -> Unit,
    viewModel: VideoPlayerViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val pipState = remember {
        EntryPointAccessors.fromApplication(
            context.applicationContext,
            PipStateEntryPoint::class.java,
        ).pipState()
    }
    val isInPip by pipState.isInPip.collectAsStateWithLifecycle()

    DisposableEffect(Unit) {
        pipState.setPlayerActive(true)
        onDispose { pipState.setPlayerActive(false) }
    }

    DisposableEffect(Unit) {
        val activity = context as? Activity
        val previous = activity?.requestedOrientation ?: ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        onDispose { activity?.requestedOrientation = previous }
    }

    DisposableEffect(Unit) {
        val window = (context as? Activity)?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        onDispose { window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE) }
    }

    val view = LocalView.current
    DisposableEffect(view) {
        val window = (context as? Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        controller?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller?.hide(WindowInsetsCompat.Type.systemBars())
        onDispose { controller?.show(WindowInsetsCompat.Type.systemBars()) }
    }

    var controlsVisible by remember { mutableStateOf(true) }
    var isLocked by remember { mutableStateOf(false) }
    var skipFeedback by remember { mutableStateOf<Pair<Boolean, Long>?>(null) }
    var swipe by remember { mutableStateOf<SwipeProgress?>(null) }
    var brightness by remember { mutableFloatStateOf(getCurrentBrightness(context)) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(controlsVisible, uiState.isPlaying, isLocked) {
        if (controlsVisible && uiState.isPlaying && !isLocked) {
            delay(3500L)
            controlsVisible = false
        }
    }

    LaunchedEffect(skipFeedback?.second) {
        if (skipFeedback != null) {
            delay(700L)
            skipFeedback = null
        }
    }

    BackHandler { onBack() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
    ) {
        PlayerSurface(
            player = viewModel.player,
            subtitlesActive = uiState.subtitlesActive,
            onAdViewGroupReady = viewModel::bindAdViewGroup,
            modifier = Modifier.fillMaxSize(),
        )

        if (!isInPip) {
            PlayerGestureLayer(
                enabled = !uiState.isAd && !isLocked,
                onSingleTap = { controlsVisible = !controlsVisible },
                onDoubleTap = { isLeft ->
                    if (isLeft) viewModel.seekBack() else viewModel.seekForward()
                    skipFeedback = isLeft to System.currentTimeMillis()
                },
                onVerticalDrag = { side, deltaFraction ->
                    when (side) {
                        SwipeSide.Left -> {
                            val current = swipe?.value ?: brightness
                            val next = (current + deltaFraction).coerceIn(0f, 1f)
                            setBrightness(context, next)
                            brightness = next
                            swipe = SwipeProgress(SwipeKind.Brightness, next)
                        }
                        SwipeSide.Right -> {
                            val current = swipe?.value ?: getCurrentVolumeFraction(context)
                            val next = (current + deltaFraction).coerceIn(0f, 1f)
                            setVolumeFraction(context, next)
                            swipe = SwipeProgress(SwipeKind.Volume, next)
                        }
                    }
                },
                onVerticalDragEnd = {
                    scope.launch {
                        delay(500L)
                        swipe = null
                    }
                },
                modifier = Modifier.fillMaxSize(),
            )

            SkipRippleIndicator(
                visible = skipFeedback != null,
                isLeft = skipFeedback?.first == true,
                modifier = Modifier.fillMaxSize(),
            )

            swipe?.let {
                SwipeIndicator(
                    visible = true,
                    kind = it.kind,
                    valueFraction = it.value,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            if (!isLocked && controlsVisible) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .systemBarsPadding(),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    BrightnessSlider(
                        fraction = brightness,
                        onChange = { value ->
                            brightness = value
                            setBrightness(context, value)
                        },
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
            }

            PlayerControlsOverlay(
                visible = !isLocked && (controlsVisible || !uiState.isPlaying || uiState.isAd),
                isLocked = isLocked,
                title = uiState.title.ifBlank { "Now Playing" },
                isPlaying = uiState.isPlaying,
                isBuffering = uiState.isBuffering,
                isAd = uiState.isAd,
                positionMs = uiState.positionMs,
                durationMs = uiState.durationMs,
                bufferedMs = uiState.bufferedMs,
                playbackSpeed = uiState.playbackSpeed,
                adCuePointsMs = uiState.adCuePointsMs,
                onClose = onBack,
                onLockToggle = {
                    isLocked = !isLocked
                    controlsVisible = true
                },
                onPlayPause = {
                    viewModel.togglePlayPause()
                    controlsVisible = true
                },
                onSeekBack = {
                    viewModel.seekBack()
                    skipFeedback = true to System.currentTimeMillis()
                },
                onSeekForward = {
                    viewModel.seekForward()
                    skipFeedback = false to System.currentTimeMillis()
                },
                onSeek = { viewModel.seekTo(it) },
                onPipClick = { enterPip(context) },
                onClipClick = { /* placeholder for future clip/share feature */ },
                onSheetClick = { viewModel.showSheet(it) },
            )

            LockedOverlay(
                visible = isLocked,
                onUnlock = { isLocked = false; controlsVisible = true },
            )

            ActiveSheetHost(
                state = uiState,
                onDismiss = viewModel::hideSheet,
                onQualitySelect = { gIdx, tIdx -> viewModel.selectTrack(C.TRACK_TYPE_VIDEO, gIdx, tIdx) },
                onQualityAuto = { viewModel.resetTrackTypeToAuto(C.TRACK_TYPE_VIDEO) },
                onAudioSelect = { gIdx, tIdx -> viewModel.selectTrack(C.TRACK_TYPE_AUDIO, gIdx, tIdx) },
                onSubtitleSelect = { gIdx, tIdx -> viewModel.selectTrack(C.TRACK_TYPE_TEXT, gIdx, tIdx) },
                onSubtitleOff = { viewModel.disableTrackType(C.TRACK_TYPE_TEXT) },
                onSpeedSelect = { viewModel.setSpeed(it) },
            )

            if (uiState.isBuffering && !uiState.isAd) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(color = Color.White)
                }
            }
        }
    }
}

private data class SwipeProgress(val kind: SwipeKind, val value: Float)

private fun enterPip(context: Context) {
    val activity = (context as? Activity) ?: return
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
    runCatching {
        activity.enterPictureInPictureMode(
            PictureInPictureParams.Builder()
                .setAspectRatio(Rational(16, 9))
                .build()
        )
    }
}

private fun getCurrentBrightness(context: Context): Float {
    val activity = context as? Activity ?: return 0.5f
    val lp = activity.window.attributes
    val current = lp.screenBrightness
    return if (current < 0f) 0.5f else current.coerceIn(0f, 1f)
}

private fun setBrightness(context: Context, value: Float) {
    val activity = context as? Activity ?: return
    val lp = activity.window.attributes
    lp.screenBrightness = value.coerceIn(0.01f, 1f)
    activity.window.attributes = lp
}

private fun getCurrentVolumeFraction(context: Context): Float {
    val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
    return am.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / max
}

private fun setVolumeFraction(context: Context, fraction: Float) {
    val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
    val target = (fraction.coerceIn(0f, 1f) * max).toInt()
    am.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
}
