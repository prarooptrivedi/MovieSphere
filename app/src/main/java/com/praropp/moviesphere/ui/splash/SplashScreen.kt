package com.praropp.moviesphere.ui.splash

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.praropp.moviesphere.ui.theme.NetflixBlack
import com.praropp.moviesphere.ui.theme.NetflixRed
import com.praropp.moviesphere.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val SPLASH_DURATION_MS = 3000L

@Composable
fun SplashScreen(onSplashComplete: () -> Unit) {

    // Logo: scale from 0.4 → 1.0 with a slight overshoot feel
    val logoScale = remember { Animatable(0.4f) }
    val logoAlpha = remember { Animatable(0f) }

    // Tagline fades in after logo settles
    val taglineAlpha = remember { Animatable(0f) }

    // Bottom red bar slides up from off-screen
    val barAlpha = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        // Phase 1: logo scales in (600ms)
        launch {
            logoAlpha.animateTo(1f, tween(400))
        }
        logoScale.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = 700,
                easing = FastOutSlowInEasing,
            )
        )

        // Phase 2: tagline fades in (500ms delay after logo)
        launch {
            delay(200)
            taglineAlpha.animateTo(1f, tween(600))
        }

        // Phase 3: bottom bar fades in
        launch {
            delay(400)
            barAlpha.animateTo(1f, tween(500))
        }

        // Hold for the remaining time, then exit
        delay(SPLASH_DURATION_MS)
        onSplashComplete()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(NetflixBlack),
        contentAlignment = Alignment.Center,
    ) {

        // ── Center logo group ──────────────────────────────────────────
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 32.dp),
        ) {

            // Large "M" lettermark in Netflix red
            Text(
                text = "M",
                fontSize = 120.sp,
                fontWeight = FontWeight.Black,
                color = NetflixRed,
                modifier = Modifier.graphicsLayer {
                    scaleX = logoScale.value
                    scaleY = logoScale.value
                    alpha  = logoAlpha.value
                },
            )

            Spacer(modifier = Modifier.height(4.dp))

            // App name
            Text(
                text = "MOVIESPHERE",
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                letterSpacing = 6.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.alpha(logoAlpha.value),
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Tagline
            Text(
                text = "Unlimited movies, shows & more.",
                fontSize = 13.sp,
                fontWeight = FontWeight.Normal,
                color = TextSecondary,
                letterSpacing = 0.5.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.alpha(taglineAlpha.value),
            )
        }

        // ── Gradient vignette at bottom (Netflix-style depth) ──────────
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, NetflixBlack),
                    )
                )
        )

        // ── Signature red bar at the very bottom ───────────────────────
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .align(Alignment.BottomCenter)
                .alpha(barAlpha.value)
                .background(NetflixRed)
        )
    }
}
