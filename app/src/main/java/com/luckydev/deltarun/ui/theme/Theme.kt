package com.luckydev.deltarun.ui.theme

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
data class DeltaRunColors(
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
    val onAccent: Color = if (isDark) BurgundyBg else CreamCardBg,
    val glassFill: Color = if (isDark) Color(0xBD291018) else Color(0xA6FFFDF9),
    val glassFillElevated: Color = if (isDark) Color(0xCC3A1622) else Color(0xC9FFFFFF),
    val glassFillSubtle: Color = if (isDark) Color(0x9E210C13) else Color(0x7CFBF4EB),
    val glassRimTop: Color = if (isDark) Color(0x42FFF5EC) else Color(0xFFFFFFFF),
    val glassRimBottom: Color = if (isDark) Color(0x18D95B72) else Color(0x6BB98A82),
    val glassSheen: Color = if (isDark) Color(0x1EFFFFFF) else Color(0x7AFFFFFF),
    val ambientGlowPrimary: Color = if (isDark) Color(0x2ED93848) else Color(0x6BF094A4),
    val ambientGlowSecondary: Color = if (isDark) Color(0x327D1628) else Color(0x7DEBC79C)
)

private val DarkDeltaRunColors = DeltaRunColors(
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
    brandAccent = DeltaRunTrackAccent,
    brandGlow = DeltaRunTrackGlow,
    success = EmeraldSuccess,
    warning = DeltaRunAmberGold,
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

private val LightDeltaRunColors = DeltaRunColors(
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
    brandAccent = DeltaRunTrackAccentLight,
    brandGlow = BurgundySecondaryAccent,
    success = EmeraldSuccessDark,
    warning = DeltaRunAmberGoldLight,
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

val LocalDeltaRunColors = staticCompositionLocalOf { DarkDeltaRunColors }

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

val DeltaRunShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun DeltaRunTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val customColors = if (darkTheme) DarkDeltaRunColors else LightDeltaRunColors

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

    CompositionLocalProvider(LocalDeltaRunColors provides customColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = DeltaRunTypography,
            shapes = DeltaRunShapes,
            content = content
        )
    }
}
