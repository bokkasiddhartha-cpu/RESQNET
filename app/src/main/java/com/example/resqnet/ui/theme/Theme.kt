package com.example.resqnet.ui.theme

import android.os.Build
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
    primary = ResqPrimary,
    onPrimary = ResqOnPrimary,
    secondary = ResqSecondary,
    onSecondary = ResqOnSecondary,
    tertiary = ResqTertiary,
    background = ResqBackground,
    onBackground = ResqOnBackground,
    surface = ResqSurface,
    onSurface = ResqOnBackground,
    surfaceContainer = ResqSurface,
    surfaceContainerHigh = ResqSurfaceHigh
)

private val LightColorScheme = lightColorScheme(
    primary = ResqPrimary,
    onPrimary = ResqOnPrimary,
    secondary = Color(0xFFE2E2E2),
    onSecondary = Color(0xFF222222),
    tertiary = ResqTertiary,
    background = Color(0xFFF8F8F8),
    onBackground = Color(0xFF111111),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF111111)
)

@Composable
fun RESQNETTheme(
    darkTheme: Boolean = true,
    // Dynamic color is available on Android 12+
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }

        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}