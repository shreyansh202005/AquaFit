package com.shreyansh.aquafit.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF90CAF9),
    secondary = Color(0xFF64B5F6),
    tertiary = Color(0xFF4FC3F7),
    background = Color(0xFF121212),
    surface = Color(0xFF1E1E1E),
    onPrimary = Color.Black,
    onSecondary = Color.Black,
    onTertiary = Color.Black,
    onBackground = Color.White,
    onSurface = Color.White
)

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF1976D2),
    secondary = Color(0xFF2196F3),
    tertiary = Color(0xFF03A9F4),
    background = Color(0xFFF5F5F5),
    surface = Color.White,
    onPrimary = Color.White,
    onSecondary = Color.White,
    onTertiary = Color.White,
    onBackground = Color(0xFF1C1B1F),
    onSurface = Color(0xFF1C1B1F)
)

data class AquaFitGradients(
    val mainBackground: Brush,
    val cardBackground: Brush
)

val LocalAquaFitGradients = staticCompositionLocalOf {
    AquaFitGradients(
        mainBackground = Brush.verticalGradient(listOf(Color(0xFF1A237E), Color(0xFF2196F3))),
        cardBackground = Brush.verticalGradient(listOf(Color.White, Color.White))
    )
}

@Composable
fun AquaFitTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // Dynamic color is available on Android 12+
    dynamicColor: Boolean = false, // Disabled for more consistent branding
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

    val gradients = if (darkTheme) {
        AquaFitGradients(
            mainBackground = Brush.verticalGradient(
                colors = listOf(Color(0xFF0D1B2A), Color(0xFF1B263B), Color(0xFF415A77))
            ),
            cardBackground = Brush.verticalGradient(
                colors = listOf(Color.White.copy(alpha = 0.05f), Color.White.copy(alpha = 0.02f))
            )
        )
    } else {
        AquaFitGradients(
            mainBackground = Brush.verticalGradient(
                colors = listOf(Color(0xFF0D47A1), Color(0xFF1976D2), Color(0xFF4FC3F7))
            ),
            cardBackground = Brush.verticalGradient(
                colors = listOf(Color.White.copy(alpha = 0.15f), Color.White.copy(alpha = 0.1f))
            )
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
        }
    }

    androidx.compose.runtime.CompositionLocalProvider(
        LocalAquaFitGradients provides gradients
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}
