package com.praropp.moviesphere

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.praropp.moviesphere.ui.splash.SplashScreen
import com.praropp.moviesphere.ui.theme.MovieSphereTheme
import com.praropp.moviesphere.ui.theme.NetflixBlack
import com.praropp.moviesphere.ui.theme.NetflixRed

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        // Must be called before super.onCreate() — handles the cold-start system splash
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            MovieSphereTheme {
                var showSplash by remember { mutableStateOf(true) }

                AnimatedContent(
                    targetState = showSplash,
                    transitionSpec = {
                        fadeIn(tween(600)) togetherWith fadeOut(tween(400))
                    },
                    label = "splash_transition",
                ) { isSplash ->
                    if (isSplash) {
                        SplashScreen(onSplashComplete = { showSplash = false })
                    } else {
                        // ── Placeholder: replaced in the next step with NavGraph ──
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(NetflixBlack),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "Welcome to MovieSphere",
                                color = Color.White,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "▶",
                                color = NetflixRed,
                                fontSize = 60.sp,
                            )
                        }
                    }
                }
            }
        }
    }
}
