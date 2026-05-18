package com.praropp.moviesphere.presentation.player.components

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput

enum class SwipeSide { Left, Right }

@Composable
fun PlayerGestureLayer(
    enabled: Boolean,
    onSingleTap: () -> Unit,
    onDoubleTap: (isLeft: Boolean) -> Unit,
    onVerticalDrag: (side: SwipeSide, deltaFraction: Float) -> Unit,
    onVerticalDragEnd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectTapGestures(
                    onTap = { onSingleTap() },
                    onDoubleTap = { offset: Offset ->
                        onDoubleTap(offset.x < size.width / 2f)
                    },
                )
            }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectVerticalDragGestures(
                    onDragEnd = { onVerticalDragEnd() },
                    onDragCancel = { onVerticalDragEnd() },
                ) { change, dragAmount ->
                    val side = if (change.position.x < size.width / 2f) SwipeSide.Left else SwipeSide.Right
                    // Negative dy means swipe up → increase. Express as fraction of height.
                    val deltaFraction = -dragAmount / size.height.toFloat()
                    onVerticalDrag(side, deltaFraction)
                }
            }
    )
}
