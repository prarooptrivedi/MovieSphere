package com.praropp.moviesphere.presentation.player.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import com.praropp.moviesphere.ui.theme.NetflixRed

private val AdMarkerYellow = Color(0xFFFFD400)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NetflixProgressBar(
    positionMs: Long,
    bufferedMs: Long,
    durationMs: Long,
    adCuePointsMs: List<Long>,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isDragging by interactionSource.collectIsDraggedAsState()
    val thumbSize by animateDpAsState(
        targetValue = if (isDragging) 16.dp else 11.dp,
        label = "thumb",
    )

    val fraction = if (durationMs > 0) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f
    val bufferedFraction = if (durationMs > 0) (bufferedMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f

    Box(
        modifier = modifier.height(28.dp),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
        ) {
            val trackHeight = 3.dp.toPx()
            val y = size.height / 2f
            drawLine(
                color = Color.White.copy(alpha = 0.22f),
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = trackHeight,
                cap = StrokeCap.Round,
            )
            if (bufferedFraction > 0f) {
                drawLine(
                    color = Color.White.copy(alpha = 0.45f),
                    start = Offset(0f, y),
                    end = Offset(size.width * bufferedFraction, y),
                    strokeWidth = trackHeight,
                    cap = StrokeCap.Round,
                )
            }
            if (durationMs > 0) {
                val radius = 4.dp.toPx()
                adCuePointsMs.forEach { cueMs ->
                    val f = (cueMs.toFloat() / durationMs).coerceIn(0f, 1f)
                    drawCircle(
                        color = AdMarkerYellow,
                        radius = radius,
                        center = Offset(size.width * f, y),
                    )
                }
            }
        }

        Slider(
            value = fraction,
            onValueChange = { f ->
                if (durationMs > 0) onSeek((f * durationMs).toLong())
            },
            valueRange = 0f..1f,
            interactionSource = interactionSource,
            thumb = {
                Box(
                    modifier = Modifier
                        .size(thumbSize)
                        .background(NetflixRed, CircleShape),
                )
            },
            track = { sliderState ->
                val activeFraction = sliderState.value.coerceIn(0f, 1f)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(activeFraction)
                            .fillMaxHeight()
                            .background(NetflixRed, RoundedCornerShape(2.dp)),
                    )
                }
            },
            colors = SliderDefaults.colors(
                thumbColor = Color.Transparent,
                activeTrackColor = Color.Transparent,
                inactiveTrackColor = Color.Transparent,
                disabledThumbColor = Color.Transparent,
                disabledActiveTrackColor = Color.Transparent,
                disabledInactiveTrackColor = Color.Transparent,
            ),
            modifier = Modifier.fillMaxSize(),
        )
    }
}
