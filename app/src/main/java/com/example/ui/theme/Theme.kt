package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

@Immutable
data class AthletimerColors(
    val background: Color,
    val secondaryBackground: Color,
    val cardBackground: Color,
    val accent: Color,
    val secondaryAccent: Color,
    val primaryText: Color,
    val secondaryText: Color,
    val danger: Color,
    val divider: Color,
    val isDark: Boolean
)

private val DarkAthletimerColors = AthletimerColors(
    background = MidnightBg,
    secondaryBackground = MidnightSecondaryBg,
    cardBackground = MidnightCardBg,
    accent = MidnightAccent,
    secondaryAccent = MidnightSecondaryAccent,
    primaryText = MidnightPrimaryText,
    secondaryText = MidnightSecondaryText,
    danger = MidnightDanger,
    divider = MidnightDivider,
    isDark = true
)

private val LightAthletimerColors = AthletimerColors(
    background = TrackBg,
    secondaryBackground = TrackSecondaryBg,
    cardBackground = TrackCardBg,
    accent = TrackAccent,
    secondaryAccent = TrackSecondaryAccent,
    primaryText = TrackPrimaryText,
    secondaryText = TrackSecondaryText,
    danger = TrackDanger,
    divider = TrackDivider,
    isDark = false
)

val LocalAthletimerColors = staticCompositionLocalOf { DarkAthletimerColors }

private val DarkColorScheme = darkColorScheme(
    primary = MidnightAccent,
    onPrimary = MidnightBg,
    primaryContainer = MidnightAccent.copy(alpha = 0.16f),
    onPrimaryContainer = MidnightAccent,
    secondary = MidnightSecondaryAccent,
    onSecondary = MidnightBg,
    secondaryContainer = MidnightSecondaryAccent.copy(alpha = 0.16f),
    onSecondaryContainer = MidnightSecondaryAccent,
    background = MidnightBg,
    onBackground = MidnightPrimaryText,
    surface = MidnightSecondaryBg,
    onSurface = MidnightPrimaryText,
    surfaceVariant = MidnightCardBg,
    onSurfaceVariant = MidnightSecondaryText,
    outline = MidnightDivider,
    error = MidnightDanger,
    onError = Color.White
)

private val LightColorScheme = lightColorScheme(
    primary = TrackAccent,
    onPrimary = Color.White,
    primaryContainer = TrackAccent.copy(alpha = 0.14f),
    onPrimaryContainer = TrackPrimaryText,
    secondary = TrackSecondaryAccent,
    onSecondary = Color.White,
    secondaryContainer = TrackSecondaryAccent.copy(alpha = 0.14f),
    onSecondaryContainer = TrackPrimaryText,
    background = TrackBg,
    onBackground = TrackPrimaryText,
    surface = TrackSecondaryBg,
    onSurface = TrackPrimaryText,
    surfaceVariant = TrackCardBg,
    onSurfaceVariant = TrackSecondaryText,
    outline = TrackDivider,
    error = TrackDanger,
    onError = Color.White
)

val AthletimerShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun AthletimerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val customColors = if (darkTheme) DarkAthletimerColors else LightAthletimerColors

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !darkTheme
                    isAppearanceLightNavigationBars = !darkTheme
                }
            }
        }
    }

    CompositionLocalProvider(LocalAthletimerColors provides customColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AthletimerTypography,
            shapes = AthletimerShapes,
            content = content
        )
    }
}
