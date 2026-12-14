package com.luckydev.stopwatch.ui.theme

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
    val maroonSurface: Color,
    val primaryText: Color,
    val secondaryText: Color,
    val danger: Color,
    val divider: Color,
    val brandAccent: Color,
    val brandGlow: Color,
    val success: Color,
    val warning: Color,
    val goldMedal: Color,
    val goldSurface: Color,
    val deltaImprovedBg: Color,
    val deltaImprovedFg: Color,
    val waterAccent: Color,
    val seriesViolet: Color,
    val isDark: Boolean,
    val surfaceSubtle: Color = if (isDark) BurgundySurfaceSubtle else CreamSurfaceSubtle,
    val surfaceElevated: Color = if (isDark) BurgundySurfaceElevated else CreamSurfaceElevated,
    val hairline: Color = if (isDark) BurgundyHairline else CreamHairline,
    val chipSurface: Color = if (isDark) BurgundySurfaceElevated else CreamSecondaryBg,
    val onAccent: Color = if (isDark) BurgundyBg else CreamCardBg
)

private val DarkAthletimerColors = AthletimerColors(
    background = BurgundyBg,
    secondaryBackground = BurgundySecondaryBg,
    cardBackground = BurgundyCardBg,
    accent = CreamAccent,
    secondaryAccent = BurgundyRoseAccent,
    maroonSurface = MaroonPrimary,
    primaryText = CreamPrimaryText,
    secondaryText = CreamSecondaryText,
    danger = CrimsonDanger,
    divider = BurgundyDivider,
    brandAccent = AthletimerTrackAccent,
    brandGlow = AthletimerTrackGlow,
    success = EmeraldSuccess,
    warning = AthletimerAmberGold,
    goldMedal = GoldMedal,
    goldSurface = GoldMedalDarkSurface,
    deltaImprovedBg = DeltaImprovedBgDark,
    deltaImprovedFg = DeltaImprovedFgDark,
    waterAccent = SkyHydration,
    seriesViolet = VioletSeries,
    isDark = true,
    surfaceSubtle = BurgundySurfaceSubtle,
    surfaceElevated = BurgundySurfaceElevated,
    hairline = BurgundyHairline,
    chipSurface = BurgundySurfaceElevated,
    onAccent = BurgundyBg
)

private val LightAthletimerColors = AthletimerColors(
    background = CreamBg,
    secondaryBackground = CreamSecondaryBg,
    cardBackground = CreamCardBg,
    accent = MaroonAccent,
    secondaryAccent = BurgundySecondaryAccent,
    maroonSurface = MaroonAccent,
    primaryText = MaroonPrimaryText,
    secondaryText = MaroonSecondaryText,
    danger = MaroonDanger,
    divider = CreamDivider,
    brandAccent = AthletimerTrackAccentLight,
    brandGlow = BurgundySecondaryAccent,
    success = EmeraldSuccessDark,
    warning = AthletimerAmberGoldLight,
    goldMedal = GoldMedalLightText,
    goldSurface = GoldMedalLightSurface,
    deltaImprovedBg = DeltaImprovedBgLight,
    deltaImprovedFg = DeltaImprovedFgLight,
    waterAccent = SkyHydrationDark,
    seriesViolet = VioletSeriesDark,
    isDark = false,
    surfaceSubtle = CreamSurfaceSubtle,
    surfaceElevated = CreamSurfaceElevated,
    hairline = CreamHairline,
    chipSurface = CreamSecondaryBg,
    onAccent = CreamCardBg
)

val LocalAthletimerColors = staticCompositionLocalOf { DarkAthletimerColors }

private val DarkColorScheme = darkColorScheme(
    primary = CreamAccent,
    onPrimary = MaroonPrimaryText,
    primaryContainer = MaroonPrimary,
    onPrimaryContainer = CreamPrimaryText,
    secondary = BurgundyRoseAccent,
    onSecondary = BurgundyBg,
    secondaryContainer = BurgundyRoseAccent.copy(alpha = 0.20f),
    onSecondaryContainer = CreamPrimaryText,
    background = BurgundyBg,
    onBackground = CreamPrimaryText,
    surface = BurgundySecondaryBg,
    onSurface = CreamPrimaryText,
    surfaceVariant = BurgundyCardBg,
    onSurfaceVariant = CreamSecondaryText,
    outline = BurgundyDivider,
    error = CrimsonDanger,
    onError = Color.White
)

private val LightColorScheme = lightColorScheme(
    primary = MaroonAccent,
    onPrimary = CreamPrimaryText,
    primaryContainer = MaroonAccent.copy(alpha = 0.12f),
    onPrimaryContainer = MaroonPrimaryText,
    secondary = BurgundySecondaryAccent,
    onSecondary = CreamPrimaryText,
    secondaryContainer = BurgundySecondaryAccent.copy(alpha = 0.14f),
    onSecondaryContainer = MaroonPrimaryText,
    background = CreamBg,
    onBackground = MaroonPrimaryText,
    surface = CreamSecondaryBg,
    onSurface = MaroonPrimaryText,
    surfaceVariant = CreamCardBg,
    onSurfaceVariant = MaroonSecondaryText,
    outline = CreamDivider,
    error = MaroonDanger,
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
