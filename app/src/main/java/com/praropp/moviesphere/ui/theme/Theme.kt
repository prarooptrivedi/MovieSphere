package com.praropp.moviesphere.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val NetflixColorScheme = darkColorScheme(
    primary          = NetflixRed,
    onPrimary        = TextPrimary,
    primaryContainer = NetflixRedDark,
    secondary        = NetflixLightGray,
    onSecondary      = TextPrimary,
    background       = NetflixBlack,
    onBackground     = TextPrimary,
    surface          = NetflixDarkGray,
    onSurface        = TextPrimary,
    surfaceVariant   = NetflixMediumGray,
    onSurfaceVariant = TextSecondary,
    error            = NetflixRed,
    onError          = TextPrimary,
)

@Composable
fun MovieSphereTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = NetflixColorScheme,
        typography  = Typography,
        content     = content,
    )
}
