package com.praropp.moviesphere.presentation.player.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BrightnessHigh
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.praropp.moviesphere.ui.theme.NetflixRed
import com.praropp.moviesphere.ui.theme.TextPrimary

enum class SwipeKind { Brightness, Volume }

@Composable
fun SwipeIndicator(
    visible: Boolean,
    kind: SwipeKind,
    valueFraction: Float, // 0f..1f
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier,
    ) {
        Row(modifier = Modifier.fillMaxWidth().fillMaxHeight()) {
            if (kind == SwipeKind.Brightness) {
                IndicatorBar(
                    icon = Icons.Filled.BrightnessHigh,
                    label = "Brightness",
                    fraction = valueFraction.coerceIn(0f, 1f),
                )
                Spacer(Modifier.weight(1f))
            } else {
                Spacer(Modifier.weight(1f))
                IndicatorBar(
                    icon = Icons.Filled.VolumeUp,
                    label = "Volume",
                    fraction = valueFraction.coerceIn(0f, 1f),
                )
            }
        }
    }
}

@Composable
private fun IndicatorBar(
    icon: ImageVector,
    label: String,
    fraction: Float,
) {
    Box(
        modifier = Modifier
            .padding(28.dp)
            .background(Color.Black.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
            .padding(horizontal = 14.dp, vertical = 18.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(imageVector = icon, contentDescription = label, tint = TextPrimary)
            Spacer(Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .width(6.dp)
                    .height(140.dp)
                    .background(Color.White.copy(alpha = 0.25f), RoundedCornerShape(3.dp)),
                contentAlignment = Alignment.BottomCenter,
            ) {
                Box(
                    modifier = Modifier
                        .width(6.dp)
                        .height((140 * fraction).dp)
                        .background(NetflixRed, RoundedCornerShape(3.dp)),
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = "${(fraction * 100).toInt()}%",
                color = TextPrimary,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}
