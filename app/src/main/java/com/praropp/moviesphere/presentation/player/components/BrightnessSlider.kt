package com.praropp.moviesphere.presentation.player.components

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.praropp.moviesphere.ui.theme.TextPrimary

@Composable
fun BrightnessSlider(
    fraction: Float,
    onChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val clamped = fraction.coerceIn(0f, 1f)
    Column(
        modifier = modifier.padding(start = 12.dp, end = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            imageVector = Icons.Outlined.LightMode,
            contentDescription = "Brightness",
            tint = TextPrimary,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.height(8.dp))
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(220.dp)
                .background(Color.White.copy(alpha = 0.25f), RoundedCornerShape(2.dp))
                .pointerInput(Unit) {
                    detectVerticalDragGestures { _, dy ->
                        val delta = -dy / size.height.toFloat()
                        onChange((clamped + delta).coerceIn(0f, 1f))
                    }
                },
            contentAlignment = Alignment.BottomCenter,
        ) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .fillMaxHeight(clamped)
                    .background(TextPrimary, RoundedCornerShape(2.dp)),
            )
        }
    }
}
