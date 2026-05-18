package com.praropp.moviesphere.presentation.player.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCut
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.PictureInPicture
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.ThumbDownOffAlt
import androidx.compose.material.icons.outlined.ThumbUpOffAlt
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.praropp.moviesphere.presentation.player.ActiveSheet
import com.praropp.moviesphere.ui.theme.NetflixRed
import com.praropp.moviesphere.ui.theme.TextPrimary

@Composable
fun PlayerControlsOverlay(
    visible: Boolean,
    isLocked: Boolean,
    title: String,
    isPlaying: Boolean,
    isBuffering: Boolean,
    isAd: Boolean,
    positionMs: Long,
    durationMs: Long,
    bufferedMs: Long,
    playbackSpeed: Float,
    adCuePointsMs: List<Long>,
    onClose: () -> Unit,
    onLockToggle: () -> Unit,
    onPlayPause: () -> Unit,
    onSeekBack: () -> Unit,
    onSeekForward: () -> Unit,
    onSeek: (Long) -> Unit,
    onPipClick: () -> Unit,
    onClipClick: () -> Unit,
    onSheetClick: (ActiveSheet) -> Unit,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier.fillMaxSize(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.6f),
                            Color.Transparent,
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.75f),
                        )
                    )
                )
                .systemBarsPadding()
        ) {
            TopBar(
                title = title,
                isAd = isAd,
                isLocked = isLocked,
                onLockToggle = onLockToggle,
                onClose = onClose,
                onPipClick = onPipClick,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth(),
            )

            if (!isLocked && !isAd) {
                CenterTransport(
                    isPlaying = isPlaying,
                    onSeekBack = onSeekBack,
                    onPlayPause = onPlayPause,
                    onSeekForward = onSeekForward,
                    modifier = Modifier.align(Alignment.Center),
                )
            }

            if (isBuffering && !isAd) {
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(56.dp)
                        .background(Color.Black.copy(alpha = 0.4f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(color = NetflixRed, strokeWidth = 3.dp)
                }
            }

            if (!isLocked) {
                BottomControls(
                    isAd = isAd,
                    positionMs = positionMs,
                    durationMs = durationMs,
                    bufferedMs = bufferedMs,
                    playbackSpeed = playbackSpeed,
                    adCuePointsMs = adCuePointsMs,
                    onSeek = onSeek,
                    onClipClick = onClipClick,
                    onSheetClick = onSheetClick,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 10.dp),
                )
            }
        }
    }
}

@Composable
private fun TopBar(
    title: String,
    isAd: Boolean,
    isLocked: Boolean,
    onLockToggle: () -> Unit,
    onClose: () -> Unit,
    onPipClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.padding(horizontal = 14.dp, vertical = 6.dp),
    ) {
        Row(
            modifier = Modifier.align(Alignment.CenterStart),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "N",
                color = NetflixRed,
                fontSize = 28.sp,
                fontWeight = FontWeight.ExtraBold,
            )
            Spacer(Modifier.width(14.dp))
            Text(
                text = title.uppercase().ifBlank { "NOW PLAYING" },
                color = TextPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
        }

        if (!isLocked && !isAd) {
            Row(
                modifier = Modifier.align(Alignment.Center),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ReactionButton(icon = Icons.Outlined.ThumbDownOffAlt, description = "Not for me")
                Spacer(Modifier.width(14.dp))
                ReactionButton(icon = Icons.Outlined.ThumbUpOffAlt, description = "I like this")
                Spacer(Modifier.width(14.dp))
                ReactionButton(icon = Icons.Outlined.FavoriteBorder, description = "Love this")
            }
        }

        Row(
            modifier = Modifier.align(Alignment.CenterEnd),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (isAd) {
                Text(
                    text = "AD",
                    color = TextPrimary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .background(NetflixRed, RoundedCornerShape(50))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                )
                Spacer(Modifier.width(8.dp))
            }
            if (!isAd) {
                TopBarIconButton(
                    icon = Icons.Outlined.PictureInPicture,
                    description = "Picture in Picture",
                    onClick = onPipClick,
                )
            }
            TopBarIconButton(
                icon = if (isLocked) Icons.Outlined.Lock else Icons.Outlined.LockOpen,
                description = if (isLocked) "Unlock" else "Lock",
                onClick = onLockToggle,
            )
            TopBarIconButton(
                icon = Icons.Outlined.Close,
                description = "Close",
                onClick = onClose,
            )
        }
    }
}

@Composable
private fun ReactionButton(icon: ImageVector, description: String) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .background(Color.White.copy(alpha = 0.12f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = TextPrimary,
            modifier = Modifier.size(22.dp),
        )
    }
}

@Composable
private fun TopBarIconButton(icon: ImageVector, description: String, onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = TextPrimary,
            modifier = Modifier.size(24.dp),
        )
    }
}

@Composable
private fun CenterTransport(
    isPlaying: Boolean,
    onSeekBack: () -> Unit,
    onPlayPause: () -> Unit,
    onSeekForward: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onSeekBack, modifier = Modifier.size(80.dp)) {
            Icon(
                imageVector = Icons.Filled.Replay10,
                contentDescription = "Replay 10 seconds",
                tint = TextPrimary,
                modifier = Modifier.size(60.dp),
            )
        }
        IconButton(onClick = onPlayPause, modifier = Modifier.size(96.dp)) {
            Icon(
                imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                contentDescription = if (isPlaying) "Pause" else "Play",
                tint = TextPrimary,
                modifier = Modifier.size(72.dp),
            )
        }
        IconButton(onClick = onSeekForward, modifier = Modifier.size(80.dp)) {
            Icon(
                imageVector = Icons.Filled.Forward10,
                contentDescription = "Forward 10 seconds",
                tint = TextPrimary,
                modifier = Modifier.size(60.dp),
            )
        }
    }
}

@Composable
private fun BottomControls(
    isAd: Boolean,
    positionMs: Long,
    durationMs: Long,
    bufferedMs: Long,
    playbackSpeed: Float,
    adCuePointsMs: List<Long>,
    onSeek: (Long) -> Unit,
    onClipClick: () -> Unit,
    onSheetClick: (ActiveSheet) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        if (!isAd) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                NetflixProgressBar(
                    positionMs = positionMs,
                    bufferedMs = bufferedMs,
                    durationMs = durationMs,
                    adCuePointsMs = adCuePointsMs,
                    onSeek = onSeek,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    text = formatTime((durationMs - positionMs).coerceAtLeast(0L)),
                    color = TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }

            Spacer(Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BottomAction(
                    icon = Icons.Outlined.ContentCut,
                    label = "Clip",
                    onClick = onClipClick,
                )
                BottomAction(
                    icon = Icons.Outlined.Speed,
                    label = "Speed (${formatSpeedLabel(playbackSpeed)})",
                    onClick = { onSheetClick(ActiveSheet.Speed) },
                )
                BottomAction(
                    icon = Icons.Outlined.ChatBubbleOutline,
                    label = "Audio & Subtitles",
                    onClick = { onSheetClick(ActiveSheet.AudioSubtitles) },
                )
            }
        }
    }
}

@Composable
private fun BottomAction(icon: ImageVector, label: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = TextPrimary,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = label,
            color = TextPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
fun LockedOverlay(
    visible: Boolean,
    onUnlock: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier.fillMaxSize(),
    ) {
        Box(modifier = Modifier.fillMaxSize().systemBarsPadding()) {
            IconButton(
                onClick = onUnlock,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 24.dp)
                    .size(56.dp)
                    .background(Color.Black.copy(alpha = 0.5f), CircleShape),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Lock,
                    contentDescription = "Unlock",
                    tint = TextPrimary,
                    modifier = Modifier.size(28.dp),
                )
            }
        }
    }
}

private fun formatTime(ms: Long): String {
    val totalSeconds = (ms / 1000).coerceAtLeast(0)
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) {
        "%d:%02d:%02d".format(hours, minutes, seconds)
    } else {
        "%d:%02d".format(minutes, seconds)
    }
}

private fun formatSpeedLabel(speed: Float): String =
    if (speed % 1f == 0f) "${speed.toInt()}x" else "${speed}x"
